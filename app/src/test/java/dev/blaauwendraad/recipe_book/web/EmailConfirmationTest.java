package dev.blaauwendraad.recipe_book.web;

import static org.hamcrest.CoreMatchers.is;

import dev.blaauwendraad.recipe_book.data.model.EmailConfirmationEntity;
import dev.blaauwendraad.recipe_book.data.model.SentEmailEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.email.EmailMessage;
import dev.blaauwendraad.recipe_book.service.model.Language;
import dev.blaauwendraad.recipe_book.test.RecordingEmailSender;
import dev.blaauwendraad.recipe_book.web.model.ConfirmEmailRequest;
import dev.blaauwendraad.recipe_book.web.model.ConfirmRegistrationRequest;
import dev.blaauwendraad.recipe_book.web.model.LoginAttemptRequest;
import dev.blaauwendraad.recipe_book.web.model.UpdateEmailRequest;
import dev.blaauwendraad.recipe_book.web.model.UserRegistrationRequest;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.annotation.Nullable;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.Locale;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class EmailConfirmationTest {
    private static final String AUTHENTICATION_PATH = "/api/users/authn";
    private static final String EMAIL_ADDRESS = "cook@example.com";
    private static final String PASSWORD = "Password123";

    @Inject
    RecordingEmailSender emailSender;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            UserAccountEntity.deleteAll();
            SentEmailEntity.deleteAll();
        });
    }

    @AfterEach
    void tearDown() {
        emailSender.reset();
    }

    @Test
    void userCanOnlyLogInAfterConfirmingEmailAddress() {
        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(201);
        login(EMAIL_ADDRESS, PASSWORD).statusCode(403);

        confirm(EMAIL_ADDRESS, PASSWORD, wrongCode(EMAIL_ADDRESS))
                .statusCode(400)
                .body("detail", is("The code is incorrect."));
        confirm(EMAIL_ADDRESS, PASSWORD, emailSender.getCode(EMAIL_ADDRESS))
                .statusCode(200)
                .body("username", is("cook"));

        login(EMAIL_ADDRESS, PASSWORD).statusCode(200);
    }

    @Test
    void codeStopsWorkingAfterFiveFailedAttempts() {
        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(201);
        for (int attempt = 0; attempt < 5; attempt++) {
            confirm(EMAIL_ADDRESS, PASSWORD, wrongCode(EMAIL_ADDRESS)).statusCode(400);
        }

        confirm(EMAIL_ADDRESS, PASSWORD, emailSender.getCode(EMAIL_ADDRESS))
                .statusCode(400)
                .body("detail", is("This code is no longer valid. Please request a new one."));
    }

    @Test
    void codeExpiresAndCanBeReplaced() {
        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(201);
        String expiredCode = emailSender.getCode(EMAIL_ADDRESS);
        QuarkusTransaction.requiringNew()
                .run(() -> EmailConfirmationEntity.update(
                        "expiresAt = ?1", Instant.now().minusSeconds(1)));
        confirm(EMAIL_ADDRESS, PASSWORD, expiredCode).statusCode(400);

        forgetSentEmails();
        post(AUTHENTICATION_PATH + "/confirm-email/resend", new LoginAttemptRequest(EMAIL_ADDRESS, PASSWORD))
                .statusCode(204);
        confirm(EMAIL_ADDRESS, PASSWORD, emailSender.getCode(EMAIL_ADDRESS)).statusCode(200);
    }

    @Test
    void unconfirmedAccountIsReplacedByNewRegistration() {
        register("cook", EMAIL_ADDRESS, "OtherPassword1").statusCode(201);
        register("baker", "baker@example.com", PASSWORD).statusCode(201);
        forgetSentEmails();

        register("baker", EMAIL_ADDRESS, PASSWORD).statusCode(201);

        Assertions.assertThat(countUsers()).isEqualTo(1);
        String code = emailSender.getCode(EMAIL_ADDRESS);
        confirm(EMAIL_ADDRESS, "OtherPassword1", code).statusCode(400);
        confirm(EMAIL_ADDRESS, PASSWORD, code).statusCode(200);
    }

    @Test
    void confirmedAccountIsNotReplaced() {
        registerAndConfirm("cook", EMAIL_ADDRESS);
        forgetSentEmails();

        register("other", EMAIL_ADDRESS, PASSWORD)
                .statusCode(400)
                .body("detail", is("Email address is already in use."));
        register("cook", "other@example.com", PASSWORD)
                .statusCode(400)
                .body("detail", is("Username is already in use."));
    }

    @Test
    void secondCodeWithinAMinuteIsRefusedAndKeepsTheFirstAccount() {
        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(201);

        register("other", EMAIL_ADDRESS.toUpperCase(Locale.ROOT), PASSWORD).statusCode(429);
        register("other", EMAIL_ADDRESS, "OtherPassword1").statusCode(429);

        confirm(EMAIL_ADDRESS, PASSWORD, emailSender.getCode(EMAIL_ADDRESS)).statusCode(200);
    }

    @Test
    void noAccountIsCreatedWhenDailyLimitIsReached() {
        for (int user = 0; user < 3; user++) {
            register("user" + user, "user" + user + "@example.com", PASSWORD).statusCode(201);
        }

        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(429);

        Assertions.assertThat(countUsers()).isEqualTo(3);
    }

    @Test
    void failedEmailCreatesNoAccountButCountsTowardsLimit() {
        emailSender.setFailing(true);

        register("cook", EMAIL_ADDRESS, PASSWORD).statusCode(503);

        Assertions.assertThat(countUsers()).isZero();
        Assertions.assertThat(countSentEmails()).isEqualTo(1);
    }

    @Test
    void changedEmailAddressIsUsedAfterConfirmation() {
        var loginResponse = registerAndConfirm("cook", EMAIL_ADDRESS);
        int userId = loginResponse.extract().path("userId");
        String accessToken = loginResponse.extract().path("accessToken");
        String newEmailAddress = "new@example.com";

        RestAssured.given()
                .auth()
                .oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(new UpdateEmailRequest(newEmailAddress, PASSWORD))
                .put("/api/users/" + userId + "/email")
                .then()
                .statusCode(200);
        assertMessage(newEmailAddress, "%s is je code voor SnapChef", "Bevestig je e-mailadres");
        login(newEmailAddress, PASSWORD).statusCode(400);
        login(EMAIL_ADDRESS, PASSWORD).statusCode(200);

        RestAssured.given()
                .auth()
                .oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(new ConfirmEmailRequest(emailSender.getCode(newEmailAddress)))
                .post("/api/users/" + userId + "/email/confirm")
                .then()
                .statusCode(200);
        login(newEmailAddress, PASSWORD).statusCode(200);
        login(EMAIL_ADDRESS, PASSWORD).statusCode(400);
    }

    @Test
    void dutchIsUsedUnlessAnotherLanguageIsChosen() {
        var loginResponse = registerAndConfirm("cook", EMAIL_ADDRESS).body("language", is("NL"));
        assertMessage(EMAIL_ADDRESS, "%s is je code voor SnapChef", "Welkom bij SnapChef");

        register("baker", "baker@example.com", PASSWORD, Language.EN).statusCode(201);
        assertMessage("baker@example.com", "%s is your SnapChef code", "Welcome to SnapChef");

        int userId = loginResponse.extract().path("userId");
        String accessToken = loginResponse.extract().path("accessToken");
        updateLanguage(accessToken, userId, "EN").statusCode(204);
        login(EMAIL_ADDRESS, PASSWORD).statusCode(200).body("language", is("EN"));
        updateLanguage(accessToken, userId, "FR").statusCode(400);
        updateLanguage(accessToken, userId + 1, "NL").statusCode(403);
    }

    private void assertMessage(String emailAddress, String subject, String heading) {
        String code = emailSender.getCode(emailAddress);
        EmailMessage message = emailSender.getMessage(emailAddress);
        Assertions.assertThat(message.subject()).isEqualTo(subject.formatted(code));
        Assertions.assertThat(message.text()).contains(heading, code);
        Assertions.assertThat(message.html()).contains(heading.replace("-", "&#8209;"), ">" + code + "<");
    }

    private static ValidatableResponse updateLanguage(String accessToken, int userId, String language) {
        return RestAssured.given()
                .auth()
                .oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body("{\"language\": \"" + language + "\"}")
                .put("/api/users/" + userId + "/language")
                .then();
    }

    private ValidatableResponse registerAndConfirm(String username, String emailAddress) {
        register(username, emailAddress, PASSWORD).statusCode(201);
        return confirm(emailAddress, PASSWORD, emailSender.getCode(emailAddress))
                .statusCode(200);
    }

    private String wrongCode(String emailAddress) {
        return emailSender.getCode(emailAddress).equals("000000") ? "000001" : "000000";
    }

    private static ValidatableResponse register(String username, String emailAddress, String password) {
        return register(username, emailAddress, password, null);
    }

    private static ValidatableResponse register(
            String username, String emailAddress, String password, @Nullable Language language) {
        return post(
                AUTHENTICATION_PATH + "/register",
                new UserRegistrationRequest(username, emailAddress, password, language));
    }

    private static ValidatableResponse confirm(String emailAddress, String password, String code) {
        return post(
                AUTHENTICATION_PATH + "/confirm-email", new ConfirmRegistrationRequest(emailAddress, password, code));
    }

    private static ValidatableResponse login(String emailAddress, String password) {
        return post(AUTHENTICATION_PATH + "/login", new LoginAttemptRequest(emailAddress, password));
    }

    private static ValidatableResponse post(String path, Object body) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(body)
                .post(path)
                .then();
    }

    private static long countUsers() {
        return QuarkusTransaction.requiringNew().call(() -> UserAccountEntity.count());
    }

    private static long countSentEmails() {
        return QuarkusTransaction.requiringNew().call(() -> SentEmailEntity.count());
    }

    private static void forgetSentEmails() {
        QuarkusTransaction.requiringNew().run(() -> SentEmailEntity.deleteAll());
    }
}

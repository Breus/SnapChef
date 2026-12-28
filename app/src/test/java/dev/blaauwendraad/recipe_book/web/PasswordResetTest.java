package dev.blaauwendraad.recipe_book.web;

import static org.hamcrest.CoreMatchers.is;

import dev.blaauwendraad.recipe_book.data.model.PasswordResetEntity;
import dev.blaauwendraad.recipe_book.data.model.SentEmailEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.service.model.Language;
import dev.blaauwendraad.recipe_book.test.RecordingEmailSender;
import dev.blaauwendraad.recipe_book.web.model.ConfirmRegistrationRequest;
import dev.blaauwendraad.recipe_book.web.model.LoginAttemptRequest;
import dev.blaauwendraad.recipe_book.web.model.RefreshTokenRequest;
import dev.blaauwendraad.recipe_book.web.model.RequestPasswordResetRequest;
import dev.blaauwendraad.recipe_book.web.model.ResetPasswordRequest;
import dev.blaauwendraad.recipe_book.web.model.UserRegistrationRequest;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.time.Instant;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class PasswordResetTest {
    private static final String AUTHENTICATION_PATH = "/api/users/authn";
    private static final String EMAIL_ADDRESS = "Cook@example.com";
    private static final String PASSWORD = "Password123";
    private static final String NEW_PASSWORD = "NewPassword1";

    @Inject
    RecordingEmailSender emailSender;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> {
            UserAccountEntity.deleteAll();
            SentEmailEntity.deleteAll();
        });
        register();
    }

    @AfterEach
    void tearDown() {
        emailSender.reset();
    }

    @Test
    void codeReplacesPasswordAndEndsOtherSessions() {
        String refreshToken = confirmRegistration().extract().path("refreshToken");
        String code = requestCode();
        Assertions.assertThat(emailSender.getMessage(EMAIL_ADDRESS).subject())
                .isEqualTo(code + " is je code voor een nieuw wachtwoord");

        String newRefreshToken = resetPassword(EMAIL_ADDRESS, code, NEW_PASSWORD)
                .statusCode(200)
                .body("username", is("cook"))
                .extract()
                .path("refreshToken");

        login(EMAIL_ADDRESS, PASSWORD).statusCode(400);
        login(EMAIL_ADDRESS, NEW_PASSWORD).statusCode(200);
        post("/refresh", new RefreshTokenRequest(refreshToken)).statusCode(400);
        post("/refresh", new RefreshTokenRequest(newRefreshToken)).statusCode(200);
        resetPassword(EMAIL_ADDRESS, code, PASSWORD).statusCode(400);
    }

    @Test
    void capitalLettersInEmailAddressAreIgnored() {
        confirmRegistration();
        forgetSentEmails();
        String lowercaseEmailAddress = "cook@example.com";

        post("/password-reset", new RequestPasswordResetRequest(lowercaseEmailAddress))
                .statusCode(204);
        resetPassword(lowercaseEmailAddress, emailSender.getCode(EMAIL_ADDRESS), NEW_PASSWORD)
                .statusCode(200);
        login(lowercaseEmailAddress, NEW_PASSWORD).statusCode(200);
    }

    @Test
    void unknownEmailAddressGetsTheSameAnswer() {
        String unknownEmailAddress = "unknown@example.com";
        post("/password-reset", new RequestPasswordResetRequest(unknownEmailAddress))
                .statusCode(204);
        Assertions.assertThatThrownBy(() -> emailSender.getCode(unknownEmailAddress))
                .isInstanceOf(IllegalStateException.class);

        String code = requestCode();
        resetPassword(unknownEmailAddress, "000000", NEW_PASSWORD)
                .statusCode(400)
                .body("detail", is("The code is incorrect."));
        resetPassword(EMAIL_ADDRESS, otherCode(code), NEW_PASSWORD)
                .statusCode(400)
                .body("detail", is("The code is incorrect."));
    }

    @Test
    void codeStopsWorkingAfterFiveFailedAttempts() {
        String code = requestCode();
        for (int attempt = 0; attempt < 5; attempt++) {
            resetPassword(EMAIL_ADDRESS, otherCode(code), NEW_PASSWORD).statusCode(400);
        }

        resetPassword(EMAIL_ADDRESS, code, NEW_PASSWORD)
                .statusCode(400)
                .body("detail", is("This code is no longer valid. Please request a new one."));
    }

    @Test
    void codeExpires() {
        String code = requestCode();
        QuarkusTransaction.requiringNew()
                .run(() -> PasswordResetEntity.update(
                        "expiresAt = ?1", Instant.now().minusSeconds(1)));

        resetPassword(EMAIL_ADDRESS, code, NEW_PASSWORD).statusCode(400);
    }

    @Test
    void codeIsRefusedAfterEmailAddressChanged() {
        confirmRegistration();
        String code = requestCode();
        QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.update("emailAddress = ?1", "new@example.com"));

        resetPassword("new@example.com", code, NEW_PASSWORD).statusCode(400);
    }

    @Test
    void registrationCodeDoesNotResetPassword() {
        String registrationCode = emailSender.getCode(EMAIL_ADDRESS);
        resetPassword(EMAIL_ADDRESS, registrationCode, NEW_PASSWORD).statusCode(400);

        String resetCode = requestCode();
        if (!resetCode.equals(registrationCode)) {
            resetPassword(EMAIL_ADDRESS, registrationCode, NEW_PASSWORD).statusCode(400);
        }
        confirmRegistration(registrationCode).statusCode(200);
    }

    @Test
    void unconfirmedAccountIsConfirmedByResettingItsPassword() {
        resetPassword(EMAIL_ADDRESS, requestCode(), NEW_PASSWORD).statusCode(200);

        login(EMAIL_ADDRESS, NEW_PASSWORD).statusCode(200);
    }

    @Test
    void weakPasswordIsRefusedAndKeepsTheCode() {
        String code = requestCode();
        resetPassword(EMAIL_ADDRESS, code, "short").statusCode(400);
        resetPassword(EMAIL_ADDRESS, code, "nouppercase1").statusCode(400);

        resetPassword(EMAIL_ADDRESS, code, NEW_PASSWORD).statusCode(200);
    }

    @Test
    void secondCodeWithinAMinuteIsRefused() {
        String code = requestCode();
        post("/password-reset", new RequestPasswordResetRequest(EMAIL_ADDRESS)).statusCode(429);

        resetPassword(EMAIL_ADDRESS, code, NEW_PASSWORD).statusCode(200);
    }

    private static void register() {
        post("/register", new UserRegistrationRequest("cook", EMAIL_ADDRESS, PASSWORD, Language.NL))
                .statusCode(201);
    }

    private ValidatableResponse confirmRegistration() {
        return confirmRegistration(emailSender.getCode(EMAIL_ADDRESS)).statusCode(200);
    }

    private static ValidatableResponse confirmRegistration(String code) {
        return post("/confirm-email", new ConfirmRegistrationRequest(EMAIL_ADDRESS, PASSWORD, code));
    }

    private String requestCode() {
        forgetSentEmails();
        post("/password-reset", new RequestPasswordResetRequest(EMAIL_ADDRESS)).statusCode(204);
        return emailSender.getCode(EMAIL_ADDRESS);
    }

    private static String otherCode(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    private static ValidatableResponse resetPassword(String emailAddress, String code, String newPassword) {
        return post("/password-reset/confirm", new ResetPasswordRequest(emailAddress, code, newPassword));
    }

    private static ValidatableResponse login(String emailAddress, String password) {
        return post("/login", new LoginAttemptRequest(emailAddress, password));
    }

    private static ValidatableResponse post(String path, Object body) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(body)
                .post(AUTHENTICATION_PATH + path)
                .then();
    }

    private static void forgetSentEmails() {
        QuarkusTransaction.requiringNew().run(() -> SentEmailEntity.deleteAll());
    }
}

package dev.blaauwendraad.recipe_book.web;

import static org.hamcrest.CoreMatchers.is;

import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.model.UserRole;
import dev.blaauwendraad.recipe_book.web.model.LoginAttemptRequest;
import dev.blaauwendraad.recipe_book.web.model.SetAdminRequest;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Set;
import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class UserAdministrationTest {
    private static final String USERS_PATH = "/api/admin/users";
    private static final String PASSWORD = "Password123";

    @Inject
    UserRepository userRepository;

    private Long adminId;
    private Long userId;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.deleteAll());
        adminId = createUser("boss", true, UserRole.user, UserRole.admin);
        userId = createUser("Cook", true, UserRole.user);
    }

    @Test
    void adminSeesAllUsers() {
        createUser("newcomer", false, UserRole.user);

        listUsers(accessTokenOf("boss"))
                .statusCode(200)
                .body("users.username", is(List.of("boss", "Cook", "newcomer")))
                .body("users.isAdmin", is(List.of(true, false, false)))
                .body("users.isEmailConfirmed", is(List.of(true, true, false)))
                .body("users[1].emailAddress", is("Cook@example.com"))
                .body("users[1].keySet()", CoreMatchers.not(CoreMatchers.hasItem("passwordHash")));
    }

    @Test
    void othersSeeNoUsersAndCannotBecomeAdmin() {
        String accessToken = accessTokenOf("Cook");

        listUsers(accessToken).statusCode(403);
        setAdmin(accessToken, userId, true).statusCode(403);
        RestAssured.given().get(USERS_PATH).then().statusCode(401);
    }

    @Test
    void adminMakesSomeoneAdminAndTakesTheRoleAway() {
        String adminToken = accessTokenOf("boss");

        setAdmin(adminToken, userId, true).statusCode(204);
        setAdmin(adminToken, userId, true).statusCode(204);
        String newAdminToken = accessTokenOf("Cook");
        listUsers(newAdminToken).statusCode(200);

        setAdmin(adminToken, userId, false).statusCode(204);
        listUsers(newAdminToken).statusCode(403);
        setAdmin(newAdminToken, userId, true).statusCode(403);
    }

    @Test
    void adminCannotStopBeingAdmin() {
        String accessToken = accessTokenOf("boss");

        setAdmin(accessToken, adminId, false).statusCode(400);
        listUsers(accessToken).statusCode(200);
    }

    @Test
    void userWithUnconfirmedEmailAddressCannotBecomeAdmin() {
        Long newcomerId = createUser("newcomer", false, UserRole.user);

        setAdmin(accessTokenOf("boss"), newcomerId, true).statusCode(400);
        setAdmin(accessTokenOf("boss"), Long.MAX_VALUE, true).statusCode(404);
    }

    private Long createUser(String username, boolean isEmailVerified, UserRole... roles) {
        return QuarkusTransaction.requiringNew().call(() -> {
            UserAccountEntity user = userRepository.createUser(
                    username, BcryptUtil.bcryptHash(PASSWORD), username + "@example.com", Set.of(roles));
            user.emailVerified = isEmailVerified;
            return user.id;
        });
    }

    private static String accessTokenOf(String username) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(new LoginAttemptRequest(username + "@example.com", PASSWORD))
                .post("/api/users/authn/login")
                .then()
                .statusCode(200)
                .extract()
                .path("accessToken");
    }

    private static ValidatableResponse listUsers(String accessToken) {
        return RestAssured.given().auth().oauth2(accessToken).get(USERS_PATH).then();
    }

    private static ValidatableResponse setAdmin(String accessToken, Long userId, boolean isAdmin) {
        return RestAssured.given()
                .auth()
                .oauth2(accessToken)
                .contentType(ContentType.JSON)
                .body(new SetAdminRequest(isAdmin))
                .put(USERS_PATH + "/" + userId + "/admin")
                .then();
    }
}

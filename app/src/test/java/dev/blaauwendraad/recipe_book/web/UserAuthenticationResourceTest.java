package dev.blaauwendraad.recipe_book.web;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;

import dev.blaauwendraad.recipe_book.data.model.RoleEntity;
import dev.blaauwendraad.recipe_book.data.model.RoleName;
import dev.blaauwendraad.recipe_book.data.model.SentEmailEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.web.model.LoginAttemptRequest;
import dev.blaauwendraad.recipe_book.web.model.RefreshTokenRequest;
import dev.blaauwendraad.recipe_book.web.model.UpdatePasswordRequest;
import dev.blaauwendraad.recipe_book.web.model.UserRegistrationRequest;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@QuarkusTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class UserAuthenticationResourceTest {

    @BeforeEach
    @Transactional
    void setUp() {
        UserAccountEntity.deleteAll();
        SentEmailEntity.deleteAll();
        RoleEntity.deleteAll();

        RoleEntity userRole = new RoleEntity();
        userRole.roleName = RoleName.user;
        userRole.persist();

        RoleEntity adminRole = new RoleEntity();
        adminRole.roleName = RoleName.admin;
        adminRole.persist();
    }

    @Test
    void registerUser_ValidInput_Returns200() {
        UserRegistrationRequest request =
                new UserRegistrationRequest("testuser", "test@example.com", "Password123!", null);

        RestAssured.given()
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .when()
                .post("/api/users/authn/register")
                .then()
                .statusCode(Response.Status.CREATED.getStatusCode())
                .body("id", notNullValue())
                .body("username", is("testuser"))
                .body("emailAddress", is("test@example.com"));
    }

    @Test
    void registerUser_DuplicateUsername_Returns400() {
        UserRegistrationRequest request =
                new UserRegistrationRequest("testuser", "test@example.com", "Password123!", null);

        // Register the first user successfully
        RestAssured.given()
                .contentType(ContentType.JSON)
                .body(request)
                .post("/api/users/authn/register")
                .then()
                .statusCode(Response.Status.CREATED.getStatusCode());

        QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.update("emailVerified = true"));

        // Try to register second user with same username
        UserRegistrationRequest duplicateRequest =
                new UserRegistrationRequest("testuser", "different@example.com", "Password123!", null);

        RestAssured.given()
                .contentType(ContentType.JSON)
                .body(duplicateRequest)
                .when()
                .post("/api/users/authn/register")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode())
                .body("title", is("Failed to register new user."))
                .body("detail", is("Username is already in use."))
                .body("status", is(Response.Status.BAD_REQUEST.getStatusCode()));
    }

    @Test
    void logout_RevokesOnlyProvidedRefreshToken() {
        registerWithConfirmedEmailAddress();
        String firstSession = login("Password123!").path("refreshToken");
        String secondSession = login("Password123!").path("refreshToken");

        RestAssured.given()
                .contentType(ContentType.JSON)
                .body(new RefreshTokenRequest(firstSession))
                .post("/api/users/authn/logout")
                .then()
                .statusCode(Response.Status.NO_CONTENT.getStatusCode());

        assertRefreshStatus(firstSession, Response.Status.BAD_REQUEST);
        assertRefreshStatus(secondSession, Response.Status.OK);
    }

    @Test
    void updatePassword_RevokesAllRefreshTokens() {
        registerWithConfirmedEmailAddress();
        String otherSession = login("Password123!").path("refreshToken");
        var currentSession = login("Password123!");
        Integer userId = currentSession.path("userId");

        RestAssured.given()
                .contentType(ContentType.JSON)
                .auth()
                .oauth2(currentSession.path("accessToken"))
                .body(new UpdatePasswordRequest("Password123!", "NewPassword123!"))
                .put("/api/users/" + userId + "/password")
                .then()
                .statusCode(Response.Status.OK.getStatusCode());

        assertRefreshStatus(otherSession, Response.Status.BAD_REQUEST);
        assertRefreshStatus(currentSession.path("refreshToken"), Response.Status.BAD_REQUEST);
        assertRefreshStatus(login("NewPassword123!").path("refreshToken"), Response.Status.OK);
    }

    private void registerWithConfirmedEmailAddress() {
        RestAssured.given()
                .contentType(ContentType.JSON)
                .body(new UserRegistrationRequest("testuser", "test@example.com", "Password123!", null))
                .post("/api/users/authn/register")
                .then()
                .statusCode(Response.Status.CREATED.getStatusCode());
        QuarkusTransaction.requiringNew().run(() -> UserAccountEntity.update("emailVerified = true"));
    }

    private io.restassured.response.Response login(String password) {
        return RestAssured.given()
                .contentType(ContentType.JSON)
                .body(new LoginAttemptRequest("test@example.com", password))
                .post("/api/users/authn/login")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .extract()
                .response();
    }

    private void assertRefreshStatus(String refreshToken, Response.Status expectedStatus) {
        RestAssured.given()
                .contentType(ContentType.JSON)
                .body(new RefreshTokenRequest(refreshToken))
                .post("/api/users/authn/refresh")
                .then()
                .statusCode(expectedStatus.getStatusCode());
    }
}

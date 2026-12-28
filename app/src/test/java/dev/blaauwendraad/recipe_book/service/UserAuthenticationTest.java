package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RefreshTokenEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.repository.RefreshTokenRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.AccessTokenRefreshException;
import dev.blaauwendraad.recipe_book.service.exception.UserAuthenticationException;
import dev.blaauwendraad.recipe_book.service.exception.UserRegistrationValidationException;
import dev.blaauwendraad.recipe_book.service.model.AuthenticationDetails;
import dev.blaauwendraad.recipe_book.service.model.Language;
import io.quarkus.elytron.security.common.BcryptUtil;
import java.time.Instant;
import java.util.Set;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserAuthenticationTest {
    private static final String TEST_PASSWORD = "Password123";
    private UserRepository userRepository;
    private UserAuthenticationService userAuthenticationService;
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeAll
    static void setup() {
        Assertions.setMaxStackTraceElementsDisplayed(500); // or any number you want
    }

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        refreshTokenRepository = Mockito.mock(RefreshTokenRepository.class);
        userAuthenticationService = new UserAuthenticationService(
                userRepository,
                refreshTokenRepository,
                Mockito.mock(EmailConfirmationService.class),
                Mockito.mock(PasswordResetService.class));
    }

    @Test
    void cannotRegisterUserWithExistingUsername() {
        // Given
        var duplicateUserName = "testuser";
        var userAccountEntity = createUserAccountEntity(duplicateUserName, "someone@example.com");

        Mockito.when(userRepository.findByUsername(duplicateUserName))
                .thenReturn(null) // first registration: username not taken
                .thenReturn(userAccountEntity);

        Mockito.when(userRepository.createUser(
                        Mockito.anyString(), Mockito.anyString(), Mockito.anyString(), Mockito.anySet()))
                .thenReturn(userAccountEntity);
        // When, Then
        // The first registration of this username should succeed
        Assertions.assertThatNoException()
                .isThrownBy(() -> userAuthenticationService.registerUser(
                        duplicateUserName, "some-mail@example.com", TEST_PASSWORD, Language.NL));
        // The second registration of the same username should throw an exception
        Assertions.assertThatThrownBy(() -> userAuthenticationService.registerUser(
                        duplicateUserName, "different@example.com", TEST_PASSWORD, Language.NL))
                .isInstanceOf(UserRegistrationValidationException.class)
                .hasMessageContaining("Failed to register new user.")
                .hasFieldOrPropertyWithValue("detailMessage", "Username is already in use.");
    }

    @Test
    void login() throws Exception {
        // Given
        var USER_EMAIL = "breus-test@example.com";
        var REFRESH_TOKEN = "refresh-test-token";

        UserAccountEntity userAccountEntity = createUserAccountEntity("breus-test", USER_EMAIL);
        Mockito.when(userRepository.findByEmail(USER_EMAIL)).thenReturn(userAccountEntity);
        Mockito.when(userRepository.findById(1L)).thenReturn(userAccountEntity);

        RefreshTokenEntity refreshTokenEntity = createRefreshTokenEntity(userAccountEntity, REFRESH_TOKEN);
        Mockito.when(refreshTokenRepository.addRefreshToken(
                        Mockito.eq(userAccountEntity), Mockito.any(), Mockito.any()))
                .thenReturn(refreshTokenEntity);

        // When
        AuthenticationDetails authenticationDetails = userAuthenticationService.login(USER_EMAIL, TEST_PASSWORD);

        // Then
        Assertions.assertThat(authenticationDetails.userId()).isEqualTo(1L);
        Assertions.assertThat(authenticationDetails.username()).isEqualTo("breus-test");
        Assertions.assertThat(authenticationDetails.emailAddress()).isEqualTo(USER_EMAIL);
        Assertions.assertThat(authenticationDetails.accessToken()).isNotBlank();
        Assertions.assertThat(authenticationDetails.refreshToken()).isEqualTo(REFRESH_TOKEN);
    }

    @Test
    void loginFailsWithSameErrorForUnknownEmailAddressAndWrongPassword() {
        // Given
        var knownEmailAddress = "known@example.com";
        var unknownEmailAddress = "unknown@example.com";
        Mockito.when(userRepository.findByEmail(unknownEmailAddress)).thenReturn(null);
        Mockito.when(userRepository.findByEmail(knownEmailAddress))
                .thenReturn(createUserAccountEntity("known", knownEmailAddress));

        // When, Then
        Assertions.assertThatThrownBy(() -> userAuthenticationService.login(unknownEmailAddress, TEST_PASSWORD))
                .isInstanceOf(UserAuthenticationException.class)
                .hasFieldOrPropertyWithValue("detailMessage", "Invalid email address or password.");
        Assertions.assertThatThrownBy(() -> userAuthenticationService.login(knownEmailAddress, "WrongPassword123"))
                .isInstanceOf(UserAuthenticationException.class)
                .hasFieldOrPropertyWithValue("detailMessage", "Invalid email address or password.");
    }

    @Test
    void refreshAccessTokenSucceedsBeforeExpiry() throws AccessTokenRefreshException {
        // Given
        var refreshTokenEntity = createRefreshTokenEntity(createUserAccountEntity("user", "user@example.com"), "token");
        Mockito.when(refreshTokenRepository.findByToken("token")).thenReturn(refreshTokenEntity);

        // When, Then
        Assertions.assertThat(
                        userAuthenticationService.refreshAccessToken("token").accessToken())
                .isNotBlank();
    }

    @Test
    void refreshAccessTokenFailsAfterExpiry() {
        // Given
        var refreshTokenEntity = createRefreshTokenEntity(createUserAccountEntity("user", "user@example.com"), "token");
        refreshTokenEntity.expiresAt = Instant.now().minusSeconds(1);
        Mockito.when(refreshTokenRepository.findByToken("token")).thenReturn(refreshTokenEntity);

        // When, Then
        Assertions.assertThatThrownBy(() -> userAuthenticationService.refreshAccessToken("token"))
                .isInstanceOf(AccessTokenRefreshException.class)
                .hasFieldOrPropertyWithValue("detailMessage", "Expired refresh token provided.");
    }

    private RefreshTokenEntity createRefreshTokenEntity(UserAccountEntity userAccountEntity, String token) {
        var refreshTokenEntity = new RefreshTokenEntity();
        refreshTokenEntity.userId = userAccountEntity.id;
        refreshTokenEntity.user = userAccountEntity;
        refreshTokenEntity.valid = true;
        refreshTokenEntity.token = token;
        refreshTokenEntity.expiresAt = Instant.now().plusSeconds(3600);
        return refreshTokenEntity;
    }

    private UserAccountEntity createUserAccountEntity(String username, String emailAddress) {
        var userAccountEntity = new UserAccountEntity();
        userAccountEntity.id = 1L;
        userAccountEntity.username = username;
        userAccountEntity.emailAddress = emailAddress;
        userAccountEntity.passwordHash = BcryptUtil.bcryptHash(TEST_PASSWORD);
        userAccountEntity.emailVerified = true;
        userAccountEntity.roles = Set.of();
        return userAccountEntity;
    }
}

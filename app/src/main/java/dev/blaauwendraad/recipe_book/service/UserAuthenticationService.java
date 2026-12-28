package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.RefreshTokenEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.email.CodePurpose;
import dev.blaauwendraad.recipe_book.repository.RefreshTokenRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.AccessTokenRefreshException;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import dev.blaauwendraad.recipe_book.service.exception.EmailNotVerifiedException;
import dev.blaauwendraad.recipe_book.service.exception.UserAuthenticationException;
import dev.blaauwendraad.recipe_book.service.exception.UserRegistrationException;
import dev.blaauwendraad.recipe_book.service.exception.UserRegistrationValidationException;
import dev.blaauwendraad.recipe_book.service.model.AuthenticationDetails;
import dev.blaauwendraad.recipe_book.service.model.Language;
import dev.blaauwendraad.recipe_book.service.model.UserAccount;
import dev.blaauwendraad.recipe_book.service.model.UserRole;
import dev.blaauwendraad.recipe_book.web.model.RefreshTokenResponse;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class UserAuthenticationService {
    private static final Duration AUTH_TOKEN_EXPIRY_DURATION = Duration.ofMinutes(5);
    private static final Duration REFRESH_TOKEN_EXPIRY_DURATION = Duration.ofDays(365);
    private static final int REFRESH_TOKEN_BYTE_SIZE = 64;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailConfirmationService emailConfirmationService;
    private final PasswordResetService passwordResetService;

    public UserAuthenticationService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            EmailConfirmationService emailConfirmationService,
            PasswordResetService passwordResetService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.emailConfirmationService = emailConfirmationService;
        this.passwordResetService = passwordResetService;
    }

    /**
     * Registers a new user with the provided authorName, email address, and password, and sends a code to confirm the
     * email address. Accounts with an unconfirmed email address do not reserve their username or email address: they
     * are replaced.
     *
     * @param username     the authorName of the new user
     * @param emailAddress the email address of the new user
     * @param password     the password for the new user
     * @param language     the language in which the new user uses the app
     * @throws UserRegistrationException if there is an error during registration
     * @throws EmailException            if the code could not be sent, in which case no account is created
     */
    @Transactional(rollbackOn = Exception.class)
    public UserAccount registerUser(String username, String emailAddress, String password, Language language)
            throws UserRegistrationException, EmailException {
        UserAccountEntity userWithSameEmail = userRepository.findByEmail(emailAddress);
        if (userWithSameEmail != null && userWithSameEmail.emailVerified) {
            throw new UserRegistrationValidationException("Email address is already in use.");
        }
        UserAccountEntity userWithSameUsername = userRepository.findByUsername(username);
        if (userWithSameUsername != null && userWithSameUsername.emailVerified) {
            throw new UserRegistrationValidationException("Username is already in use.");
        }
        if (userWithSameEmail != null) {
            userRepository.deleteAndFlush(userWithSameEmail);
        }
        if (userWithSameUsername != null && userWithSameUsername != userWithSameEmail) {
            userRepository.deleteAndFlush(userWithSameUsername);
        }
        String hashPassword = BcryptUtil.bcryptHash(password);
        UserAccountEntity userAccountEntity =
                userRepository.createUser(username, hashPassword, emailAddress, Set.of(UserRole.user));
        userAccountEntity.language = language;
        emailConfirmationService.sendCode(
                userAccountEntity.id, emailAddress, language, CodePurpose.CONFIRM_REGISTRATION);
        return UserAccountConverter.toUserAccount(userAccountEntity);
    }

    /**
     * Logs in a user with the provided e-mail address and password and returns an authentication (JWT) token.
     *
     * @param emailAddress the e-mail address of the user
     * @param password     the password of the user
     * @throws UserAuthenticationException if there is an error during user login
     * @throws EmailNotVerifiedException   if the user has not confirmed their email address yet
     */
    public AuthenticationDetails login(String emailAddress, String password)
            throws UserAuthenticationException, EmailNotVerifiedException {
        UserAccountEntity userAccountEntity = validateCredentials(emailAddress, password);
        if (!userAccountEntity.emailVerified) {
            throw new EmailNotVerifiedException("Enter the code we sent to your e-mail address.");
        }
        return createAuthenticationDetails(UserAccountConverter.toUserAccount(userAccountEntity));
    }

    /**
     * Confirms the email address of a user and logs them in. The password is required so that a code only confirms the
     * account of the person who chose that password, and not one that someone else registered with the same address.
     */
    @Transactional
    public AuthenticationDetails confirmEmailAddress(String emailAddress, String password, String code)
            throws UserAuthenticationException, EmailConfirmationException {
        UserAccountEntity userAccountEntity = validateCredentials(emailAddress, password);
        emailConfirmationService.confirm(userAccountEntity, code);
        return createAuthenticationDetails(UserAccountConverter.toUserAccount(userAccountEntity));
    }

    /** Sends a new code to a user who has not confirmed their email address yet. */
    public void resendConfirmationCode(String emailAddress, String password)
            throws UserAuthenticationException, EmailException {
        UserAccountEntity userAccountEntity = validateCredentials(emailAddress, password);
        if (!userAccountEntity.emailVerified) {
            emailConfirmationService.sendCode(
                    userAccountEntity.id,
                    userAccountEntity.emailAddress,
                    userAccountEntity.language,
                    CodePurpose.CONFIRM_REGISTRATION);
        }
    }

    /** Changes the password with a code that was sent to the user, and logs them in. */
    @Transactional
    public AuthenticationDetails resetPassword(String emailAddress, String code, String newPassword)
            throws EmailConfirmationException {
        UserAccountEntity userAccountEntity = passwordResetService.resetPassword(emailAddress, code, newPassword);
        return createAuthenticationDetails(UserAccountConverter.toUserAccount(userAccountEntity));
    }

    private AuthenticationDetails createAuthenticationDetails(UserAccount userAccount) {
        RefreshTokenEntity refreshTokenEntity = createAndStoreRefreshToken(userAccount);
        return new AuthenticationDetails(
                userAccount.id(),
                userAccount.username(),
                userAccount.emailAddress(),
                createAccessToken(userAccount),
                AUTH_TOKEN_EXPIRY_DURATION.toSeconds(),
                refreshTokenEntity.token,
                Duration.between(Instant.now(), refreshTokenEntity.expiresAt).toSeconds(),
                userAccount.language());
    }

    /**
     * Creates a new access token using the provided refresh token.
     * @param refreshToken the refresh token to use for token creation
     * @return the refresh token response
     * @throws AccessTokenRefreshException if there is an error during token refresh
     */
    @Transactional
    public RefreshTokenResponse refreshAccessToken(String refreshToken) throws AccessTokenRefreshException {
        RefreshTokenEntity refreshTokenEntity = refreshTokenRepository.findByToken(refreshToken);
        if (refreshTokenEntity == null) {
            throw new AccessTokenRefreshException("Unknown refresh token provided.");
        }
        if (!refreshTokenEntity.valid) {
            throw new AccessTokenRefreshException("Invalid refresh token provided.");
        }
        if (!refreshTokenEntity.expiresAt.isAfter(Instant.now())) {
            throw new AccessTokenRefreshException("Expired refresh token provided.");
        }
        var userAccount = UserAccountConverter.toUserAccount(refreshTokenEntity.user);
        String newAccessToken = createAccessToken(userAccount);
        return new RefreshTokenResponse(newAccessToken, AUTH_TOKEN_EXPIRY_DURATION.toSeconds());
    }

    /**
     * Revokes the provided refresh token. Access tokens that were already issued stay valid until they expire.
     * @param refreshToken the refresh token to revoke, ignored if it is unknown
     */
    public void logout(String refreshToken) {
        refreshTokenRepository.revokeByToken(refreshToken);
    }

    private String createAccessToken(UserAccount userAccount) {
        return Jwt.issuer("https://snapchef.blaauwendraad.dev")
                .upn(userAccount.id().toString())
                .claim("email", userAccount.emailAddress())
                .claim("username", userAccount.username())
                .groups(userAccount.roles().stream().map(Enum::name).collect(Collectors.toSet()))
                .issuedAt(Instant.now())
                .expiresIn(AUTH_TOKEN_EXPIRY_DURATION)
                .sign();
    }

    private RefreshTokenEntity createAndStoreRefreshToken(UserAccount userAccount) {
        var userAccountEntity = userRepository.findById(userAccount.id());
        var refreshToken = generateRefreshToken();
        var expiryInstant = Instant.now().plus(REFRESH_TOKEN_EXPIRY_DURATION);
        return refreshTokenRepository.addRefreshToken(userAccountEntity, refreshToken, expiryInstant);
    }

    private String generateRefreshToken() {
        var secureRandom = new SecureRandom();
        var bytes = new byte[REFRESH_TOKEN_BYTE_SIZE];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private UserAccountEntity validateCredentials(String emailAddress, String password)
            throws UserAuthenticationException {
        UserAccountEntity userAccountEntity = userRepository.findByEmail(emailAddress);
        if (userAccountEntity == null || !BcryptUtil.matches(password, userAccountEntity.passwordHash)) {
            throw new UserAuthenticationException("Invalid email address or password.");
        }
        return userAccountEntity;
    }
}

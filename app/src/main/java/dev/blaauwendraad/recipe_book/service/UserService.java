package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.email.CodePurpose;
import dev.blaauwendraad.recipe_book.repository.RefreshTokenRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import dev.blaauwendraad.recipe_book.service.exception.UserAuthenticationException;
import dev.blaauwendraad.recipe_book.service.model.Language;
import dev.blaauwendraad.recipe_book.service.model.UserAccount;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.NotFoundException;

@ApplicationScoped
public class UserService {
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailConfirmationService emailConfirmationService;

    @Inject
    public UserService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            EmailConfirmationService emailConfirmationService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.emailConfirmationService = emailConfirmationService;
    }

    public UserAccount getUser(Long userId) {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        return UserAccountConverter.toUserAccount(userAccountEntity);
    }

    /** Sends a code to the new email address, which replaces the current one once {@link #confirmEmail} is called. */
    public void updateEmail(Long userId, String newEmail, String currentPassword)
            throws UserAuthenticationException, EmailException {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        if (!BcryptUtil.matches(currentPassword, userAccountEntity.passwordHash)) {
            throw new UserAuthenticationException("Invalid password provided.");
        }
        UserAccountEntity existingUserWithSameEmail = userRepository.findByEmail(newEmail);
        if (existingUserWithSameEmail != null
                && existingUserWithSameEmail.emailVerified
                && !existingUserWithSameEmail.id.equals(userId)) {
            throw new UserAuthenticationException("The provided new email address is already in use.");
        }
        emailConfirmationService.sendCode(
                userId, newEmail, userAccountEntity.language, CodePurpose.CONFIRM_NEW_EMAIL_ADDRESS);
    }

    @Transactional
    public void confirmEmail(Long userId, String code) throws EmailConfirmationException {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        emailConfirmationService.confirm(userAccountEntity, code);
    }

    @Transactional
    public void updateLanguage(Long userId, Language language) {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        userAccountEntity.language = language;
    }

    /**
     * Changes the password and revokes all refresh tokens of the user, including the one of the current session.
     */
    @Transactional
    public void updatePassword(Long userId, String currentPassword, String newPassword)
            throws UserAuthenticationException {
        UserAccountEntity userAccountEntity = userRepository.findById(userId);
        if (userAccountEntity == null) {
            throw new NotFoundException("User with given userId does not exist");
        }
        if (!BcryptUtil.matches(currentPassword, userAccountEntity.passwordHash)) {
            throw new UserAuthenticationException("Current password is incorrect.");
        }
        userAccountEntity.passwordHash = BcryptUtil.bcryptHash(newPassword);
        userRepository.persist(userAccountEntity);
        refreshTokenRepository.revokeAllOfUser(userId);
    }
}

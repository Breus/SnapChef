package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.PasswordResetEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.email.EmailSender;
import dev.blaauwendraad.recipe_book.repository.PasswordResetRepository;
import dev.blaauwendraad.recipe_book.repository.RefreshTokenRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

/** Lets users who forgot their password choose a new one with a code that is sent to their email address. */
@ApplicationScoped
public class PasswordResetService {
    private final PasswordResetRepository passwordResetRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final EmailedCodeService emailedCodeService;
    private final EmailLimitService emailLimitService;
    private final EmailSender emailSender;

    public PasswordResetService(
            PasswordResetRepository passwordResetRepository,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            EmailedCodeService emailedCodeService,
            EmailLimitService emailLimitService,
            EmailSender emailSender) {
        this.passwordResetRepository = passwordResetRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.emailedCodeService = emailedCodeService;
        this.emailLimitService = emailLimitService;
        this.emailSender = emailSender;
    }

    /**
     * Sends a code to the user with the email address. Any code sent before stops working. Does nothing if there is no
     * such user, so that callers cannot tell whether an address has an account.
     */
    @Transactional(rollbackOn = Exception.class)
    public void sendCode(String emailAddress) throws EmailException {
        UserAccountEntity userAccount = userRepository.findByEmail(emailAddress);
        if (userAccount == null) return;
        emailLimitService.countEmail(userAccount.emailAddress);

        PasswordResetEntity passwordReset = passwordResetRepository.findByUserIdForUpdate(userAccount.id);
        if (passwordReset == null) {
            passwordReset = new PasswordResetEntity();
            passwordReset.userId = userAccount.id;
        }
        String code = emailedCodeService.renew(passwordReset, userAccount.emailAddress);
        passwordResetRepository.persistAndFlush(passwordReset);

        long validMinutes = EmailedCodeService.CODE_EXPIRY_DURATION.toMinutes();
        switch (userAccount.language) {
            case NL ->
                emailSender.send(
                        userAccount.emailAddress, "Nieuw wachtwoord voor SnapChef", """
                        Je code om een nieuw wachtwoord te kiezen voor SnapChef is %s.

                        De code is %d minuten geldig. Heb je deze niet aangevraagd? Dan kun je deze e-mail negeren en blijft je wachtwoord hetzelfde.
                        """.formatted(code, validMinutes));
            case EN ->
                emailSender.send(
                        userAccount.emailAddress, "New password for SnapChef", """
                        Your code to choose a new password for SnapChef is %s.

                        The code is valid for %d minutes. If you did not request it, you can ignore this e-mail and your password stays the same.
                        """.formatted(code, validMinutes));
        }
    }

    /**
     * Changes the password, confirms the email address and ends all sessions of the user.
     *
     * @throws EmailConfirmationException if the code is wrong or no longer valid. The transaction must not be rolled
     *     back, as the failed attempt would then not be counted.
     */
    @Transactional
    public UserAccountEntity resetPassword(String emailAddress, String code, String newPassword)
            throws EmailConfirmationException {
        UserAccountEntity userAccount = userRepository.findByEmail(emailAddress);
        if (userAccount == null) {
            throw new EmailConfirmationException("The code is incorrect.");
        }
        PasswordResetEntity passwordReset = passwordResetRepository.findByUserIdForUpdate(userAccount.id);
        boolean isSentToCurrentAddress =
                passwordReset != null && passwordReset.emailAddress.equals(userAccount.emailAddress);
        emailedCodeService.check(isSentToCurrentAddress ? passwordReset : null, code);

        userAccount.passwordHash = BcryptUtil.bcryptHash(newPassword);
        userAccount.emailVerified = true;
        passwordResetRepository.deleteById(userAccount.id);
        refreshTokenRepository.revokeAllOfUser(userAccount.id);
        return userAccount;
    }
}

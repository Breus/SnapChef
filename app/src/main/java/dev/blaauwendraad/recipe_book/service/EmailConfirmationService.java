package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.EmailConfirmationEntity;
import dev.blaauwendraad.recipe_book.data.model.UserAccountEntity;
import dev.blaauwendraad.recipe_book.email.EmailSender;
import dev.blaauwendraad.recipe_book.repository.EmailConfirmationRepository;
import dev.blaauwendraad.recipe_book.repository.UserRepository;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import dev.blaauwendraad.recipe_book.service.model.Language;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/** Lets users prove that they own an email address by entering a code that is sent to it. */
@ApplicationScoped
public class EmailConfirmationService {
    private static final Duration CODE_EXPIRY_DURATION = Duration.ofMinutes(15);
    private static final int MAX_FAILED_ATTEMPTS = 5;

    private final EmailConfirmationRepository emailConfirmationRepository;
    private final EmailLimitService emailLimitService;
    private final EmailSender emailSender;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmailConfirmationService(
            EmailConfirmationRepository emailConfirmationRepository,
            EmailLimitService emailLimitService,
            EmailSender emailSender,
            UserRepository userRepository) {
        this.emailConfirmationRepository = emailConfirmationRepository;
        this.emailLimitService = emailLimitService;
        this.emailSender = emailSender;
        this.userRepository = userRepository;
    }

    /** Sends a code to the email address, in the given language. Any code sent to the user before stops working. */
    @Transactional(rollbackOn = Exception.class)
    public void sendCode(Long userId, String emailAddress, Language language) throws EmailException {
        emailLimitService.countEmail(emailAddress);
        String code = "%06d".formatted(secureRandom.nextInt(1_000_000));

        EmailConfirmationEntity emailConfirmation = emailConfirmationRepository.findByUserIdForUpdate(userId);
        if (emailConfirmation == null) {
            emailConfirmation = new EmailConfirmationEntity();
            emailConfirmation.userId = userId;
        }
        emailConfirmation.emailAddress = emailAddress;
        emailConfirmation.codeHash = BcryptUtil.bcryptHash(code);
        emailConfirmation.expiresAt = Instant.now().plus(CODE_EXPIRY_DURATION);
        emailConfirmation.failedAttempts = 0;
        emailConfirmationRepository.persistAndFlush(emailConfirmation);

        long validMinutes = CODE_EXPIRY_DURATION.toMinutes();
        switch (language) {
            case NL ->
                emailSender.send(emailAddress, "Je bevestigingscode voor SnapChef", """
                        Je bevestigingscode voor SnapChef is %s.

                        De code is %d minuten geldig. Heb je deze niet aangevraagd? Dan kun je deze e-mail negeren.
                        """.formatted(code, validMinutes));
            case EN ->
                emailSender.send(emailAddress, "Your SnapChef confirmation code", """
                        Your SnapChef confirmation code is %s.

                        The code is valid for %d minutes. If you did not request it, you can ignore this e-mail.
                        """.formatted(code, validMinutes));
        }
    }

    /**
     * Makes the email address the code was sent to the confirmed address of the user.
     *
     * @throws EmailConfirmationException if the code is wrong or no longer valid. The transaction must not be rolled
     *     back, as the failed attempt would then not be counted.
     */
    @Transactional
    public void confirm(UserAccountEntity userAccount, String code) throws EmailConfirmationException {
        EmailConfirmationEntity emailConfirmation = emailConfirmationRepository.findByUserIdForUpdate(userAccount.id);
        if (emailConfirmation == null
                || emailConfirmation.failedAttempts >= MAX_FAILED_ATTEMPTS
                || Instant.now().isAfter(emailConfirmation.expiresAt)) {
            throw new EmailConfirmationException("This code is no longer valid. Please request a new one.");
        }
        if (!BcryptUtil.matches(code, emailConfirmation.codeHash)) {
            emailConfirmation.failedAttempts++;
            throw new EmailConfirmationException("The code is incorrect.");
        }
        UserAccountEntity otherUserAccount = userRepository.findByEmail(emailConfirmation.emailAddress);
        if (otherUserAccount != null && !otherUserAccount.id.equals(userAccount.id)) {
            if (otherUserAccount.emailVerified) {
                throw new EmailConfirmationException("The e-mail address is already in use.");
            }
            userRepository.deleteAndFlush(otherUserAccount);
        }
        userAccount.emailAddress = emailConfirmation.emailAddress;
        userAccount.emailVerified = true;
        emailConfirmationRepository.delete(emailConfirmation);
    }
}

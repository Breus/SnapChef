package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.data.model.EmailedCodeEntity;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.annotation.Nullable;
import jakarta.enterprise.context.ApplicationScoped;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

/** Creates and checks the codes with which users prove that they can read the email sent to an address. */
@ApplicationScoped
public class EmailedCodeService {
    public static final Duration CODE_EXPIRY_DURATION = Duration.ofMinutes(15);
    private static final int MAX_FAILED_ATTEMPTS = 5;

    private final SecureRandom secureRandom = new SecureRandom();

    /** Returns a new code for the email address. It replaces the code that the entity had. */
    public String renew(EmailedCodeEntity emailedCode, String emailAddress) {
        String code = "%06d".formatted(secureRandom.nextInt(1_000_000));
        emailedCode.emailAddress = emailAddress;
        emailedCode.codeHash = BcryptUtil.bcryptHash(code);
        emailedCode.expiresAt = Instant.now().plus(CODE_EXPIRY_DURATION);
        emailedCode.failedAttempts = 0;
        return code;
    }

    /**
     * Checks the code that a user entered against the code that was sent, which is null if there is none.
     *
     * @return the code that was sent
     * @throws EmailConfirmationException if the code is wrong or no longer valid. The transaction must not be rolled
     *     back, as the failed attempt would then not be counted.
     */
    public <T extends EmailedCodeEntity> T check(@Nullable T emailedCode, String enteredCode)
            throws EmailConfirmationException {
        if (emailedCode == null
                || emailedCode.failedAttempts >= MAX_FAILED_ATTEMPTS
                || Instant.now().isAfter(emailedCode.expiresAt)) {
            throw new EmailConfirmationException("This code is no longer valid. Please request a new one.");
        }
        if (!BcryptUtil.matches(enteredCode, emailedCode.codeHash)) {
            emailedCode.failedAttempts++;
            throw new EmailConfirmationException("The code is incorrect.");
        }
        return emailedCode;
    }
}

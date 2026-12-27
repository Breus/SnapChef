package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.repository.SentEmailRepository;
import dev.blaauwendraad.recipe_book.service.exception.EmailLimitException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/** Limits how many emails are sent, in total and to a single address. Days and months are in UTC. */
@ApplicationScoped
public class EmailLimitService {
    private static final Logger log = Logger.getLogger(EmailLimitService.class);
    private static final Duration DELAY_PER_ADDRESS = Duration.ofMinutes(1);
    private static final int DAILY_LIMIT_PER_ADDRESS = 5;

    private final SentEmailRepository sentEmailRepository;
    private final int dailyLimit;
    private final int monthlyLimit;

    public EmailLimitService(
            SentEmailRepository sentEmailRepository,
            @ConfigProperty(name = "email.daily-limit") int dailyLimit,
            @ConfigProperty(name = "email.monthly-limit") int monthlyLimit) {
        this.sentEmailRepository = sentEmailRepository;
        this.dailyLimit = dailyLimit;
        this.monthlyLimit = monthlyLimit;
    }

    /**
     * Counts an email that is about to be sent. It stays counted when sending fails or the caller's transaction rolls
     * back.
     */
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void countEmail(String emailAddress) throws EmailLimitException {
        String normalizedEmailAddress = emailAddress.toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        Instant startOfDay = today.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant startOfMonth = today.withDayOfMonth(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        sentEmailRepository.lock();
        if (sentEmailRepository.countSince(now.minus(DELAY_PER_ADDRESS), normalizedEmailAddress) > 0) {
            throw new EmailLimitException("Please wait a minute before requesting another code.");
        }
        if (sentEmailRepository.countSince(startOfDay, normalizedEmailAddress) >= DAILY_LIMIT_PER_ADDRESS) {
            throw new EmailLimitException("Too many codes were sent to this address. Please try again tomorrow.");
        }
        if (sentEmailRepository.countSince(startOfDay) >= dailyLimit
                || sentEmailRepository.countSince(startOfMonth) >= monthlyLimit) {
            log.error("The limit for sending e-mails has been reached");
            throw new EmailLimitException("We cannot send any more e-mails right now. Please try again another day.");
        }
        sentEmailRepository.deleteBefore(startOfMonth);
        sentEmailRepository.add(normalizedEmailAddress, now);
    }
}

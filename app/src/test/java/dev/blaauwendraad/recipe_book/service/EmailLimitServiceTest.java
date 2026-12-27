package dev.blaauwendraad.recipe_book.service;

import dev.blaauwendraad.recipe_book.repository.SentEmailRepository;
import dev.blaauwendraad.recipe_book.service.exception.EmailLimitException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class EmailLimitServiceTest {
    private final SentEmailRepository sentEmailRepository = Mockito.mock(SentEmailRepository.class);
    private final EmailLimitService emailLimitService = new EmailLimitService(sentEmailRepository, 90, 2700);

    @Test
    void refusesEmailWhenMonthlyLimitIsReached() {
        // First the emails of today are counted, then those of this month
        Mockito.when(sentEmailRepository.countSince(Mockito.any())).thenReturn(89L, 2700L);

        Assertions.assertThatThrownBy(() -> emailLimitService.countEmail("cook@example.com"))
                .isInstanceOf(EmailLimitException.class);
        Mockito.verify(sentEmailRepository, Mockito.never()).add(Mockito.any(), Mockito.any());
    }

    @Test
    void countsEmailBelowTheLimits() throws EmailLimitException {
        Mockito.when(sentEmailRepository.countSince(Mockito.any())).thenReturn(89L, 2699L);

        emailLimitService.countEmail("Cook@Example.com");

        Mockito.verify(sentEmailRepository).add(Mockito.eq("cook@example.com"), Mockito.any());
    }
}

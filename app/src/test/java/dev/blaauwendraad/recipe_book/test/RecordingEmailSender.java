package dev.blaauwendraad.recipe_book.test;

import dev.blaauwendraad.recipe_book.email.EmailMessage;
import dev.blaauwendraad.recipe_book.email.EmailSender;
import dev.blaauwendraad.recipe_book.service.exception.EmailDeliveryException;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keeps the last code sent to each address, so that tests can use it. */
@Alternative
@Priority(1)
@ApplicationScoped
public class RecordingEmailSender implements EmailSender {
    private static final Pattern CODE = Pattern.compile("\\b\\d{6}\\b");
    private final Map<String, String> codes = new HashMap<>();
    private final Map<String, EmailMessage> messages = new HashMap<>();
    private boolean failing;

    @Override
    public void send(String recipient, EmailMessage message) throws EmailDeliveryException {
        if (failing) {
            throw new EmailDeliveryException("Failing on purpose.");
        }
        messages.put(recipient, message);
        Matcher matcher = CODE.matcher(message.text());
        if (!matcher.find()) {
            throw new IllegalArgumentException("The e-mail contains no code");
        }
        codes.put(recipient, matcher.group());
    }

    public EmailMessage getMessage(String recipient) {
        EmailMessage message = messages.get(recipient);
        if (message == null) {
            throw new IllegalStateException("No e-mail was sent to " + recipient);
        }
        return message;
    }

    public String getCode(String recipient) {
        String code = codes.get(recipient);
        if (code == null) {
            throw new IllegalStateException("No code was sent to " + recipient);
        }
        return code;
    }

    public void setFailing(boolean failing) {
        this.failing = failing;
    }

    public void reset() {
        codes.clear();
        messages.clear();
        failing = false;
    }
}

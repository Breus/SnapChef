package dev.blaauwendraad.recipe_book.email;

import io.quarkus.arc.profile.IfBuildProfile;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/** Writes emails to the log instead of sending them. */
@ApplicationScoped
@IfBuildProfile(anyOf = {"dev", "test"})
public class LoggingEmailSender implements EmailSender {
    private static final Logger log = Logger.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String recipient, EmailMessage message) {
        log.infof("E-mail to %s: %s%n%s", recipient, message.subject(), message.text());
    }
}

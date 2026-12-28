package dev.blaauwendraad.recipe_book.email;

import dev.blaauwendraad.recipe_book.service.exception.EmailDeliveryException;
import io.quarkus.arc.profile.UnlessBuildProfile;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

@ApplicationScoped
@UnlessBuildProfile(anyOf = {"dev", "test"})
public class ResendEmailSender implements EmailSender {
    private static final Logger log = Logger.getLogger(ResendEmailSender.class);

    private final ResendClient resendClient;
    private final String apiKey;
    private final String sender;

    public ResendEmailSender(
            @RestClient ResendClient resendClient,
            @ConfigProperty(name = "resend.api-key") String apiKey,
            @ConfigProperty(name = "email.sender") String sender) {
        this.resendClient = resendClient;
        this.apiKey = apiKey;
        this.sender = sender;
    }

    @Override
    public void send(String recipient, EmailMessage message) throws EmailDeliveryException {
        try {
            resendClient.sendEmail(
                    "Bearer " + apiKey,
                    new ResendClient.Email(
                            sender, List.of(recipient), message.subject(), message.text(), message.html()));
        } catch (WebApplicationException | ProcessingException exception) {
            log.error("Resend did not accept an e-mail", exception);
            throw new EmailDeliveryException("We could not send you an e-mail. Please try again later.");
        }
    }
}

package dev.blaauwendraad.recipe_book.email;

import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.HttpHeaders;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** See the <a href="https://resend.com/docs/api-reference/emails/send-email">Resend API reference</a>. */
@RegisterRestClient(configKey = "resend")
public interface ResendClient {

    @POST
    @Path("/emails")
    void sendEmail(@HeaderParam(HttpHeaders.AUTHORIZATION) String authorization, Email email);

    record Email(String from, List<String> to, String subject, String text, String html) {}
}

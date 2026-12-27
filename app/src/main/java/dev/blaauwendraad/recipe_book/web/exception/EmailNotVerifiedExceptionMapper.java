package dev.blaauwendraad.recipe_book.web.exception;

import dev.blaauwendraad.recipe_book.service.exception.EmailNotVerifiedException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EmailNotVerifiedExceptionMapper implements ExceptionMapper<EmailNotVerifiedException> {
    @Override
    public Response toResponse(EmailNotVerifiedException exception) {
        Response.Status status = Response.Status.FORBIDDEN;
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse(
                        String.valueOf(exception.getMessage()), exception.getDetailMessage(), status.getStatusCode()))
                .build();
    }
}

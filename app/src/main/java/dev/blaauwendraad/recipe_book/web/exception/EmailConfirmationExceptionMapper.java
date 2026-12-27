package dev.blaauwendraad.recipe_book.web.exception;

import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EmailConfirmationExceptionMapper implements ExceptionMapper<EmailConfirmationException> {
    @Override
    public Response toResponse(EmailConfirmationException exception) {
        Response.Status status = Response.Status.BAD_REQUEST;
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse(
                        String.valueOf(exception.getMessage()), exception.getDetailMessage(), status.getStatusCode()))
                .build();
    }
}

package dev.blaauwendraad.recipe_book.web.exception;

import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import dev.blaauwendraad.recipe_book.service.exception.EmailLimitException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class EmailExceptionMapper implements ExceptionMapper<EmailException> {
    @Override
    public Response toResponse(EmailException exception) {
        Response.Status status = exception instanceof EmailLimitException
                ? Response.Status.TOO_MANY_REQUESTS
                : Response.Status.SERVICE_UNAVAILABLE;
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON_TYPE)
                .entity(new ErrorResponse(
                        String.valueOf(exception.getMessage()), exception.getDetailMessage(), status.getStatusCode()))
                .build();
    }
}

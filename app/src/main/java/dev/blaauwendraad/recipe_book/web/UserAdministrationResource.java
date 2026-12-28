package dev.blaauwendraad.recipe_book.web;

import dev.blaauwendraad.recipe_book.service.UserAdministrationService;
import dev.blaauwendraad.recipe_book.web.model.SetAdminRequest;
import dev.blaauwendraad.recipe_book.web.model.UserSummariesResponse;
import dev.blaauwendraad.recipe_book.web.model.UserSummaryDto;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.eclipse.microprofile.jwt.JsonWebToken;

@ApplicationScoped
@Path("/api/admin/users")
@RolesAllowed("admin")
public class UserAdministrationResource {
    private final UserAdministrationService userAdministrationService;

    @Inject
    JsonWebToken jwt;

    @Inject
    public UserAdministrationResource(UserAdministrationService userAdministrationService) {
        this.userAdministrationService = userAdministrationService;
    }

    @GET
    public UserSummariesResponse listUsers() {
        return new UserSummariesResponse(userAdministrationService.listUsers(Long.valueOf(jwt.getName())).stream()
                .map(user -> new UserSummaryDto(
                        user.id(), user.username(), user.emailAddress(), user.emailVerified(), user.isAdmin()))
                .toList());
    }

    @PUT
    @Path("/{userId}/admin")
    public void setAdmin(@PathParam("userId") Long userId, @Valid @NotNull SetAdminRequest request) {
        userAdministrationService.setAdmin(Long.valueOf(jwt.getName()), userId, request.isAdmin());
    }
}

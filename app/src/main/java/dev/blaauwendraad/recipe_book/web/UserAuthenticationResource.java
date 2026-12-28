package dev.blaauwendraad.recipe_book.web;

import dev.blaauwendraad.recipe_book.service.PasswordResetService;
import dev.blaauwendraad.recipe_book.service.UserAuthenticationService;
import dev.blaauwendraad.recipe_book.service.exception.AccessTokenRefreshException;
import dev.blaauwendraad.recipe_book.service.exception.EmailConfirmationException;
import dev.blaauwendraad.recipe_book.service.exception.EmailException;
import dev.blaauwendraad.recipe_book.service.exception.EmailNotVerifiedException;
import dev.blaauwendraad.recipe_book.service.exception.UserAuthenticationException;
import dev.blaauwendraad.recipe_book.service.exception.UserRegistrationException;
import dev.blaauwendraad.recipe_book.service.model.AuthenticationDetails;
import dev.blaauwendraad.recipe_book.service.model.Language;
import dev.blaauwendraad.recipe_book.service.model.UserAccount;
import dev.blaauwendraad.recipe_book.web.model.ConfirmRegistrationRequest;
import dev.blaauwendraad.recipe_book.web.model.LoginAttemptRequest;
import dev.blaauwendraad.recipe_book.web.model.LoginResponse;
import dev.blaauwendraad.recipe_book.web.model.RefreshTokenRequest;
import dev.blaauwendraad.recipe_book.web.model.RefreshTokenResponse;
import dev.blaauwendraad.recipe_book.web.model.RequestPasswordResetRequest;
import dev.blaauwendraad.recipe_book.web.model.ResetPasswordRequest;
import dev.blaauwendraad.recipe_book.web.model.UserRegistrationRequest;
import dev.blaauwendraad.recipe_book.web.model.UserRegistrationResponse;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import java.net.URI;

@ApplicationScoped
@Path("/api/users/authn/")
public class UserAuthenticationResource {
    private final UserAuthenticationService userAuthenticationService;
    private final PasswordResetService passwordResetService;

    @Inject
    public UserAuthenticationResource(
            UserAuthenticationService userAuthenticationService, PasswordResetService passwordResetService) {
        this.userAuthenticationService = userAuthenticationService;
        this.passwordResetService = passwordResetService;
    }

    @POST
    @PermitAll
    @Path("/login")
    public LoginResponse login(@Valid @NotNull LoginAttemptRequest loginAttemptRequest)
            throws UserAuthenticationException, EmailNotVerifiedException {
        return toLoginResponse(
                userAuthenticationService.login(loginAttemptRequest.emailAddress(), loginAttemptRequest.password()));
    }

    /** Confirms the email address of a newly registered user and logs them in. */
    @POST
    @PermitAll
    @Path("/confirm-email")
    public LoginResponse confirmEmail(@Valid @NotNull ConfirmRegistrationRequest confirmRegistrationRequest)
            throws UserAuthenticationException, EmailConfirmationException {
        return toLoginResponse(userAuthenticationService.confirmEmailAddress(
                confirmRegistrationRequest.emailAddress(),
                confirmRegistrationRequest.password(),
                confirmRegistrationRequest.code()));
    }

    @POST
    @PermitAll
    @Path("/confirm-email/resend")
    public void resendConfirmationCode(@Valid @NotNull LoginAttemptRequest loginAttemptRequest)
            throws UserAuthenticationException, EmailException {
        userAuthenticationService.resendConfirmationCode(
                loginAttemptRequest.emailAddress(), loginAttemptRequest.password());
    }

    /** Sends a code to choose a new password. The response is the same if there is no account with the address. */
    @POST
    @PermitAll
    @Path("/password-reset")
    public void requestPasswordReset(@Valid @NotNull RequestPasswordResetRequest requestPasswordResetRequest)
            throws EmailException {
        passwordResetService.sendCode(requestPasswordResetRequest.emailAddress());
    }

    /** Changes the password with the code that was sent, and logs the user in. */
    @POST
    @PermitAll
    @Path("/password-reset/confirm")
    public LoginResponse resetPassword(@Valid @NotNull ResetPasswordRequest resetPasswordRequest)
            throws EmailConfirmationException {
        return toLoginResponse(userAuthenticationService.resetPassword(
                resetPasswordRequest.emailAddress(), resetPasswordRequest.code(), resetPasswordRequest.newPassword()));
    }

    private static LoginResponse toLoginResponse(AuthenticationDetails loginDetails) {
        return new LoginResponse(
                loginDetails.userId(),
                loginDetails.username(),
                loginDetails.emailAddress(),
                loginDetails.accessToken(),
                loginDetails.expiresInSeconds(),
                loginDetails.refreshToken(),
                loginDetails.refreshExpiresInSeconds(),
                loginDetails.language());
    }

    @POST
    @PermitAll
    @Path("/refresh")
    public RefreshTokenResponse refreshToken(@Valid @NotNull RefreshTokenRequest refreshTokenRequest)
            throws AccessTokenRefreshException {
        return userAuthenticationService.refreshAccessToken(refreshTokenRequest.refreshToken());
    }

    @POST
    @PermitAll
    @Path("/logout")
    public void logout(@Valid @NotNull RefreshTokenRequest refreshTokenRequest) {
        userAuthenticationService.logout(refreshTokenRequest.refreshToken());
    }

    @POST
    @PermitAll
    @Path("/register")
    public Response register(@Valid @NotNull UserRegistrationRequest registrationRequest)
            throws UserRegistrationException, EmailException {
        UserAccount userAccount = userAuthenticationService.registerUser(
                registrationRequest.username(),
                registrationRequest.emailAddress(),
                registrationRequest.password(),
                registrationRequest.language() == null ? Language.NL : registrationRequest.language());
        return Response.created(URI.create("/users/" + userAccount.id()))
                .entity(new UserRegistrationResponse(
                        userAccount.id(), userAccount.username(), userAccount.emailAddress()))
                .build();
    }
}

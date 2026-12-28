import type AuthenticationDetails from "../auth/AuthenticationDetails.ts";
import type RefreshTokenResponse from "../auth/RefreshTokenResponse.ts";
import { useLanguage } from "../i18n/useLanguage.ts";
import { HttpError, post } from "./httpClient.ts";
import {useAuth} from "../auth/useAuth.ts";
import type RegistrationRequest from "../auth/RegistrationRequest.ts";


export const submitRegistration = async (registrationRequest: RegistrationRequest): Promise<void> => {
    try {
        return await post("/users/authn/register", registrationRequest);
    } catch (error) {
        console.error("Error registering user:", error);
        throw error;
    }
}

export const submitLogin = async (emailAddress: string, password: string): Promise<AuthenticationDetails> => {
    try {
        return await post("/users/authn/login", {emailAddress, password});
    } catch (error) {
        console.error("Error logging in user:", error);
        throw error;
    }
};

/**
 * Revokes the refresh token on the server, so it cannot be used for new access tokens.
 */
export const submitLogout = async (refreshToken: string): Promise<void> => {
    await post("/users/authn/logout", {refreshToken});
};

/**
 * Confirms the e-mail address of a newly registered user and logs them in
 * @param code The code that was sent to the e-mail address
 */
export const submitConfirmationCode = async (emailAddress: string, password: string, code: string): Promise<AuthenticationDetails> => {
    try {
        return await post("/users/authn/confirm-email", {emailAddress, password, code});
    } catch (error) {
        console.error("Error confirming e-mail address:", error);
        throw error;
    }
};

export const resendConfirmationCode = async (emailAddress: string, password: string): Promise<void> => {
    try {
        return await post("/users/authn/confirm-email/resend", {emailAddress, password});
    } catch (error) {
        console.error("Error sending a new confirmation code:", error);
        throw error;
    }
};

/** Sends a code to choose a new password. This also succeeds when there is no account with the e-mail address. */
export const requestPasswordReset = async (emailAddress: string): Promise<void> => {
    await post("/users/authn/password-reset", {emailAddress});
};

/** Changes the password with the code that was sent to the e-mail address, and logs the user in. */
export const resetPassword = async (emailAddress: string, code: string, newPassword: string): Promise<AuthenticationDetails> => {
    return await post("/users/authn/password-reset/confirm", {emailAddress, code, newPassword});
};

/**
 * Refresh the access token using a refresh token. Logs the user out if the server refuses the token, but not if the
 * server cannot be reached.
 * @param refreshToken The refresh token to use
 * @returns RefreshTokenResponse with the new access token and expiry time
 */
export const refreshAccessToken = async (refreshToken: string): Promise<RefreshTokenResponse> => {
    try {
        return await post("/users/authn/refresh", {refreshToken});
    } catch (error) {
        console.error(error);
        if (error instanceof HttpError && error.status >= 400 && error.status < 500 && error.status !== 429) {
            useAuth().logout();
            throw new Error(useLanguage().messages.value.errors.loggedOut, { cause: error });
        }
        throw error;
    }
};

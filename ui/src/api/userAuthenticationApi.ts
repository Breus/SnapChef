import type AuthenticationDetails from "../auth/AuthenticationDetails.ts";
import type RefreshTokenResponse from "../auth/RefreshTokenResponse.ts";
import { post } from "./httpClient.ts";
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

/**
 * Refresh the access token using a refresh token
 * @param refreshToken The refresh token to use
 * @returns RefreshTokenResponse with the new access token and expiry time
 */
export const refreshAccessToken = async (refreshToken: string): Promise<RefreshTokenResponse> => {
    try {
        return await post("/users/authn/refresh", {refreshToken});
    } catch (error) {
        useAuth().logout();
        console.error(error);
        throw error;
    }
};

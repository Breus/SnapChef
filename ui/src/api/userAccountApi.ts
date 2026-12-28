import type { Language } from "../i18n/useLanguage.ts";
import type UserAccount from "../models/domain/UserAccount.ts";
import { get, post, put } from "./httpClient.ts";

export const getUser = async (userId: number): Promise<UserAccount> => {
    try {
        const user = await get<UserAccount>(`/users/${userId}`, {auth: "accessToken"});
        return user;
    } catch (error) {
        console.error("Error fetching user: ", error);
        throw error;
    }
}

/** Sends a code to the new e-mail address, which replaces the current one after calling confirmEmail. */
export const updateEmail = async (userId: number, newEmail: string, currentPassword: string): Promise<void> => {
    try {
        return await put(`/users/${userId}/email`, { newEmail, currentPassword }, {auth: "accessToken"});
    } catch (error) {
        console.error("Error updating email: ", error);
        throw error;
    }
}

export const confirmEmail = async (userId: number, code: string): Promise<void> => {
    try {
        return await post(`/users/${userId}/email/confirm`, { code }, {auth: "accessToken"});
    } catch (error) {
        console.error("Error confirming email: ", error);
        throw error;
    }
}

export const updatePassword = async (userId: number, currentPassword: string, newPassword: string): Promise<void> => {
    try {
        return await put(`/users/${userId}/password`, { currentPassword, newPassword }, {auth: "accessToken"});
    } catch (error) {
        console.error("Error updating password: ", error);
        throw error;
    }
};

export const updateLanguage = async (userId: number, language: Language): Promise<void> => {
    try {
        return await put(`/users/${userId}/language`, { language }, {auth: "accessToken"});
    } catch (error) {
        console.error("Error updating language: ", error);
        throw error;
    }
};

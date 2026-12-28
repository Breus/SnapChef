import type UserSummary from "../models/domain/UserSummary.ts";
import { get, put } from "./httpClient.ts";

const PATH = "admin/users";
const auth = { auth: "accessToken" } as const;

/** Loads all users, sorted by username. Only for admins. */
export const getAllUsers = async (): Promise<UserSummary[]> => (await get<{ users: UserSummary[] }>(PATH, auth)).users;

/** Makes a user an admin, or takes that role away. Only for admins. */
export const setAdmin = (userId: number, isAdmin: boolean): Promise<void> =>
    put(`${PATH}/${userId}/admin`, { isAdmin }, auth);

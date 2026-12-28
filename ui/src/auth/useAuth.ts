import { computed, ref } from "vue";
import { Mutex } from "async-mutex";
import { useLanguage } from "../i18n/useLanguage.ts";
import type AuthenticationDetails from "./AuthenticationDetails.ts";

const refreshAccessTokenMutex = new Mutex();
let refreshInProgress: Promise<void> | null = null;

function readNumber(key: string): number | null {
    const value = localStorage.getItem(key);
    return value === null ? null : Number.parseInt(value, 10);
}

const userId = ref(readNumber("userId"));
const username = ref(localStorage.getItem("username"));
const accessToken = ref(localStorage.getItem("accessToken"));
const refreshToken = ref(localStorage.getItem("refreshToken"));

// Store actual expiry timestamps instead of durations
const accessTokenExpiry = ref(readNumber("accessTokenExpiry"));
const refreshTokenExpiry = ref(readNumber("refreshTokenExpiry"));

/** The server decides what admins may do. This only decides what the app shows. */
const isAdmin = computed(() => readRoles(accessToken.value).includes("admin"));

function readRoles(token: string | null): string[] {
    const encodedClaims = token?.split(".")[1];
    if (!encodedClaims) return [];
    try {
        return JSON.parse(atob(encodedClaims.replaceAll("-", "+").replaceAll("_", "/"))).groups ?? [];
    } catch {
        return [];
    }
}

// Follows logging in and out in other tabs.
window.addEventListener("storage", () => {
    userId.value = readNumber("userId");
    username.value = localStorage.getItem("username");
    accessToken.value = localStorage.getItem("accessToken");
    refreshToken.value = localStorage.getItem("refreshToken");
    accessTokenExpiry.value = readNumber("accessTokenExpiry");
    refreshTokenExpiry.value = readNumber("refreshTokenExpiry");
});

function shouldRefreshAccessToken(): boolean {
    if (!accessTokenExpiry.value) {
        return false;
    }
    return Date.now() >= (accessTokenExpiry.value - 3000);
}

function refreshTokenIsExpired(): boolean {
    if (!refreshTokenExpiry.value) {
        return true;
    }
    return Date.now() >= (refreshTokenExpiry.value - 1000);
}

export function useAuth() {
    function login(details: AuthenticationDetails) {
        // Calculate actual expiry timestamps. Minus 2 seconds to account for potential clock skew and latency.
        const accessExpiryTime = Date.now() + ((details.expiresInSeconds - 2) * 1000);
        const refreshExpiryTime = Date.now() + ((details.refreshExpiresInSeconds - 2) * 1000);

        // Store user info
        userId.value = details.userId;
        localStorage.setItem("userId", details.userId.toString());
        username.value = details.username;
        localStorage.setItem("username", details.username);
        accessToken.value = details.accessToken;
        localStorage.setItem("accessToken", details.accessToken);
        accessTokenExpiry.value = accessExpiryTime;
        localStorage.setItem("accessTokenExpiry", accessExpiryTime.toString());

        refreshToken.value = details.refreshToken;
        localStorage.setItem("refreshToken", details.refreshToken);
        refreshTokenExpiry.value = refreshExpiryTime;
        localStorage.setItem("refreshTokenExpiry", refreshExpiryTime.toString());

        useLanguage().language.value = details.language;
    }

    function logout() {
        userId.value = null;
        localStorage.removeItem("userId");
        username.value = null;
        localStorage.removeItem("username");
        accessToken.value = null;
        localStorage.removeItem("accessToken");
        accessTokenExpiry.value = null;
        localStorage.removeItem("accessTokenExpiry");
        refreshToken.value = null;
        localStorage.removeItem("refreshToken");
        refreshTokenExpiry.value = null;
        localStorage.removeItem("refreshTokenExpiry");
    }

    /**
     * Updates only the access token and its expiry time
     * Used when refreshing access tokens
     */
    function updateAccessToken(newAccessToken: string, expiresInSeconds: number) {
        // Calculate the actual expiry timestamp (with a buffer of 2 seconds for clock drift and latency)
        const accessExpiryTime = Date.now() + ((expiresInSeconds - 2) * 1000);
        accessToken.value = newAccessToken;
        localStorage.setItem("accessToken", newAccessToken);
        accessTokenExpiry.value = accessExpiryTime;
        localStorage.setItem("accessTokenExpiry", accessExpiryTime.toString());
    }


    /**
     * Checks if the user is logged in by verifying that userId and accessToken are non-null
     */
    function isLoggedIn() {
        return userId.value !== null && accessToken.value !== null;
    }

    async function ensureFreshAccessToken(
        refreshAccessTokenFn: (refreshToken: string) => Promise<{
            accessToken: string;
            expiresInSeconds: number;
        }>
    ) {
        if (!shouldRefreshAccessToken()) {
            return;
        }
        if (refreshInProgress) {
            await refreshInProgress;
            return;
        }
        return refreshAccessTokenMutex.runExclusive(async () => {
            if (!shouldRefreshAccessToken()) {
                return;
            }
            if (refreshInProgress) {
                await refreshInProgress;
                return;
            }
            refreshInProgress = (async () => {
                try {
                    if (!refreshToken.value || refreshTokenIsExpired()) {
                        logout();
                        console.log("Token refresh failed: Refresh token is expired");
                        return;
                    }
                    const response = await refreshAccessTokenFn(refreshToken.value);
                    updateAccessToken(response.accessToken, response.expiresInSeconds);
                } catch (error) {
                    console.error("Token refresh failed:", error);
                    throw error;
                } finally {
                    refreshInProgress = null;
                }
            })();
            await refreshInProgress;
        });
    }

    return {
        userId,
        username,
        accessToken,
        refreshToken,
        isAdmin,
        isLoggedIn,
        login,
        logout,
        ensureFreshAccessToken
    };
}

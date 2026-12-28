<script setup lang="ts">
import {type Language, useLanguage} from "../i18n/useLanguage.ts";
import InstallApp from "./InstallApp.vue";
import LanguageSelect from "./LanguageSelect.vue";
import PasswordField from "./PasswordField.vue";
import {showWhenOpened} from "./showWhenOpened.ts";
import {useAuth} from "../auth/useAuth";
import {useRouter} from "vue-router";
import {onMounted, ref, useTemplateRef} from "vue";
import { describeError } from "../api/describeError";
import { confirmEmail, getUser, updateEmail, updateLanguage, updatePassword } from "../api/userAccountApi";
import { submitLogin, submitLogout } from "../api/userAuthenticationApi";
import type UserAccount from "../models/domain/UserAccount";

const {username, userId, refreshToken, isAdmin, login, logout} = useAuth();
const {language, messages} = useLanguage();
const router = useRouter();
const isLoading = ref<boolean>(true);

// Email state
const emailData = ref({
    currentEmail: '',
    newEmail: '',
    currentPassword: ''
});
const emailPasswordField = useTemplateRef("emailPasswordField");
const emailIsSubmitting = ref(false);
const emailSuccess = ref(false);
const emailToConfirm = ref<string | null>(null);
const emailCode = ref('');
const emailError = ref<string | null>(null);

// Password state
const passwordData = ref({
    currentPassword: '',
    newPassword: '',
    confirmPassword: ''
});
const newPasswordField = useTemplateRef("newPasswordField");
const repeatedPasswordField = useTemplateRef("repeatedPasswordField");
const passwordIsSubmitting = ref(false);
const passwordSuccess = ref(false);
const passwordError = ref<string | null>(null);

onMounted(async () => {
    await fetchUserEmail();
});

const fetchUserEmail = async () => {
    if (userId.value !== null) {
        try {
            const userAccount: UserAccount = await getUser(userId.value);
            emailData.value.currentEmail = userAccount.email;
            language.value = userAccount.language;
        } catch {
            emailError.value = messages.value.profile.loadFailed;
        } finally {
            isLoading.value = false;
        }
    }
};

const languageIsSubmitting = ref(false);
const languageError = ref<string | null>(null);

const chooseLanguage = async (chosenLanguage: Language) => {
    if (userId.value === null) return;
    languageIsSubmitting.value = true;
    languageError.value = null;
    try {
        await updateLanguage(userId.value, chosenLanguage);
        language.value = chosenLanguage;
        emailError.value = null;
        passwordError.value = null;
    } catch (error) {
        languageError.value = describeError(error);
    } finally {
        languageIsSubmitting.value = false;
    }
};

const handleLogout = () => {
    if (refreshToken.value) {
        submitLogout(refreshToken.value).catch((error) => console.error("Failed to revoke refresh token:", error));
    }
    logout();
    router.push("/");
};

const submitEmailUpdate = async () => {
    emailSuccess.value = false;

    if (!emailData.value.newEmail || !emailData.value.currentPassword) {
        emailError.value = messages.value.profile.fillAllFields;
        return;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(emailData.value.newEmail)) {
        emailError.value = messages.value.profile.emailInvalid;
        return;
    }

    if (!userId || userId.value === null) {
        emailError.value = messages.value.errors.unexpected;
        return;
    }

    emailIsSubmitting.value = true;

    try {
        await updateEmail(userId.value, emailData.value.newEmail, emailData.value.currentPassword);
        emailToConfirm.value = emailData.value.newEmail;
        emailCode.value = '';
        emailError.value = null;
    } catch (error) {
        emailError.value = describeError(error);
    } finally {
        emailIsSubmitting.value = false;
    }
};

const submitEmailCode = async () => {
    if (userId.value === null) {
        emailError.value = messages.value.errors.unexpected;
        return;
    }
    emailIsSubmitting.value = true;
    try {
        await confirmEmail(userId.value, emailCode.value.trim());
        emailToConfirm.value = null;
        emailData.value.newEmail = '';
        emailData.value.currentPassword = '';
        emailSuccess.value = true;
        emailError.value = null;
        await fetchUserEmail();
    } catch (error) {
        emailError.value = describeError(error);
    } finally {
        emailIsSubmitting.value = false;
    }
};

// Changing the password ends all sessions, so this device needs a new one.
const startNewSession = async (newPassword: string) => {
    try {
        const authDetails = await submitLogin(emailData.value.currentEmail, newPassword);
        login(authDetails);
    } catch {
        logout();
        router.push("/login");
    }
};

const submitPasswordUpdate = async () => {
    passwordSuccess.value = false;

    if (!passwordData.value.currentPassword || !passwordData.value.newPassword || !passwordData.value.confirmPassword) {
        passwordError.value = messages.value.profile.fillAllFields;
        return;
    }

    // The login page ignores spaces around a password as well.
    const newPassword = passwordData.value.newPassword.trim();
    if (newPassword.length < 8) {
        passwordError.value = messages.value.profile.passwordTooShort;
        return;
    }

    if (passwordData.value.newPassword !== passwordData.value.confirmPassword) {
        passwordError.value = messages.value.profile.passwordsDiffer;
        return;
    }

    if (!userId || userId.value === null) {
        passwordError.value = messages.value.errors.unexpected;
        return;
    }

    passwordIsSubmitting.value = true;
    
    try {
        await updatePassword(userId.value, passwordData.value.currentPassword, newPassword);
        await startNewSession(newPassword);
        passwordSuccess.value = true;
        passwordError.value = null;
        passwordData.value.currentPassword = '';
        passwordData.value.newPassword = '';
        passwordData.value.confirmPassword = '';
    } catch (error) {
        passwordError.value = describeError(error);
    } finally {
        passwordIsSubmitting.value = false;
    }
};
</script>

<template>
    <div v-if="!isLoading" class="mx-auto max-w-lg px-4 py-8 sm:py-14">
        <h1 class="text-3xl font-bold wrap-anywhere">{{ username }}</h1>
        <p class="mb-8 text-muted wrap-anywhere">{{ emailData.currentEmail }}</p>

        <h2 class="label">{{ messages.language }}</h2>
        <LanguageSelect class="mb-3" :disabled="languageIsSubmitting" @choose="chooseLanguage"/>
        <p v-if="languageError" role="alert" class="alert-error mb-3">{{ languageError }}</p>

        <details class="panel mb-3 scroll-mb-20" @toggle="showWhenOpened">
            <summary class="min-h-11 px-4 py-3 font-semibold">{{ messages.profile.changeEmail }}</summary>
            <form v-if="emailToConfirm" class="space-y-4 p-4 pt-2" @submit.prevent="submitEmailCode">
                <p class="text-muted">
                    {{ messages.enterCodeSentTo }} <strong class="wrap-anywhere text-ink">{{ emailToConfirm }}</strong>.
                    {{ messages.profile.currentEmailStaysActive }}
                </p>
                <div>
                    <label for="email-code" class="label">{{ messages.code }}</label>
                    <input id="email-code" v-model="emailCode" type="text" inputmode="numeric" autocomplete="one-time-code"
                           pattern="\s*[0-9]{6}\s*" :title="messages.codeFormat" required class="field"/>
                </div>
                <p v-if="emailError" role="alert" class="alert-error">{{ emailError }}</p>
                <div class="flex gap-3">
                    <button type="button" class="button flex-1" :disabled="emailIsSubmitting" @click="emailToConfirm = null; emailError = null">{{ messages.back }}</button>
                    <button type="submit" class="button button-primary flex-1" :disabled="emailIsSubmitting">{{ messages.confirm }}</button>
                </div>
            </form>
            <form v-else novalidate class="space-y-4 p-4 pt-2" @submit.prevent="submitEmailUpdate">
                <div>
                    <label for="new-email" class="label">{{ messages.profile.newEmail }}</label>
                    <input id="new-email" v-model="emailData.newEmail" type="email" autocomplete="email" autocapitalize="none"
                           enterkeyhint="next" class="field" @keydown.enter.prevent="emailPasswordField?.focus()"/>
                </div>
                <PasswordField id="email-current-password" ref="emailPasswordField" v-model="emailData.currentPassword"
                               :label="messages.profile.currentPassword" autocomplete="current-password"/>
                <p v-if="emailError" role="alert" class="alert-error">{{ emailError }}</p>
                <p v-if="emailSuccess" role="status" class="alert-success">{{ messages.profile.emailChanged }}</p>
                <button type="submit" class="button button-primary w-full" :disabled="emailIsSubmitting">{{ messages.profile.changeEmail }}</button>
            </form>
        </details>

        <details class="panel mb-8 scroll-mb-20" @toggle="showWhenOpened">
            <summary class="min-h-11 px-4 py-3 font-semibold">{{ messages.profile.changePassword }}</summary>
            <form novalidate class="space-y-4 p-4 pt-2" @submit.prevent="submitPasswordUpdate">
                <PasswordField id="password-current-password" v-model="passwordData.currentPassword" :label="messages.profile.currentPassword"
                               autocomplete="current-password" :next="() => newPasswordField?.focus()"/>
                <PasswordField id="new-password" ref="newPasswordField" v-model="passwordData.newPassword" :label="messages.profile.newPassword"
                               autocomplete="new-password" :next="() => repeatedPasswordField?.focus()"/>
                <PasswordField id="confirm-password" ref="repeatedPasswordField" v-model="passwordData.confirmPassword"
                               :label="messages.profile.repeatNewPassword" autocomplete="new-password"/>
                <p v-if="passwordError" role="alert" class="alert-error">{{ passwordError }}</p>
                <p v-if="passwordSuccess" role="status" class="alert-success">{{ messages.profile.passwordChanged }}</p>
                <button type="submit" class="button button-primary w-full" :disabled="passwordIsSubmitting">{{ messages.profile.changePassword }}</button>
            </form>
        </details>

        <router-link v-if="isAdmin" to="/users" class="button mb-3 w-full">{{ messages.users.title }}</router-link>
        <InstallApp class="mb-8 max-sm:hidden"/>
        <button type="button" class="button w-full" @click="handleLogout">{{ messages.profile.logout }}</button>
    </div>
</template>

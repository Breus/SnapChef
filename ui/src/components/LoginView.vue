<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import LanguageSelect from "./LanguageSelect.vue";
import { ref, useTemplateRef } from "vue";
import { useAuth } from "../auth/useAuth.ts";
import { useNextPage } from "../router/useNextPage.ts";
import { HttpError } from "../api/httpClient.ts";
import { submitLogin } from "../api/userAuthenticationApi.ts";
import { describeError } from "../api/describeError.ts";
import ConfirmEmail from "./ConfirmEmail.vue";
import PasswordField from "./PasswordField.vue";

const {language, messages} = useLanguage();
const openNextPage = useNextPage();
const {login} = useAuth();

// Form data
const emailaddress = ref("");
const password = ref("");
const passwordField = useTemplateRef("passwordField");

// Form state
const error = ref<string | null>(null);
const isSubmitting = ref(false);
const credentialsToConfirm = ref<{ emailAddress: string; password: string } | null>(null);

const submitForm = async () => {
    try {
        isSubmitting.value = true;

        if (!emailaddress.value.trim()) {
            throw new Error(messages.value.login.emailRequired);
        }
        if (!password.value.trim()) {
            throw new Error(messages.value.login.passwordRequired);
        }
        if (password.value.length < 8) {
            throw new Error(messages.value.login.passwordTooShort);
        }

        let authDetails = await submitLogin(emailaddress.value.trim(), password.value.trim());
        login(authDetails);
        await openNextPage();
    } catch (err) {
        if (err instanceof HttpError && err.status === 403) {
            credentialsToConfirm.value = {
                emailAddress: emailaddress.value.trim(),
                password: password.value.trim(),
            };
            error.value = null;
        } else {
            error.value = describeError(err);
        }
        console.warn("Error while logging in:", err);
    } finally {
        isSubmitting.value = false;
    }
};
</script>

<template>
    <div class="mx-auto max-w-md px-4 py-8 sm:py-14">
        <ConfirmEmail v-if="credentialsToConfirm" v-bind="credentialsToConfirm"/>
        <template v-else>
            <h1 class="mb-6 text-3xl font-bold">{{ messages.loginTitle }}</h1>
            <form novalidate class="space-y-5" @submit.prevent="submitForm" @input="error = null">
                <p v-if="error" role="alert" class="alert-error">{{ error }}</p>
                <div>
                    <label for="emailaddress" class="label">{{ messages.email }}</label>
                    <input id="emailaddress" v-model="emailaddress" type="email" autocomplete="username" autocapitalize="none" enterkeyhint="next"
                           class="field" @keydown.enter.prevent="passwordField?.focus()"/>
                </div>
                <PasswordField id="password" ref="passwordField" v-model="password" :label="messages.password" autocomplete="current-password"/>
                <button type="submit" class="button button-primary w-full" :disabled="isSubmitting">{{ isSubmitting ? messages.login.submitting : messages.login.submit }}</button>
                <div class="text-center text-muted">
                    <router-link :to="{path: '/forgot-password', query: $route.query, state: {emailAddress: emailaddress.trim()}}"
                                 class="text-link inline-block py-2.5">{{ messages.login.forgotPassword }}</router-link>
                    <p>
                        {{ messages.login.newHere }}
                        <router-link :to="{path: '/register', query: $route.query}" class="text-link inline-block py-2.5">{{ messages.login.createAccount }}</router-link>
                    </p>
                </div>
                <LanguageSelect class="mx-auto max-w-64" @choose="language = $event"/>
            </form>
        </template>
    </div>
</template>

<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import LanguageSelect from "./LanguageSelect.vue";
import {ref, useTemplateRef} from "vue";
import {describeError} from "../api/describeError.ts";
import {submitRegistration} from "../api/userAuthenticationApi.ts";
import ConfirmEmail from "./ConfirmEmail.vue";
import PasswordField from "./PasswordField.vue";

const {language, messages} = useLanguage();
const username = ref("");
const emailAddress = ref("");
const password = ref("");
const repeatedPassword = ref("");
const emailInput = useTemplateRef("emailInput");
const passwordField = useTemplateRef("passwordField");
const repeatedPasswordField = useTemplateRef("repeatedPasswordField");

const error = ref<string | null>(null);
const isSubmitting = ref(false);
const credentialsToConfirm = ref<{ emailAddress: string; password: string } | null>(null);

const submitForm = async () => {
    isSubmitting.value = true;
    try {
        const registerData = {
            username: username.value.trim(),
            emailAddress: emailAddress.value.trim(),
            password: password.value.trim(),
            language: language.value,
        };
        if (!registerData.username) {
            throw new Error(messages.value.register.usernameRequired);
        }
        if (registerData.username.length < 3) {
            throw new Error(messages.value.register.usernameTooShort);
        }
        if (registerData.username.length > 50) {
            throw new Error(messages.value.register.usernameTooLong);
        }
        if (!registerData.emailAddress) {
            throw new Error(messages.value.register.emailRequired);
        }
        const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
        if (!emailRegex.test(registerData.emailAddress)) {
            throw new Error(messages.value.register.emailInvalid);
        }
        if (registerData.emailAddress.length > 100) {
            throw new Error(messages.value.register.emailTooLong);
        }
        if (password.value !== repeatedPassword.value) {
            throw new Error(messages.value.register.passwordsDiffer);
        }
        if (!registerData.password) {
            throw new Error(messages.value.register.passwordRequired);
        }
        if (registerData.password.length < 8) {
            throw new Error(messages.value.register.passwordTooShort);
        }
        if (registerData.password.length > 200) {
            throw new Error(messages.value.register.passwordTooLong);
        }
        if (!/[A-Z]/.test(registerData.password)) {
            throw new Error(messages.value.register.uppercaseMissing);
        }
        if (!/[a-z]/.test(registerData.password)) {
            throw new Error(messages.value.register.lowercaseMissing);
        }

        await submitRegistration(registerData);
        credentialsToConfirm.value = {
            emailAddress: registerData.emailAddress,
            password: registerData.password,
        };
        error.value = null;
    } catch (err) {
        error.value = describeError(err);
        console.warn("Error while registering:", err);
    } finally {
        isSubmitting.value = false;
    }
}
</script>

<template>
    <div class="mx-auto max-w-md px-4 py-8 sm:py-14">
        <ConfirmEmail v-if="credentialsToConfirm" v-bind="credentialsToConfirm"/>
        <template v-else>
            <h1 class="mb-6 text-3xl font-bold">{{ messages.register.title }}</h1>
            <form novalidate class="space-y-5" @submit.prevent="submitForm" @input="error = null">
                <div>
                    <label for="username" class="label">{{ messages.register.username }}</label>
                    <input id="username" v-model="username" type="text" autocomplete="nickname" autocapitalize="none" enterkeyhint="next" class="field"
                           aria-describedby="username-hint" @keydown.enter.prevent="emailInput?.focus()"/>
                    <p id="username-hint" class="mt-1 text-sm text-muted">{{ messages.register.usernameHint }}</p>
                </div>
                <div>
                    <label for="emailaddress" class="label">{{ messages.email }}</label>
                    <input id="emailaddress" ref="emailInput" v-model="emailAddress" type="email" autocomplete="username" autocapitalize="none"
                           enterkeyhint="next" class="field" @keydown.enter.prevent="passwordField?.focus()"/>
                </div>
                <PasswordField id="password" ref="passwordField" v-model="password" :label="messages.password" autocomplete="new-password"
                               :hint="messages.register.passwordHint" :next="() => repeatedPasswordField?.focus()"/>
                <PasswordField id="confirmPassword" ref="repeatedPasswordField" v-model="repeatedPassword" :label="messages.register.repeatPassword"
                               autocomplete="new-password"/>
                <p v-if="error" role="alert" class="alert-error">{{ error }}</p>
                <button type="submit" class="button button-primary w-full" :disabled="isSubmitting">{{ isSubmitting ? messages.register.submitting : messages.register.submit }}</button>
                <p class="text-center text-muted">
                    {{ messages.register.haveAccount }}
                    <router-link :to="{path: '/login', query: $route.query}" class="text-link inline-block py-2.5">{{ messages.login.submit }}</router-link>
                </p>
                <LanguageSelect class="mx-auto max-w-64" @choose="language = $event"/>
            </form>
        </template>
    </div>
</template>

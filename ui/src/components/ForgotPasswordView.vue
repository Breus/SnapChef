<script setup lang="ts">
import {nextTick, onMounted, ref, useTemplateRef} from "vue";
import {describeError} from "../api/describeError.ts";
import {requestPasswordReset, resetPassword} from "../api/userAuthenticationApi.ts";
import {findPasswordProblem} from "../auth/passwordRules.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import {useNextPage} from "../router/useNextPage.ts";
import CodeField from "./CodeField.vue";
import PasswordField from "./PasswordField.vue";

/** Kept in the browser history, so that the page survives a visit to the mail app. */
interface PageState {
    emailAddress?: string;
    isCodeSent?: boolean;
}

const {messages} = useLanguage();
const {login} = useAuth();
const openNextPage = useNextPage();

const pageState: PageState = window.history.state ?? {};
const emailAddress = ref(pageState.emailAddress ?? "");
const isCodeSent = ref(pageState.isCodeSent ?? false);
const code = ref("");
const newPassword = ref("");
const error = ref<string | null>(null);
const notice = ref<string | null>(null);
const isSubmitting = ref(false);

const emailInput = useTemplateRef("emailInput");
const codeField = useTemplateRef("codeField");
const passwordField = useTemplateRef("passwordField");

const run = async (action: () => Promise<void>) => {
    error.value = null;
    notice.value = null;
    isSubmitting.value = true;
    try {
        await action();
    } catch (failure) {
        error.value = describeError(failure);
    } finally {
        isSubmitting.value = false;
    }
};

const sendCode = () => run(async () => {
    const address = emailAddress.value.trim();
    if (!address) throw new Error(messages.value.login.emailRequired);
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(address)) throw new Error(messages.value.register.emailInvalid);
    await requestPasswordReset(address);
    if (isCodeSent.value) {
        code.value = "";
        notice.value = messages.value.confirmEmail.newCodeSent;
    } else {
        isCodeSent.value = true;
        const newState: PageState = {emailAddress: address, isCodeSent: true};
        window.history.replaceState({...window.history.state, ...newState}, "");
        await nextTick();
    }
    codeField.value?.focus();
});

const savePassword = () => run(async () => {
    const password = newPassword.value.trim();
    const problem = findPasswordProblem(password);
    if (problem) throw new Error(problem);
    login(await resetPassword(emailAddress.value.trim(), code.value.trim(), password));
    await openNextPage();
});

onMounted(() => {
    if (isCodeSent.value) codeField.value?.focus();
    else emailInput.value?.focus();
});
</script>

<template>
    <div class="mx-auto max-w-md px-4 py-8 sm:py-14">
        <form v-if="!isCodeSent" novalidate class="space-y-5" @submit.prevent="sendCode" @input="error = null">
            <h1 class="text-3xl font-bold">{{ messages.forgotPassword.title }}</h1>
            <p class="text-muted">{{ messages.forgotPassword.explanation }}</p>
            <div>
                <label for="emailaddress" class="label">{{ messages.email }}</label>
                <input id="emailaddress" ref="emailInput" v-model="emailAddress" type="email" autocomplete="username" autocapitalize="none"
                       enterkeyhint="send" class="field"/>
            </div>
            <p v-if="error" role="alert" class="alert-error">{{ error }}</p>
            <button type="submit" class="button button-primary w-full" :disabled="isSubmitting">{{ messages.forgotPassword.sendCode }}</button>
        </form>
        <form v-else class="space-y-5" @submit.prevent="savePassword" @input="error = null">
            <h1 class="text-3xl font-bold">{{ messages.confirmEmail.title }}</h1>
            <p class="text-muted">
                {{ messages.enterCodeSentTo }} <strong class="wrap-anywhere text-ink">{{ emailAddress }}</strong>.
            </p>
            <p v-if="error" role="alert" class="alert-error">{{ error }}</p>
            <p v-if="notice" role="status" class="alert-success">{{ notice }}</p>
            <input type="email" autocomplete="username" :value="emailAddress" hidden/>
            <CodeField id="resetCode" ref="codeField" v-model="code" @complete="passwordField?.focus()"/>
            <PasswordField id="new-password" ref="passwordField" v-model="newPassword" :label="messages.profile.newPassword"
                           autocomplete="new-password" :hint="messages.register.passwordHint"/>
            <button type="submit" class="button button-primary w-full" :disabled="isSubmitting">{{ messages.forgotPassword.save }}</button>
            <div class="text-center">
                <p class="text-muted">{{ messages.forgotPassword.cannotFind }}</p>
                <button type="button" class="button button-quiet w-full" :disabled="isSubmitting" @click="sendCode">{{ messages.confirmEmail.sendNewCode }}</button>
            </div>
        </form>
    </div>
</template>

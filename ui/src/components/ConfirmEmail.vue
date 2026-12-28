<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {onMounted, ref, useTemplateRef, watch} from "vue";
import {describeError} from "../api/describeError.ts";
import {resendConfirmationCode, submitConfirmationCode} from "../api/userAuthenticationApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useNextPage} from "../router/useNextPage.ts";

const props = defineProps<{ emailAddress: string; password: string }>();

const {messages} = useLanguage();
const {login} = useAuth();
const openNextPage = useNextPage();

const code = ref("");
const codeInput = useTemplateRef("codeInput");
const error = ref<string | null>(null);
const notice = ref<string | null>(null);
const isSubmitting = ref(false);

const run = async (action: () => Promise<void>) => {
    error.value = null;
    notice.value = null;
    isSubmitting.value = true;
    try {
        await action();
    } catch (err) {
        error.value = describeError(err);
    } finally {
        isSubmitting.value = false;
    }
};

const submitCode = () => run(async () => {
    const authDetails = await submitConfirmationCode(props.emailAddress, props.password, code.value.trim());
    login(authDetails);
    await openNextPage();
});

watch(code, (typedCode) => {
    if (/^\d{6}$/.test(typedCode.trim()) && !isSubmitting.value) submitCode();
});
onMounted(() => codeInput.value?.focus());

const requestNewCode = () => run(async () => {
    await resendConfirmationCode(props.emailAddress, props.password);
    code.value = "";
    notice.value = messages.value.confirmEmail.newCodeSent;
});
</script>

<template>
    <form class="space-y-5" @submit.prevent="submitCode">
        <h1 class="text-3xl font-bold">{{ messages.confirmEmail.title }}</h1>
        <p class="text-muted">
            {{ messages.enterCodeSentTo }} <strong class="wrap-anywhere text-ink">{{ emailAddress }}</strong>.
            {{ messages.confirmEmail.cannotFind }}
        </p>
        <div>
            <label for="confirmationCode" class="label">{{ messages.code }}</label>
            <input id="confirmationCode" ref="codeInput" v-model="code" type="text" inputmode="numeric" autocomplete="one-time-code"
                   pattern="\s*[0-9]{6}\s*" :title="messages.codeFormat" required
                   class="field text-center text-2xl tracking-[0.4em]"/>
        </div>
        <p v-if="error" role="alert" class="alert-error">{{ error }}</p>
        <p v-if="notice" role="status" class="alert-success">{{ notice }}</p>
        <button type="submit" class="button button-primary w-full" :disabled="isSubmitting">{{ messages.confirm }}</button>
        <button type="button" class="button button-quiet w-full" :disabled="isSubmitting" @click="requestNewCode">{{ messages.confirmEmail.sendNewCode }}</button>
    </form>
</template>

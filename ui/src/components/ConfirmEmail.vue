<script setup lang="ts">
import {ref} from "vue";
import {describeError} from "../api/describeError.ts";
import {resendConfirmationCode, submitConfirmationCode} from "../api/userAuthenticationApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useNextPage} from "../router/useNextPage.ts";

const props = defineProps<{ emailAddress: string; password: string }>();

const {login} = useAuth();
const openNextPage = useNextPage();

const code = ref("");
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
    login(authDetails.userId, authDetails.username, authDetails.accessToken, authDetails.expiresInSeconds, authDetails.refreshToken, authDetails.refreshExpiresInSeconds);
    await openNextPage();
});

const requestNewCode = () => run(async () => {
    await resendConfirmationCode(props.emailAddress, props.password);
    code.value = "";
    notice.value = "We sent you a new code.";
});
</script>
<template>
    <form @submit.prevent="submitCode" class="overflow-hidden rounded-lg bg-white shadow-lg">
        <div class="p-6">
            <h2 class="text-lg font-medium text-gray-900">Confirm your e-mail address</h2>
            <p class="mt-1 mb-4 text-sm text-gray-600">
                Enter the 6-digit code we sent to <strong class="break-all">{{ emailAddress }}</strong>.
                Can't find it? Check your spam folder.
            </p>
            <label for="confirmationCode" class="block mb-2 text-sm font-medium text-gray-900">Code</label>
            <input v-model="code" id="confirmationCode" type="text" inputmode="numeric" autocomplete="one-time-code"
                   pattern="\s*[0-9]{6}\s*" title="The code consists of 6 digits" placeholder="123456" required
                   class="bg-gray-50 border border-gray-300 text-gray-900 text-lg tracking-widest rounded-lg focus:ring-green-500 focus:border-green-500 block w-full p-2.5"/>
            <p v-if="error" role="alert" class="mt-3 rounded-md bg-red-50 p-3 text-sm font-medium text-red-800">{{ error }}</p>
            <p v-if="notice" role="status" class="mt-3 rounded-md bg-green-50 p-3 text-sm font-medium text-green-800">{{ notice }}</p>
        </div>
        <div class="flex items-center justify-between bg-gray-50 px-6 py-4">
            <button type="button" @click="requestNewCode" :disabled="isSubmitting"
                    class="cursor-pointer text-sm font-medium text-green-600 hover:text-green-700">
                Send a new code
            </button>
            <button type="submit" :disabled="isSubmitting"
                    class="cursor-pointer rounded-md bg-green-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-green-700 focus:outline-none focus:ring-2 focus:ring-green-500 focus:ring-offset-2">
                Confirm
            </button>
        </div>
    </form>
</template>

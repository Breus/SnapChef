<script setup lang="ts">
import {computed, ref} from "vue";
import {describeError} from "../api/describeError.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import {useShoppingLists} from "../shopping/useShoppingLists.ts";
import AppIcon from "./AppIcon.vue";

const {list} = defineProps<{list: ShoppingList}>();
const {messages} = useLanguage();
const {userId} = useAuth();
const {shareList, removeMember} = useShoppingLists();

const isOwner = computed(() => list.owner.userId === userId.value);
const username = ref("");
const error = ref<string | null>(null);
const isSubmitting = ref(false);

const submit = async (request: () => Promise<unknown>) => {
    if (isSubmitting.value) return;
    isSubmitting.value = true;
    error.value = null;
    try {
        await request();
    } catch (failure) {
        error.value = describeError(failure);
    } finally {
        isSubmitting.value = false;
    }
};

const share = () => submit(async () => {
    if (!username.value.trim()) return;
    await shareList(list.id, username.value.trim());
    username.value = "";
});
</script>

<template>
    <section class="panel p-4">
        <h2 class="text-lg font-bold">{{ messages.shopping.sharing }}</h2>
        <p class="text-sm text-muted">{{ messages.shopping.sharingHint }}</p>
        <ul v-if="!isOwner || list.members.length" class="mt-2">
            <li v-if="!isOwner" class="flex min-h-11 items-center gap-2">
                <span class="min-w-0 wrap-anywhere">{{ list.owner.username }}</span>
                <span class="text-sm text-muted">{{ messages.shopping.owner }}</span>
            </li>
            <li v-for="member in list.members" :key="member.userId" class="flex min-h-11 items-center gap-2">
                <span class="min-w-0 flex-1 wrap-anywhere">{{ member.username }}</span>
                <button v-if="isOwner" type="button" class="flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-muted hover:text-red-700"
                        :aria-label="messages.shopping.stopSharingWith(member.username)" :title="messages.shopping.stopSharingWith(member.username)"
                        @click="submit(() => removeMember(list.id, member.userId))">
                    <AppIcon name="close" class="h-5! w-5!"/>
                </button>
            </li>
        </ul>
        <form v-if="isOwner" class="mt-3" @submit.prevent="share">
            <label for="share-with" class="label">{{ messages.shopping.shareWith }}</label>
            <div class="flex gap-2">
                <input id="share-with" v-model="username" type="text" maxlength="50" autocomplete="off" autocapitalize="none" spellcheck="false"
                       enterkeyhint="done" :placeholder="messages.register.username" class="field min-w-0 flex-1"/>
                <button type="submit" class="button" :disabled="isSubmitting">{{ messages.shopping.share }}</button>
            </div>
        </form>
        <p v-if="error" role="alert" class="alert-error mt-3">{{ error }}</p>
    </section>
</template>

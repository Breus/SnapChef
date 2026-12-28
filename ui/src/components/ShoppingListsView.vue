<script setup lang="ts">
import {ref} from "vue";
import {useRouter} from "vue-router";
import {describeError} from "../api/describeError.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import {LIST_NAME_MAX_LENGTH, useCurrentShoppingLists, useShoppingLists} from "../shopping/useShoppingLists.ts";

const {messages} = useLanguage();
const {userId} = useAuth();
const {lists, status, loadLists, createList} = useShoppingLists();
const router = useRouter();
useCurrentShoppingLists();

const newName = ref("");
const error = ref<string | null>(null);
const isCreating = ref(false);

const describeSharing = ({owner, members}: ShoppingList) => {
    if (owner.userId !== userId.value) return messages.value.shopping.sharedBy(owner.username);
    if (members.length > 0) return messages.value.shopping.sharedWith(members.map((member) => member.username).join(", "));
    return null;
};

const countOpenItems = (list: ShoppingList) => list.items.filter((item) => !item.checked).length;

const create = async () => {
    if (isCreating.value) return;
    isCreating.value = true;
    error.value = null;
    try {
        const list = await createList(newName.value.trim() || messages.value.shopping.defaultName);
        await router.push(`/shopping-lists/${list.id}`);
    } catch (failure) {
        error.value = describeError(failure);
    } finally {
        isCreating.value = false;
    }
};
</script>

<template>
    <div class="mx-auto max-w-2xl px-3 pt-4 pb-8 sm:px-6 lg:pt-8">
        <h1 class="mb-3 px-1 text-2xl font-bold">{{ messages.shopping.title }}</h1>
        <p v-if="status === 'loading'" role="status" class="shown-late px-1 py-8 text-muted">{{ messages.shopping.loading }}</p>
        <div v-else-if="status === 'failed'" class="px-1 py-8">
            <p role="alert" class="mb-4">{{ messages.shopping.loadFailed }}</p>
            <button type="button" class="button button-primary" @click="loadLists">{{ messages.tryAgain }}</button>
        </div>
        <template v-else>
            <ul v-if="lists.length" class="panel mb-6 overflow-hidden">
                <li v-for="list in lists" :key="list.id" class="border-b border-line last:border-0">
                    <router-link :to="`/shopping-lists/${list.id}`" class="flex min-h-14 items-center gap-4 px-4 py-3 -outline-offset-3 hover:bg-soft">
                        <span class="min-w-0 flex-1 wrap-anywhere">
                            <span class="block font-semibold">{{ list.name }}</span>
                            <span v-if="describeSharing(list)" class="block text-sm text-muted">{{ describeSharing(list) }}</span>
                        </span>
                        <span class="shrink-0 text-sm text-muted">{{ messages.shopping.itemCount(countOpenItems(list)) }}</span>
                    </router-link>
                </li>
            </ul>
            <p v-else class="mb-6 px-1 text-muted">{{ messages.shopping.noLists }}</p>
            <form class="panel p-4" @submit.prevent="create">
                <label for="new-list" class="label">{{ messages.shopping.newList }}</label>
                <div class="flex gap-2">
                    <input id="new-list" v-model="newName" type="text" :maxlength="LIST_NAME_MAX_LENGTH" enterkeyhint="done"
                           :placeholder="messages.shopping.defaultName" class="field min-w-0 flex-1"/>
                    <button type="submit" class="button button-primary" :disabled="isCreating">{{ messages.shopping.create }}</button>
                </div>
                <p v-if="error" role="alert" class="alert-error mt-3">{{ error }}</p>
            </form>
        </template>
    </div>
</template>

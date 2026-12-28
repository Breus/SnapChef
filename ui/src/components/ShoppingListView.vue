<script setup lang="ts">
import {computed, nextTick, ref, useTemplateRef} from "vue";
import {useRoute, useRouter} from "vue-router";
import {describeError} from "../api/describeError.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type {ShoppingListItem} from "../models/domain/ShoppingList.ts";
import {ITEM_MAX_LENGTH, LIST_NAME_MAX_LENGTH, useCurrentShoppingLists, useShoppingLists} from "../shopping/useShoppingLists.ts";
import AppIcon from "./AppIcon.vue";
import ConfirmDialog from "./ConfirmDialog.vue";
import {splitPastedList} from "./editableRows.ts";
import MessagePage from "./MessagePage.vue";
import ShoppingListItemRow from "./ShoppingListItemRow.vue";
import ShoppingListSharing from "./ShoppingListSharing.vue";

const {messages} = useLanguage();
const {userId} = useAuth();
const router = useRouter();
const shoppingLists = useShoppingLists();
const {lists, status, loadLists} = shoppingLists;
useCurrentShoppingLists();

const listId = Number(useRoute().params.id);
const list = computed(() => lists.value.find((candidate) => candidate.id === listId));
const isOwner = computed(() => list.value?.owner.userId === userId.value);
const openItems = computed(() => list.value?.items.filter((item) => !item.checked) ?? []);
const checkedItems = computed(() => list.value?.items.filter((item) => item.checked) ?? []);

const error = ref<string | null>(null);
const newItem = ref("");
const removedItem = ref<ShoppingListItem | null>(null);
const newName = ref<string | null>(null);
const nameInput = useTemplateRef("nameInput");
const isAskingToLeave = ref(false);
const isLeaving = ref(false);
const leaveError = ref<string | null>(null);

/** Makes a change, and tells the user when it fails. */
const attempt = async (request: Promise<unknown>) => {
    error.value = null;
    try {
        await request;
        return true;
    } catch (failure) {
        error.value = describeError(failure);
        return false;
    }
};

const addNewItem = async () => {
    const description = newItem.value.trim();
    if (!description) return;
    newItem.value = "";
    if (!(await attempt(shoppingLists.addItems(listId, [description]))) && !newItem.value) {
        newItem.value = description;
    }
};

const addPastedItems = (event: ClipboardEvent) => {
    const descriptions = splitPastedList(event.clipboardData?.getData("text/plain") ?? "");
    if (descriptions.length < 2) return;
    event.preventDefault();
    attempt(shoppingLists.addItems(listId, descriptions.map((description) => description.slice(0, ITEM_MAX_LENGTH))));
};

const removeItem = async (item: ShoppingListItem) => {
    if (await attempt(shoppingLists.deleteItem(listId, item.id))) removedItem.value = item;
};

const undoRemove = () => {
    if (!removedItem.value) return;
    attempt(shoppingLists.addItems(listId, [removedItem.value.description]));
    removedItem.value = null;
};

const startRenaming = async () => {
    newName.value = list.value?.name ?? "";
    await nextTick();
    nameInput.value?.focus();
};

const rename = async () => {
    const name = newName.value?.trim();
    if (!name || name === list.value?.name || (await attempt(shoppingLists.renameList(listId, name)))) {
        newName.value = null;
    }
};

const leave = async () => {
    if (userId.value === null) return;
    isLeaving.value = true;
    leaveError.value = null;
    try {
        await (isOwner.value ? shoppingLists.deleteList(listId) : shoppingLists.removeMember(listId, userId.value));
        await router.replace("/shopping-lists");
    } catch (failure) {
        leaveError.value = describeError(failure);
        isLeaving.value = false;
    }
};
</script>

<template>
    <div v-if="list" class="mx-auto max-w-2xl px-3 pt-2 pb-8 sm:px-6 lg:pt-6">
        <router-link to="/shopping-lists" class="inline-flex min-h-11 items-center gap-0.5 pr-3 text-muted hover:text-ink">
            <AppIcon name="back" class="h-5! w-5!"/> {{ messages.shopping.title }}
        </router-link>
        <form v-if="newName !== null" class="mb-3 flex gap-2" @submit.prevent="rename">
            <h1 class="sr-only">{{ list.name }}</h1>
            <input ref="nameInput" v-model="newName" type="text" :maxlength="LIST_NAME_MAX_LENGTH" enterkeyhint="done"
                   :aria-label="messages.shopping.listName" class="field min-w-0 flex-1" @keydown.esc.prevent="newName = null"/>
            <button type="submit" class="button button-primary">{{ messages.form.save }}</button>
        </form>
        <div v-else class="mb-3 flex items-center gap-1 px-1">
            <h1 class="min-w-0 text-2xl font-bold wrap-anywhere">{{ list.name }}</h1>
            <button v-if="isOwner" type="button" class="flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-muted hover:text-ink"
                    :aria-label="messages.shopping.rename" :title="messages.shopping.rename" @click="startRenaming">
                <AppIcon name="pencil" class="h-5! w-5!"/>
            </button>
        </div>

        <form class="mb-3 flex gap-2" @submit.prevent="addNewItem">
            <input v-model="newItem" type="text" :maxlength="ITEM_MAX_LENGTH" enterkeyhint="done" autocomplete="off"
                   :aria-label="messages.shopping.addItem" :placeholder="messages.shopping.addItem" class="field min-w-0 flex-1" @paste="addPastedItems"/>
            <button type="submit" class="button button-primary">{{ messages.shopping.add }}</button>
        </form>
        <p v-if="error" role="alert" class="alert-error mb-3">{{ error }}</p>
        <div aria-live="polite">
            <div v-if="removedItem" class="mb-3 flex items-center justify-between rounded-card bg-soft pl-3 text-sm">
                <span class="min-w-0 truncate">{{ messages.form.removed(removedItem.description) }}</span>
                <button type="button" class="h-11 shrink-0 px-4 font-semibold text-accent" @click="undoRemove">{{ messages.form.undo }}</button>
            </div>
        </div>

        <ul v-if="openItems.length" class="panel mb-5">
            <ShoppingListItemRow v-for="item in openItems" :key="item.id" :item="item"
                                 @check="attempt(shoppingLists.setItemChecked(listId, item.id, $event))"
                                 @rename="attempt(shoppingLists.renameItem(listId, item.id, $event))" @remove="removeItem(item)"/>
        </ul>
        <p v-else class="mb-5 px-1 py-4 text-muted">{{ checkedItems.length ? messages.shopping.allChecked : messages.shopping.empty }}</p>

        <section v-if="checkedItems.length" class="mb-5">
            <div class="flex items-center justify-between gap-2 px-1">
                <h2 class="font-semibold text-muted">{{ messages.shopping.checked }}</h2>
                <button type="button" class="button button-quiet px-3 text-sm" @click="attempt(shoppingLists.deleteCheckedItems(listId))">{{ messages.shopping.removeChecked }}</button>
            </div>
            <ul class="panel">
                <ShoppingListItemRow v-for="item in checkedItems" :key="item.id" :item="item"
                                     @check="attempt(shoppingLists.setItemChecked(listId, item.id, $event))"
                                     @rename="attempt(shoppingLists.renameItem(listId, item.id, $event))" @remove="removeItem(item)"/>
            </ul>
        </section>

        <ShoppingListSharing :list="list"/>
        <button type="button" class="button button-quiet mt-3 px-3 text-sm text-muted" @click="isAskingToLeave = true">
            {{ isOwner ? messages.shopping.deleteList : messages.shopping.leaveList }}
        </button>
        <ConfirmDialog v-if="isAskingToLeave" :title="isOwner ? messages.shopping.deleteTitle : messages.shopping.leaveTitle"
                       :message="isOwner ? messages.shopping.deleteMessage(list.name) : messages.shopping.leaveMessage(list.name)"
                       :confirm-label="isOwner ? messages.recipe.delete : messages.shopping.leave" :error="leaveError" :busy="isLeaving"
                       @confirm="leave" @cancel="isAskingToLeave = false; leaveError = null"/>
    </div>
    <p v-else-if="status === 'loading'" role="status" class="shown-late px-4 py-16 text-center text-muted">{{ messages.shopping.loading }}</p>
    <MessagePage v-else-if="status === 'failed'" :title="messages.shopping.loadFailed" :message="messages.recipe.failedMessage">
        <button type="button" class="button button-primary" @click="loadLists">{{ messages.tryAgain }}</button>
    </MessagePage>
    <MessagePage v-else-if="!isLeaving" :title="messages.shopping.notFoundTitle" :message="messages.shopping.notFoundMessage">
        <router-link to="/shopping-lists" class="button button-primary">{{ messages.shopping.title }}</router-link>
    </MessagePage>
</template>

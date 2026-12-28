<script setup lang="ts">
import {computed, ref} from "vue";
import {
    acceptShoppingListInvitation,
    declineShoppingListInvitation,
    deleteCheckedShoppingListItems,
    deleteShoppingListItem,
    updateShoppingListItem,
} from "../api/shoppingListApi.ts";
import {describeError} from "../api/describeError.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import type {ShoppingListItem} from "../models/domain/ShoppingList.ts";
import {ITEM_MAX_LENGTH, useCurrentShoppingList, useShoppingList} from "../shopping/useShoppingList.ts";
import {splitPastedList} from "./editableRows.ts";
import MessagePage from "./MessagePage.vue";
import ShoppingListItemRow from "./ShoppingListItemRow.vue";
import ShoppingListSharing from "./ShoppingListSharing.vue";

const {messages} = useLanguage();
const {list, loadFailed, loadList, change, addItems, setItemChecked} = useShoppingList();
useCurrentShoppingList();

const openItems = computed(() => list.value?.items.filter((item) => !item.checked) ?? []);
const checkedItems = computed(() => list.value?.items.filter((item) => item.checked) ?? []);

const error = ref<string | null>(null);
const newItem = ref("");
const removedItem = ref<ShoppingListItem | null>(null);

const succeeds = async (request: Promise<void>) => {
    error.value = null;
    try {
        await request;
        return true;
    } catch (failure) {
        error.value = describeError(failure);
        return false;
    }
};
const attempt = (request: () => Promise<ShoppingList>) => succeeds(change(request));

const addNewItem = async () => {
    const description = newItem.value.trim();
    if (!description) return;
    newItem.value = "";
    if (!(await succeeds(addItems([description]))) && !newItem.value) {
        newItem.value = description;
    }
};

const addPastedItems = (event: ClipboardEvent) => {
    const descriptions = splitPastedList(event.clipboardData?.getData("text/plain") ?? "");
    if (descriptions.length < 2) return;
    event.preventDefault();
    succeeds(addItems(descriptions.map((description) => description.slice(0, ITEM_MAX_LENGTH))));
};

const removeItem = async (item: ShoppingListItem) => {
    if (await attempt(() => deleteShoppingListItem(item.id))) removedItem.value = item;
};

const undoRemove = () => {
    if (!removedItem.value) return;
    succeeds(addItems([removedItem.value.description]));
    removedItem.value = null;
};
</script>

<template>
    <div v-if="list" class="mx-auto max-w-2xl px-3 pt-4 pb-8 sm:px-6 lg:pt-8">
        <h1 class="sr-only">{{ messages.shopping.title }}</h1>
        <section v-for="invitation in list.invitations" :key="invitation.id" class="mb-3 rounded-card bg-soft p-4">
            <p class="font-semibold wrap-anywhere">{{ messages.shopping.invitation(invitation.ownerName) }}</p>
            <p v-if="list.items.length" class="text-sm">{{ messages.shopping.invitationHint }}</p>
            <div class="mt-3 flex gap-2">
                <button type="button" class="button button-primary flex-1" @click="attempt(() => acceptShoppingListInvitation(invitation.id))">{{ messages.shopping.join }}</button>
                <button type="button" class="button flex-1" @click="attempt(() => declineShoppingListInvitation(invitation.id))">{{ messages.shopping.decline }}</button>
            </div>
        </section>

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
            <ShoppingListItemRow v-for="item in openItems" :key="item.id" :item="item" @check="succeeds(setItemChecked(item.id, $event))"
                                 @rename="(description) => attempt(() => updateShoppingListItem(item.id, {description}))" @remove="removeItem(item)"/>
        </ul>
        <p v-else class="mb-5 px-1 py-4 text-muted">{{ checkedItems.length ? messages.shopping.allChecked : messages.shopping.empty }}</p>

        <section v-if="checkedItems.length" class="mb-5">
            <div class="flex items-center justify-between gap-2 px-1">
                <h2 class="font-semibold text-muted">{{ messages.shopping.checked }}</h2>
                <button type="button" class="button button-quiet px-3 text-accent" @click="attempt(deleteCheckedShoppingListItems)">{{ messages.shopping.removeChecked }}</button>
            </div>
            <ul class="panel">
                <ShoppingListItemRow v-for="item in checkedItems" :key="item.id" :item="item" @check="succeeds(setItemChecked(item.id, $event))"
                                     @rename="(description) => attempt(() => updateShoppingListItem(item.id, {description}))" @remove="removeItem(item)"/>
            </ul>
        </section>

        <ShoppingListSharing :list="list" :attempt="attempt"/>
    </div>
    <MessagePage v-else-if="loadFailed" :title="messages.shopping.loadFailed" :message="messages.recipe.failedMessage">
        <button type="button" class="button button-primary" @click="loadList">{{ messages.tryAgain }}</button>
    </MessagePage>
    <p v-else role="status" class="shown-late px-4 py-16 text-center text-muted">{{ messages.shopping.loading }}</p>
</template>

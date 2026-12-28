<script setup lang="ts">
import {nextTick, ref, useTemplateRef} from "vue";
import {useLanguage} from "../i18n/useLanguage.ts";
import type {ShoppingListItem} from "../models/domain/ShoppingList.ts";
import {ITEM_MAX_LENGTH} from "../shopping/useShoppingLists.ts";
import AppIcon from "./AppIcon.vue";

const {messages} = useLanguage();
const {item} = defineProps<{item: ShoppingListItem}>();
const emit = defineEmits<{check: [checked: boolean]; rename: [description: string]; remove: []}>();

const isEditing = ref(false);
const text = ref("");
const input = useTemplateRef("input");
const editButton = useTemplateRef("editButton");

const startEditing = async () => {
    text.value = item.description;
    isEditing.value = true;
    await nextTick();
    input.value?.focus();
};

const stopEditing = async (returnFocus: boolean) => {
    isEditing.value = false;
    await nextTick();
    if (returnFocus) editButton.value?.focus();
};

/** Saves the text, unless it is unchanged or empty. */
const save = (returnFocus: boolean) => {
    if (!isEditing.value) return;
    const description = text.value.trim();
    if (description && description !== item.description) emit("rename", description);
    stopEditing(returnFocus);
};
</script>

<template>
    <li class="flex min-h-12 items-center border-b border-line pr-1 last:border-0">
        <form v-if="isEditing" class="flex flex-1 gap-2 p-1.5 pr-0.5" @submit.prevent="save(true)">
            <input ref="input" v-model="text" type="text" :maxlength="ITEM_MAX_LENGTH" enterkeyhint="done"
                   :aria-label="messages.shopping.editItem(item.description)" class="field min-w-0 flex-1"
                   @keydown.esc.prevent="stopEditing(true)" @blur="save(false)"/>
            <button type="submit" class="button button-primary" @mousedown.prevent>{{ messages.form.save }}</button>
        </form>
        <template v-else>
            <label class="flex min-w-0 flex-1 cursor-pointer items-start gap-3 py-3 pl-4 has-checked:text-muted has-checked:line-through">
                <input type="checkbox" :checked="item.checked" class="mt-0.5 h-5 w-5 shrink-0 accent-accent"
                       @change="emit('check', ($event.target as HTMLInputElement).checked)"/>
                <span class="min-w-0 wrap-anywhere">{{ item.description }}</span>
            </label>
            <button ref="editButton" type="button" class="flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-muted hover:text-ink"
                    :aria-label="messages.shopping.editItem(item.description)" @click="startEditing">
                <AppIcon name="pencil" class="h-5! w-5!"/>
            </button>
            <button type="button" class="flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-muted hover:text-red-700"
                    :aria-label="messages.shopping.removeItem(item.description)" @click="emit('remove')">
                <AppIcon name="close" class="h-5! w-5!"/>
            </button>
        </template>
    </li>
</template>

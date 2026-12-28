<script setup lang="ts">
import {computed, onMounted, ref, useTemplateRef, watch} from "vue";
import {describeError} from "../api/describeError.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type Ingredient from "../models/domain/Ingredient.ts";
import {LIST_NAME_MAX_LENGTH, useShoppingLists} from "../shopping/useShoppingLists.ts";

const {ingredients, checkedIngredients} = defineProps<{
    ingredients: Ingredient[];
    /** The positions of the ingredients that the user already has. */
    checkedIngredients: number[];
}>();
const emit = defineEmits<{close: []}>();

const NEW_LIST = "new";
const LAST_LIST_KEY = "shoppingListId";

const {messages} = useLanguage();
const {lists, status, loadLists, createList, addItems} = useShoppingLists();

const dialog = useTemplateRef("dialog");
const chosen = ref(ingredients.map((_, index) => index).filter((index) => !checkedIngredients.includes(index)));
const chosenListId = ref<number | typeof NEW_LIST>(NEW_LIST);
const newListName = ref("");
const error = ref<string | null>(null);
const isAdding = ref(false);
const addedTo = ref<{listId: number; name: string; count: number} | null>(null);

const areAllChosen = computed(() => chosen.value.length === ingredients.length);
const toggleAll = () => {
    chosen.value = areAllChosen.value ? [] : ingredients.map((_, index) => index);
};

const add = async () => {
    if (isAdding.value || chosen.value.length === 0) return;
    isAdding.value = true;
    error.value = null;
    try {
        if (chosenListId.value === NEW_LIST) {
            const newList = await createList(newListName.value.trim() || messages.value.shopping.defaultName);
            chosenListId.value = newList.id;
        }
        const descriptions = ingredients.filter((_, index) => chosen.value.includes(index)).map((ingredient) => ingredient.description);
        const list = await addItems(chosenListId.value, descriptions);
        localStorage.setItem(LAST_LIST_KEY, String(list.id));
        addedTo.value = {listId: list.id, name: list.name, count: descriptions.length};
    } catch (failure) {
        error.value = describeError(failure);
    } finally {
        isAdding.value = false;
    }
};

watch(status, (currentStatus) => {
    if (currentStatus !== "ready") return;
    const lastListId = Number(localStorage.getItem(LAST_LIST_KEY));
    chosenListId.value = (lists.value.find((list) => list.id === lastListId) ?? lists.value[0])?.id ?? NEW_LIST;
}, {immediate: true});

onMounted(() => {
    dialog.value?.showModal();
    loadLists();
});
</script>

<template>
    <dialog ref="dialog" class="m-auto max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-md rounded-card bg-surface text-ink" aria-labelledby="shopping-title"
            @cancel.prevent="emit('close')">
        <div v-if="addedTo" class="p-5" role="status">
            <h2 id="shopping-title" class="mb-5 text-xl font-bold wrap-anywhere">{{ messages.shopping.added(addedTo.count, addedTo.name) }}</h2>
            <div class="flex justify-end gap-3">
                <button type="button" class="button" @click="emit('close')">{{ messages.shopping.close }}</button>
                <router-link :to="`/shopping-lists/${addedTo.listId}`" class="button button-primary">{{ messages.shopping.showList }}</router-link>
            </div>
        </div>
        <form v-else class="flex max-h-[calc(100dvh-2rem)] flex-col" @submit.prevent="add">
            <div class="flex flex-wrap items-center justify-between gap-x-2 px-5 pt-4">
                <h2 id="shopping-title" class="text-xl font-bold">{{ messages.shopping.addToList }}</h2>
                <button type="button" class="button button-quiet px-2 text-sm whitespace-nowrap text-accent" @click="toggleAll">{{ areAllChosen ? messages.shopping.chooseNone : messages.shopping.chooseAll }}</button>
            </div>
            <ul class="min-h-24 flex-1 overflow-y-auto px-5 py-1">
                <li v-for="(ingredient, index) in ingredients" :key="index" class="border-b border-line last:border-0">
                    <label class="flex min-h-11 cursor-pointer items-start gap-3 py-2.5">
                        <input v-model="chosen" type="checkbox" :value="index" class="mt-0.5 h-5 w-5 shrink-0 accent-accent"/>
                        <span class="min-w-0 wrap-anywhere">{{ ingredient.description }}</span>
                    </label>
                </li>
            </ul>
            <div class="border-t border-line px-5 py-4">
                <p v-if="status === 'loading'" role="status" class="shown-late mb-3 text-muted">{{ messages.shopping.loading }}</p>
                <div v-else-if="status === 'failed'" class="mb-3">
                    <p role="alert">{{ messages.shopping.loadFailed }}</p>
                    <button type="button" class="button mt-2" @click="loadLists">{{ messages.tryAgain }}</button>
                </div>
                <template v-else>
                    <template v-if="lists.length">
                        <label for="shopping-list" class="label">{{ messages.shopping.list }}</label>
                        <select id="shopping-list" v-model="chosenListId" class="field mb-3">
                            <option v-for="list in lists" :key="list.id" :value="list.id">{{ list.name }}</option>
                            <option :value="NEW_LIST">{{ messages.shopping.newList }}</option>
                        </select>
                    </template>
                    <template v-if="chosenListId === NEW_LIST">
                        <label for="shopping-list-name" class="label">{{ messages.shopping.newListName }}</label>
                        <input id="shopping-list-name" v-model="newListName" type="text" :maxlength="LIST_NAME_MAX_LENGTH"
                               :placeholder="messages.shopping.defaultName" class="field mb-3"/>
                    </template>
                </template>
                <p v-if="error" role="alert" class="alert-error mb-3">{{ error }}</p>
                <div class="flex justify-end gap-3">
                    <button type="button" class="button button-quiet px-3" @click="emit('close')">{{ messages.cancel }}</button>
                    <button type="submit" class="button button-primary whitespace-nowrap" :disabled="isAdding || status !== 'ready' || chosen.length === 0">{{ messages.shopping.addCount(chosen.length) }}</button>
                </div>
            </div>
        </form>
    </dialog>
</template>

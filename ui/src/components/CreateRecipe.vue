<script setup lang="ts">
import {useAuth} from "../auth/useAuth.ts";
import type {Messages} from "../i18n/en.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import {computed, nextTick, onMounted, onUnmounted, ref, useTemplateRef} from "vue";
import {onBeforeRouteLeave, useRoute, useRouter} from "vue-router";
import {describeError} from "../api/describeError.ts";
import {createRecipe, getRecipeById, updateRecipe} from "../api/recipeApi.ts";
import {type PreparationTime, preparationTimes} from "../models/domain/PreparationTime.ts";
import type RecipeCreateDto from "../models/dto/RecipeCreateDto.ts";
import {useRecipes} from "../recipes/useRecipes.ts";
import EditableList from "./EditableList.vue";
import {createRows, filledTexts} from "./editableRows.ts";

const TITLE_MIN_LENGTH = 3;
const TITLE_MAX_LENGTH = 100;
const DESCRIPTION_MAX_LENGTH = 2000;
const MAX_SERVINGS = 100;
const MAX_ITEMS = 50;
const INGREDIENT_MAX_LENGTH = 200;
const STEP_MAX_LENGTH = 400;

type FieldName = "title" | "numServings" | "ingredients" | "steps";

const {messages} = useLanguage();
const router = useRouter();
const route = useRoute();
const {loadRecipes} = useRecipes();
const {userId, isAdmin} = useAuth();
const recipeId = route.params.id ? Number(route.params.id) : null;

const title = ref("");
const description = ref("");
const numServings = ref<number | "">(4);
const preparationTime = ref<PreparationTime>("MIN_15_30");
const ingredients = ref(createRows([]));
const steps = ref(createRows([]));

const titleInput = useTemplateRef("titleInput");
const descriptionInput = useTemplateRef("descriptionInput");
const numServingsInput = useTemplateRef("numServingsInput");
const ingredientList = useTemplateRef("ingredientList");
const stepList = useTemplateRef("stepList");

const saveButton = useTemplateRef("saveButton");

const isApple = /Mac|iPhone|iPad/.test(navigator.platform);

const isLoading = ref(recipeId !== null);
const loadError = ref<string | null>(null);
const isSubmitting = ref(false);
const submitError = ref<string | null>(null);
const triedToSave = ref(false);

const recipeToSave = computed<RecipeCreateDto>(() => ({
    title: title.value.trim(),
    description: description.value.trim(),
    numServings: Number(numServings.value),
    preparationTime: preparationTime.value,
    ingredients: filledTexts(ingredients.value).map((text) => ({description: text})),
    preparationSteps: filledTexts(steps.value).map((text) => ({description: text})),
}));

const savedContent = ref(JSON.stringify(recipeToSave.value));
const hasUnsavedChanges = () => !loadError.value && JSON.stringify(recipeToSave.value) !== savedContent.value;

const describeListProblem = (items: {description: string}[], itemMessages: Messages["stepItems"], maxLength: number) => {
    if (items.length === 0) return itemMessages.missing;
    if (items.length > MAX_ITEMS) return itemMessages.tooMany(MAX_ITEMS, items.length);
    const tooLong = items.find((item) => item.description.length > maxLength);
    return tooLong && itemMessages.tooLong(tooLong.description.slice(0, 30), maxLength);
};

const fieldErrors = computed<Partial<Record<FieldName, string>>>(() => {
    if (!triedToSave.value) return {};
    const recipe = recipeToSave.value;
    return {
        title: recipe.title.length < TITLE_MIN_LENGTH ? messages.value.form.titleTooShort(TITLE_MIN_LENGTH) : undefined,
        numServings: Number.isInteger(recipe.numServings) && recipe.numServings >= 1 && recipe.numServings <= MAX_SERVINGS
            ? undefined : messages.value.form.invalidServings,
        ingredients: describeListProblem(recipe.ingredients, messages.value.ingredientItems, INGREDIENT_MAX_LENGTH),
        steps: describeListProblem(recipe.preparationSteps, messages.value.stepItems, STEP_MAX_LENGTH),
    };
});

const changeServings = (difference: number) => {
    numServings.value = Math.min(Math.max((Number(numServings.value) || 0) + difference, 1), MAX_SERVINGS);
};

const focusFirstError = async () => {
    await nextTick();
    if (fieldErrors.value.title) titleInput.value?.focus();
    else if (fieldErrors.value.numServings) numServingsInput.value?.focus();
    else if (fieldErrors.value.ingredients) ingredientList.value?.focusLast();
    else if (fieldErrors.value.steps) stepList.value?.focusLast();
};

const submitForm = async () => {
    if (isSubmitting.value) return;
    submitError.value = null;
    triedToSave.value = true;
    if (Object.values(fieldErrors.value).some(Boolean)) {
        await focusFirstError();
        return;
    }
    isSubmitting.value = true;
    try {
        let savedRecipeId = recipeId;
        if (savedRecipeId === null) {
            savedRecipeId = await createRecipe(recipeToSave.value);
        } else {
            await updateRecipe(savedRecipeId, recipeToSave.value);
        }
        savedContent.value = JSON.stringify(recipeToSave.value);
        await loadRecipes();
        await router.replace(`/recipe/${savedRecipeId}`);
    } catch (err) {
        console.error("Failed to save recipe:", err);
        submitError.value = `${messages.value.form.notSaved} ${describeError(err)}`;
    } finally {
        isSubmitting.value = false;
    }
};

const loadRecipe = async (id: number) => {
    try {
        const recipe = await getRecipeById(id);
        if (recipe.author?.userId !== String(userId.value) && !isAdmin.value) {
            await router.replace(`/recipe/${id}`);
            return;
        }
        title.value = recipe.title;
        description.value = recipe.description ?? "";
        numServings.value = recipe.numServings;
        preparationTime.value = recipe.preparationTime;
        ingredients.value = createRows(recipe.ingredients.map((ingredient) => ingredient.description));
        steps.value = createRows(recipe.preparationSteps.map((step) => step.description));
        savedContent.value = JSON.stringify(recipeToSave.value);
    } catch (err) {
        console.error("Failed to load recipe:", err);
        loadError.value = messages.value.form.loadFailed;
    } finally {
        isLoading.value = false;
    }
};

const warnBeforeUnload = (event: BeforeUnloadEvent) => {
    if (hasUnsavedChanges()) event.preventDefault();
};

onBeforeRouteLeave(() => !hasUnsavedChanges() || window.confirm(messages.value.form.leaveWithoutSaving));

onMounted(async () => {
    window.addEventListener("beforeunload", warnBeforeUnload);
    if (recipeId !== null) await loadRecipe(recipeId);
    else if (window.matchMedia("(pointer: fine)").matches) titleInput.value?.focus();
});
onUnmounted(() => window.removeEventListener("beforeunload", warnBeforeUnload));
</script>

<template>
    <div class="py-4 sm:py-8">
        <div class="mx-auto max-w-2xl px-3 sm:px-4">
            <h1 class="mb-4 px-1 text-2xl font-bold">
                {{ recipeId === null ? messages.form.newTitle : messages.form.editTitle }}
            </h1>

            <p v-if="isLoading" class="shown-late px-2 text-muted">{{ messages.loadingRecipe }}</p>
            <div v-else-if="loadError" class="px-2">
                <p role="alert" class="mb-4 text-red-800">{{ loadError }}</p>
                <router-link to="/" class="text-link">{{ messages.form.backToRecipes }}</router-link>
            </div>

            <form v-else novalidate class="panel" @submit.prevent="submitForm"
                  @keydown.enter.ctrl.capture.prevent.stop="submitForm" @keydown.enter.meta.capture.prevent.stop="submitForm">
                <div class="space-y-6 p-4 sm:p-6">
                    <div>
                        <label for="title" class="label">{{ messages.form.title }}</label>
                        <input id="title" ref="titleInput" v-model="title" type="text" :maxlength="TITLE_MAX_LENGTH"
                               enterkeyhint="next" :placeholder="messages.form.titleExample" class="field"
                               aria-describedby="title-error" @keydown.enter.prevent="descriptionInput?.focus()"/>
                        <p v-if="fieldErrors.title" id="title-error" role="alert" class="mt-1 text-sm text-red-800">{{ fieldErrors.title }}</p>
                    </div>

                    <div>
                        <label for="description" class="label">
                            {{ messages.form.description }} <span class="font-normal text-muted">{{ messages.form.optional }}</span>
                        </label>
                        <textarea id="description" ref="descriptionInput" v-model="description" rows="2"
                                  :maxlength="DESCRIPTION_MAX_LENGTH" class="field min-h-18 resize-none field-sizing-content"></textarea>
                    </div>

                    <div class="grid grid-cols-2 gap-4">
                        <div>
                            <label for="preparationTime" class="label">{{ messages.form.time }}</label>
                            <select id="preparationTime" v-model="preparationTime" class="field">
                                <option v-for="time in preparationTimes" :key="time" :value="time">{{ messages.timeRanges[time] }}</option>
                            </select>
                        </div>
                        <div>
                            <label for="numServings" class="label">{{ messages.form.servings }}</label>
                            <div class="relative">
                                <input id="numServings" ref="numServingsInput" v-model.number="numServings" type="number"
                                       inputmode="numeric" enterkeyhint="next" min="1" :max="MAX_SERVINGS"
                                       class="field appearance-textfield px-11 text-center" aria-describedby="servings-error"
                                       @focus="numServingsInput?.select()" @keydown.enter.prevent="ingredientList?.focusFirst()"/>
                                <button type="button" tabindex="-1" class="absolute inset-y-0 left-0 w-11 text-xl text-accent"
                                        :aria-label="messages.form.fewerServings" @click="changeServings(-1)">−</button>
                                <button type="button" tabindex="-1" class="absolute inset-y-0 right-0 w-11 text-xl text-accent"
                                        :aria-label="messages.form.moreServings" @click="changeServings(1)">+</button>
                            </div>
                            <p v-if="fieldErrors.numServings" id="servings-error" role="alert" class="mt-1 text-sm text-red-800">{{ fieldErrors.numServings }}</p>
                        </div>
                    </div>

                    <section>
                        <h2 class="text-xl font-semibold">{{ messages.ingredients }}</h2>
                        <p class="mb-3 text-sm text-muted">{{ messages.form.ingredientsHint }}</p>
                        <p v-if="fieldErrors.ingredients" id="ingredients-error" role="alert" class="mb-2 text-sm text-red-800">{{ fieldErrors.ingredients }}</p>
                        <EditableList ref="ingredientList" v-model="ingredients" :item-messages="messages.ingredientItems"
                                      :first-placeholder="messages.form.ingredientExample" error-id="ingredients-error"
                                      @finished="stepList?.focusFirst()"/>
                    </section>

                    <section>
                        <h2 class="mb-3 text-xl font-semibold">{{ messages.instructions }}</h2>
                        <p v-if="fieldErrors.steps" id="steps-error" role="alert" class="mb-2 text-sm text-red-800">{{ fieldErrors.steps }}</p>
                        <EditableList ref="stepList" v-model="steps" :item-messages="messages.stepItems" numbered
                                      :first-placeholder="messages.form.stepExample" error-id="steps-error"
                                      @finished="saveButton?.focus()"/>
                    </section>
                </div>

                <div class="sticky bottom-0 z-10 rounded-b-card border-t border-line bg-surface px-4 py-3 sm:px-6 pb-[max(0.75rem,env(safe-area-inset-bottom))]">
                    <p v-if="submitError" role="alert" class="mb-2 text-sm text-red-800">{{ submitError }}</p>
                    <div class="flex items-center justify-end gap-3">
                        <p class="mr-auto hidden text-sm text-muted lg:pointer-fine:block">
                            <kbd class="font-sans">{{ isApple ? "⌥" : "Alt" }} ↑↓</kbd> {{ messages.form.moveShortcut }}<br/>
                            <kbd class="font-sans">{{ isApple ? "⌘" : "Ctrl" }} Enter</kbd> {{ messages.form.saveShortcut }}
                        </p>
                        <button type="button" class="button button-quiet"
                                @click="router.push(recipeId === null ? '/' : `/recipe/${recipeId}`)">
                            {{ messages.cancel }}
                        </button>
                        <button ref="saveButton" type="submit" :disabled="isSubmitting"
                                class="button button-primary flex-1 sm:flex-none">
                            {{ isSubmitting ? messages.form.saving : messages.form.save }}
                        </button>
                    </div>
                </div>
            </form>
        </div>
    </div>
</template>

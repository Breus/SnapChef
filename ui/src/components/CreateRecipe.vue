<script setup lang="ts">
import {computed, nextTick, onMounted, onUnmounted, ref, useTemplateRef} from "vue";
import {onBeforeRouteLeave, useRoute, useRouter} from "vue-router";
import {describeError} from "../api/describeError.ts";
import {createRecipe, getRecipeById, updateRecipe} from "../api/recipeApi.ts";
import {PreparationTime} from "../models/domain/PreparationTime.ts";
import type RecipeCreateDto from "../models/dto/RecipeCreateDto.ts";
import EditableList from "./EditableList.vue";
import {createRows, filledTexts} from "./editableRows.ts";

const TITLE_MIN_LENGTH = 5;
const TITLE_MAX_LENGTH = 100;
const DESCRIPTION_MAX_LENGTH = 2000;
const MAX_ITEMS = 50;
const INGREDIENT_MAX_LENGTH = 200;
const STEP_MAX_LENGTH = 400;

const fieldClass = "block w-full min-h-11 rounded-lg border border-gray-300 bg-gray-50 px-3 py-2 text-base text-gray-900 placeholder:text-gray-500 focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600";

type FieldName = "title" | "numServings" | "ingredients" | "steps";

const router = useRouter();
const route = useRoute();
const recipeId = route.params.id ? Number(route.params.id) : null;

const title = ref("");
const description = ref("");
const numServings = ref<number | "">(4);
const preparationTime = ref<PreparationTime>(PreparationTime.MIN_15_30);
const ingredients = ref(createRows([]));
const steps = ref(createRows([]));

const titleInput = useTemplateRef("titleInput");
const descriptionInput = useTemplateRef("descriptionInput");
const numServingsInput = useTemplateRef("numServingsInput");
const ingredientList = useTemplateRef("ingredientList");
const stepList = useTemplateRef("stepList");

const isLoading = ref(recipeId !== null);
const loadError = ref<string | null>(null);
const isSubmitting = ref(false);
const submitError = ref<string | null>(null);
const triedToSave = ref(false);

const recipeToSave = computed<RecipeCreateDto>(() => ({
    title: title.value.trim(),
    description: description.value.trim(),
    numServings: Number(numServings.value),
    preparationTime: Object.entries(PreparationTime).find(([, label]) => label === preparationTime.value)?.[0] as PreparationTime,
    ingredients: filledTexts(ingredients.value).map((text) => ({description: text})),
    preparationSteps: filledTexts(steps.value).map((text) => ({description: text})),
}));

const savedContent = ref(JSON.stringify(recipeToSave.value));
const hasUnsavedChanges = () => !loadError.value && JSON.stringify(recipeToSave.value) !== savedContent.value;

const describeListProblem = (items: {description: string}[], itemName: string, maxLength: number) => {
    if (items.length === 0) return `Add at least one ${itemName}.`;
    if (items.length > MAX_ITEMS) return `A recipe can have at most ${MAX_ITEMS} ${itemName}s, this one has ${items.length}.`;
    const tooLong = items.find((item) => item.description.length > maxLength);
    return tooLong && `“${tooLong.description.slice(0, 30)}…” is too long, use at most ${maxLength} characters per ${itemName}.`;
};

const fieldErrors = computed<Partial<Record<FieldName, string>>>(() => {
    if (!triedToSave.value) return {};
    const recipe = recipeToSave.value;
    return {
        title: recipe.title.length < TITLE_MIN_LENGTH ? `Give your recipe a title of at least ${TITLE_MIN_LENGTH} characters.` : undefined,
        numServings: Number.isInteger(recipe.numServings) && recipe.numServings >= 1 && recipe.numServings <= 100
            ? undefined : "Enter a whole number from 1 to 100.",
        ingredients: describeListProblem(recipe.ingredients, "ingredient", INGREDIENT_MAX_LENGTH),
        steps: describeListProblem(recipe.preparationSteps, "step", STEP_MAX_LENGTH),
    };
});

const focusFirstError = async () => {
    await nextTick();
    if (fieldErrors.value.title) titleInput.value?.focus();
    else if (fieldErrors.value.numServings) numServingsInput.value?.focus();
    else if (fieldErrors.value.ingredients) ingredientList.value?.focusLast();
    else if (fieldErrors.value.steps) stepList.value?.focusLast();
};

const submitForm = async () => {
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
        await router.replace(`/recipe/${savedRecipeId}`);
    } catch (err) {
        console.error("Failed to save recipe:", err);
        submitError.value = `Your recipe is not saved. ${describeError(err)}`;
    } finally {
        isSubmitting.value = false;
    }
};

const loadRecipe = async (id: number) => {
    try {
        const recipe = await getRecipeById(id);
        title.value = recipe.title;
        description.value = recipe.description ?? "";
        numServings.value = recipe.numServings;
        preparationTime.value = PreparationTime[recipe.preparationTime as unknown as keyof typeof PreparationTime];
        ingredients.value = createRows(recipe.ingredients.map((ingredient) => ingredient.description));
        steps.value = createRows(recipe.preparationSteps.map((step) => step.description));
        savedContent.value = JSON.stringify(recipeToSave.value);
    } catch (err) {
        console.error("Failed to load recipe:", err);
        loadError.value = "This recipe could not be loaded. Please try again later.";
    } finally {
        isLoading.value = false;
    }
};

const warnBeforeUnload = (event: BeforeUnloadEvent) => {
    if (hasUnsavedChanges()) event.preventDefault();
};

onBeforeRouteLeave(() => !hasUnsavedChanges() || window.confirm("Leave without saving your recipe?"));

onMounted(async () => {
    window.addEventListener("beforeunload", warnBeforeUnload);
    if (recipeId !== null) await loadRecipe(recipeId);
});
onUnmounted(() => window.removeEventListener("beforeunload", warnBeforeUnload));
</script>

<template>
    <div class="min-h-screen bg-gray-50 py-4 sm:py-8">
        <div class="mx-auto max-w-3xl px-2 sm:px-6 lg:px-8">
            <h1 class="mb-4 px-2 text-2xl font-bold text-gray-900 sm:text-3xl">
                {{ recipeId === null ? "New recipe" : "Edit recipe" }}
            </h1>

            <p v-if="isLoading" class="px-2 text-gray-600">Loading recipe...</p>
            <div v-else-if="loadError" class="px-2">
                <p role="alert" class="mb-4 text-red-700">{{ loadError }}</p>
                <router-link to="/" class="font-medium text-green-700">Back to recipes</router-link>
            </div>

            <form v-else novalidate class="rounded-lg bg-white shadow-lg" @submit.prevent="submitForm">
                <div class="space-y-6 p-4 sm:p-6">
                    <div>
                        <label for="title" class="mb-1 block font-medium text-gray-900">Title</label>
                        <input id="title" ref="titleInput" v-model="title" type="text" :maxlength="TITLE_MAX_LENGTH"
                               enterkeyhint="next" placeholder="e.g. Tomato soup" :class="fieldClass"
                               aria-describedby="title-error" @keydown.enter.prevent="descriptionInput?.focus()"/>
                        <p v-if="fieldErrors.title" id="title-error" role="alert" class="mt-1 text-sm text-red-700">{{ fieldErrors.title }}</p>
                    </div>

                    <div>
                        <label for="description" class="mb-1 block font-medium text-gray-900">
                            Description <span class="font-normal text-gray-500">(optional)</span>
                        </label>
                        <textarea id="description" ref="descriptionInput" v-model="description" rows="2"
                                  :maxlength="DESCRIPTION_MAX_LENGTH" :class="fieldClass"></textarea>
                    </div>

                    <div class="grid grid-cols-2 gap-4">
                        <div>
                            <label for="preparationTime" class="mb-1 block font-medium text-gray-900">Time</label>
                            <select id="preparationTime" v-model="preparationTime" :class="fieldClass">
                                <option v-for="label in PreparationTime" :key="label" :value="label">{{ label }}</option>
                            </select>
                        </div>
                        <div>
                            <label for="numServings" class="mb-1 block font-medium text-gray-900">Servings</label>
                            <input id="numServings" ref="numServingsInput" v-model.number="numServings" type="number"
                                   inputmode="numeric" enterkeyhint="next" min="1" max="100" :class="fieldClass"
                                   aria-describedby="servings-error" @keydown.enter.prevent="ingredientList?.focusFirst()"/>
                            <p v-if="fieldErrors.numServings" id="servings-error" role="alert" class="mt-1 text-sm text-red-700">{{ fieldErrors.numServings }}</p>
                        </div>
                    </div>

                    <section>
                        <h2 class="text-xl font-semibold text-gray-900">Ingredients</h2>
                        <p class="mb-3 text-sm text-gray-600">Press Enter for the next one, or paste a whole list.</p>
                        <p v-if="fieldErrors.ingredients" id="ingredients-error" role="alert" class="mb-2 text-sm text-red-700">{{ fieldErrors.ingredients }}</p>
                        <EditableList ref="ingredientList" v-model="ingredients" item-name="ingredient"
                                      first-placeholder="e.g. 3 tomatoes, diced" error-id="ingredients-error"
                                      @finished="stepList?.focusFirst()"/>
                    </section>

                    <section>
                        <h2 class="mb-3 text-xl font-semibold text-gray-900">Steps</h2>
                        <p v-if="fieldErrors.steps" id="steps-error" role="alert" class="mb-2 text-sm text-red-700">{{ fieldErrors.steps }}</p>
                        <EditableList ref="stepList" v-model="steps" item-name="step" numbered
                                      first-placeholder="e.g. Simmer the tomatoes" error-id="steps-error"/>
                    </section>
                </div>

                <div class="sticky bottom-0 z-10 rounded-b-lg border-t border-gray-200 bg-white p-3 sm:px-6">
                    <p v-if="submitError" role="alert" class="mb-2 text-sm text-red-700">{{ submitError }}</p>
                    <div class="flex justify-end gap-3">
                        <button type="button" class="h-11 cursor-pointer rounded-md px-4 font-medium text-gray-700 hover:bg-gray-100"
                                @click="router.push(recipeId === null ? '/' : `/recipe/${recipeId}`)">
                            Cancel
                        </button>
                        <button type="submit" :disabled="isSubmitting"
                                class="h-11 flex-1 cursor-pointer rounded-md bg-green-700 px-6 font-medium text-white hover:bg-green-800 disabled:opacity-60 sm:flex-none">
                            {{ isSubmitting ? "Saving..." : "Save recipe" }}
                        </button>
                    </div>
                </div>
            </form>
        </div>
    </div>
</template>

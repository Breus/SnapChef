<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {computed, onMounted, ref} from "vue";
import {useRoute, useRouter} from "vue-router";
import {describeError} from "../api/describeError.ts";
import {HttpError, isTemporary} from "../api/httpClient.ts";
import {deleteRecipeById} from "../api/recipeApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {downloadAsText} from "../recipes/exportRecipe.ts";
import {useRecipes} from "../recipes/useRecipes.ts";
import AddToShoppingList from "./AddToShoppingList.vue";
import AppIcon from "./AppIcon.vue";
import ConfirmDialog from "./ConfirmDialog.vue";
import CookingMode from "./CookingMode.vue";
import IngredientChecklist from "./IngredientChecklist.vue";
import MessagePage from "./MessagePage.vue";

const {messages} = useLanguage();
const route = useRoute();
const router = useRouter();
const {userId, isLoggedIn} = useAuth();
const {favoriteIds, toggleFavorite, loadRecipes, findRecipe, refreshRecipe} = useRecipes();

const recipeId = Number(route.params.id);
const recipePath = `/recipe/${recipeId}`;
const recipe = computed(() => findRecipe(recipeId));
const loadError = ref<"notFound" | "failed" | null>(null);
const checkedIngredients = ref<number[]>([]);
const favoriteError = ref<string | null>(null);
const isAddingToShoppingList = ref(false);
const isAskingToDelete = ref(false);
const isDeleting = ref(false);
const deleteError = ref<string | null>(null);

const isOwn = computed(() => isLoggedIn() && recipe.value?.author?.userId === String(userId.value));
const isFavorite = computed(() => favoriteIds.value.includes(recipeId));
const isCooking = computed(() => route.query.cook !== undefined);

const loadRecipe = async () => {
    loadError.value = null;
    try {
        await refreshRecipe(recipeId);
    } catch (error) {
        // The recipe that is kept on this device is still shown.
        if (recipe.value && isTemporary(error)) return;
        console.error("Failed to load recipe:", error);
        loadError.value = error instanceof HttpError && error.status === 404 ? "notFound" : "failed";
    }
};

const startCooking = () => router.push({path: recipePath, query: {cook: null}});
const stopCooking = () => {
    if (window.history.state?.back === recipePath) {
        router.back();
    } else {
        router.replace(recipePath);
    }
};

const addToShoppingList = () => {
    if (isLoggedIn()) {
        isAddingToShoppingList.value = true;
    } else {
        router.push({path: "/login", query: {next: recipePath}});
    }
};

const favorite = async () => {
    if (!isLoggedIn()) {
        await router.push({path: "/login", query: {next: recipePath}});
        return;
    }
    favoriteError.value = null;
    try {
        await toggleFavorite(recipeId);
    } catch (error) {
        favoriteError.value = describeError(error);
    }
};

const deleteRecipe = async () => {
    isDeleting.value = true;
    deleteError.value = null;
    try {
        await deleteRecipeById(recipeId);
        loadRecipes();
        await router.replace("/");
    } catch (error) {
        deleteError.value = describeError(error);
    } finally {
        isDeleting.value = false;
    }
};

onMounted(loadRecipe);
</script>

<template>
    <MessagePage v-if="loadError === 'notFound'" :title="messages.recipe.notFoundTitle"
                 :message="messages.recipe.notFoundMessage"/>
    <MessagePage v-else-if="loadError" :title="messages.recipe.failedTitle" :message="messages.recipe.failedMessage">
        <button type="button" class="button button-primary" @click="loadRecipe">{{ messages.tryAgain }}</button>
    </MessagePage>
    <p v-else-if="!recipe" role="status" class="shown-late px-4 py-16 text-center text-muted">{{ messages.loadingRecipe }}</p>
    <div v-else>
        <article class="@container mx-auto max-w-5xl px-3 pt-2 pb-8 wrap-anywhere sm:px-6 lg:pt-6">
            <router-link to="/" class="inline-flex min-h-11 items-center gap-0.5 pr-3 text-muted hover:text-ink">
                <AppIcon name="back" class="h-5! w-5!"/> {{ messages.back }}
            </router-link>
            <header class="panel p-5 sm:p-8">
                <h1 class="text-3xl leading-tight font-bold text-balance sm:text-4xl">{{ recipe.title }}</h1>
                <p v-if="recipe.description" class="mt-2 max-w-2xl text-lg text-muted">{{ recipe.description }}</p>
                <p class="mt-3 flex gap-5 text-muted">
                    <span>{{ messages.longestTimes[recipe.preparationTime] }}</span>
                    <span>{{ messages.recipe.servings(recipe.numServings) }}</span>
                </p>
                <div class="mt-5 flex flex-wrap gap-2">
                    <button type="button" class="button button-primary px-6 whitespace-nowrap" @click="startCooking">{{ messages.recipe.startCooking }}</button>
                    <button type="button" class="button button-quiet px-2.5 text-accent" :aria-pressed="isFavorite"
                            :aria-label="isFavorite ? messages.recipe.unsave : messages.recipe.save"
                            :title="isFavorite ? messages.recipe.unsave : messages.recipe.save" @click="favorite">
                        <AppIcon name="heart" :filled="isFavorite"/>
                    </button>
                </div>
                <p v-if="favoriteError" role="alert" class="alert-error mt-3">{{ favoriteError }}</p>
            </header>

            <div class="mt-3 grid items-start gap-3 sm:mt-4 sm:gap-4 @2xl:grid-cols-[2fr_3fr]">
                <section class="panel p-5 sm:p-6 @2xl:sticky @2xl:top-4">
                    <div class="mb-1 flex flex-wrap items-center justify-between gap-x-2">
                        <h2 class="text-xl font-bold">{{ messages.ingredients }}</h2>
                        <button type="button" class="button button-quiet -mr-3 px-3 whitespace-nowrap text-accent" @click="addToShoppingList">
                            <AppIcon name="cart" class="h-5! w-5!"/> {{ messages.shopping.addToListShort }}
                        </button>
                    </div>
                    <IngredientChecklist v-model="checkedIngredients" :ingredients="recipe.ingredients"/>
                </section>
                <section class="panel p-5 sm:p-6">
                    <h2 class="mb-4 text-xl font-bold">{{ messages.instructions }}</h2>
                    <ol class="space-y-5 leading-relaxed">
                        <li v-for="(step, index) in recipe.preparationSteps" :key="index" class="flex gap-3">
                            <span class="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-soft text-sm font-bold text-accent" aria-hidden="true">{{ index + 1 }}</span>
                            <span class="min-w-0">{{ step.description }}</span>
                        </li>
                    </ol>
                </section>
            </div>

            <footer class="mt-4 flex min-h-11 flex-wrap items-center gap-x-2 px-2 text-sm text-muted">
                <template v-if="isOwn">
                    <router-link :to="`${recipePath}/edit`" class="button button-quiet px-3">{{ messages.recipe.edit }}</router-link>
                    <button type="button" class="button button-quiet px-3" @click="isAskingToDelete = true">{{ messages.recipe.delete }}</button>
                </template>
                <span v-else-if="recipe.author">{{ messages.recipe.addedBy(recipe.author.username) }}</span>
                <button type="button" class="button button-quiet px-3" @click="downloadAsText(recipe, messages)">{{ messages.recipe.download }}</button>
            </footer>
        </article>
        <CookingMode v-if="isCooking" v-model:checked-ingredients="checkedIngredients" :recipe="recipe" @close="stopCooking"/>
        <AddToShoppingList v-if="isAddingToShoppingList" :ingredients="recipe.ingredients" :checked-ingredients="checkedIngredients"
                           @close="isAddingToShoppingList = false"/>
        <ConfirmDialog v-if="isAskingToDelete" :title="messages.recipe.deleteTitle" :message="messages.recipe.deleteMessage(recipe.title)"
                       :confirm-label="messages.recipe.delete" :error="deleteError" :busy="isDeleting"
                       @confirm="deleteRecipe" @cancel="isAskingToDelete = false; deleteError = null"/>
    </div>
</template>

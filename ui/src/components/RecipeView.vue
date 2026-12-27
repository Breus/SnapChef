<script setup lang="ts">
import {computed, onMounted, ref} from "vue";
import {useRoute, useRouter} from "vue-router";
import {deleteRecipeById, getRecipeById} from "../api/recipeApi.ts";
import {
    addRecipeToUserFavorites,
    getUserFavoriteRecipesIds,
    removeRecipeFromUserFavorites
} from "../api/userFavoriteRecipesApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {HttpError} from "../api/httpClient.ts";
import type Recipe from "../models/domain/Recipe.ts";
import {PreparationTime} from "../models/domain/PreparationTime.ts";
import MessagePage from "./MessagePage.vue";

const route = useRoute();
const router = useRouter();
const recipe = ref<Recipe | null>(null);
const showDeleteModal = ref(false);
const isLoading = ref<boolean>(true);
const showLoading = ref<boolean>(false);
let loadingTimer: number | null = null;

const error = ref<"notFound" | "failed" | null>(null);
const {accessToken, userId} = useAuth();
const userFavorites = ref<number[]>([]);
const isOwnRecipe = computed(() => userId.value !== null && recipe.value?.author?.userId === String(userId.value));

const fetchRecipe = async () => {
    try {
        isLoading.value = true;
        if (loadingTimer) {
            clearTimeout(loadingTimer);
        }
        loadingTimer = setTimeout(() => {
            if (isLoading.value) {
                showLoading.value = true;
            }
        }, 300);
        const recipeId = parseInt(route.params.id as string);
        recipe.value = await getRecipeById(recipeId);
        error.value = null;
    } catch (err) {
        console.error("Failed to load recipe:", err);
        error.value = err instanceof HttpError && err.status === 404 ? "notFound" : "failed";
        recipe.value = null;
    } finally {
        isLoading.value = false;
        showLoading.value = false;
        if (loadingTimer) {
            clearTimeout(loadingTimer);
        }
    }
};

const editRecipe = () => {
    router.push(`/recipe/${recipe.value?.id}/edit`);
};

const deleteRecipe = async () => {
    showDeleteModal.value = true;
};

const confirmDelete = async () => {
    if (!recipe.value) return;
    try {
        if (!accessToken || accessToken.value === null) {
            alert("You must be logged in to delete a recipe.");
            return;
        }
        await deleteRecipeById(recipe.value.id);
        router.push("/");
    } catch (err) {
        alert("Failed to delete recipe.");
        console.error(err);
    } finally {
        showDeleteModal.value = false;
    }
};

const cancelDelete = () => {
    showDeleteModal.value = false;
};


const clickFavoriteRecipe = async () => {
    if (userFavorites.value.includes(recipe.value?.id as number)) {
        await unfavoriteRecipe(recipe.value?.id as number);
    } else {
        await favoriteRecipe(recipe.value?.id as number);
    }
}

const favoriteRecipe = async (recipeId: number) => {
    try {
        if (!accessToken || accessToken.value === null || !userId || userId.value === null) {
            router.push({path: "/login", query: {next: route.fullPath}});
            return;
        }
        userFavorites.value = await addRecipeToUserFavorites(userId.value, recipeId);
    } catch (err) {
        console.error("Failed to favorite recipe:", err);
        throw err;
    }
};

const unfavoriteRecipe = async (recipeId: number) => {
    try {
        if (!accessToken || accessToken.value === null || !userId || userId.value === null) {
            router.push({path: "/login", query: {next: route.fullPath}});
            return;
        }
        userFavorites.value = await removeRecipeFromUserFavorites(userId.value, recipeId);
    } catch (err) {
        console.error("Failed to unfavorite recipe:", err);
        throw err;
    }
}

const fetchUserFavorites = async () => {
    if (!userId || userId.value === null) {
        return;
    }
    try {
        if (!accessToken || accessToken.value === null) {
            return; // do nothing if a user is not logged in
        }
        userFavorites.value = await getUserFavoriteRecipesIds(userId.value);
    } catch (err) {
        console.error("Failed to fetch favorites:", err);
    }
};

onMounted(async () => {
    await fetchUserFavorites();
    await fetchRecipe();
});
</script>

<template>
    <div class="min-h-screen bg-gray-50 py-8">
        <div class="mx-auto max-w-3xl px-2 sm:px-6 lg:px-8">
            <!-- Back Button -->
            <div v-if="!error" class="mb-6">
                <button type="button" @click="$router.push('/')"
                        class="inline-flex items-center rounded-md bg-white px-3 py-2 text-sm font-medium text-gray-700 shadow-sm ring-1 ring-gray-300 hover:bg-gray-50 cursor-pointer transition-colors duration-150">
                    <svg class="mr-2 h-4 w-4" stroke="currentColor" viewBox="0 0 24 24">
                        <path fill="none" stroke-linecap="round" stroke-linejoin="round" stroke-width="2"
                              d="M15 19l-7-7 7-7"/>
                    </svg>
                    Back to Recipes
                </button>
            </div>

            <!-- Loading State -->
            <div v-if="showLoading" class="py-12 text-center">
                <div class="mb-4 text-6xl">⏳</div>
                <h3 class="mb-2 text-xl font-medium text-gray-900">
                    Loading recipe...
                </h3>
                <p class="text-gray-600">
                    Please wait while we fetch the recipe details.
                </p>
            </div>

            <MessagePage v-else-if="error === 'notFound'" title="This recipe isn't on the menu"
                         message="It may have been deleted, or the link is incorrect."/>
            <MessagePage v-else-if="error" title="We couldn't load this recipe"
                         message="Check your internet connection and try again.">
                <button type="button" @click="fetchRecipe"
                        class="min-h-11 cursor-pointer rounded-md bg-green-700 px-6 font-medium text-white shadow-sm hover:bg-green-800">
                    Try again
                </button>
            </MessagePage>

            <!--- Delete Recipe Modal -->
            <div v-if="showDeleteModal" class="fixed inset-0 z-50 flex items-center justify-center">
                <div class="bg-white rounded-lg shadow-lg p-8 max-w-sm w-full">
                    <h2 class="text-xl font-bold text-red-700 mb-4">Delete Recipe</h2>
                    <p class="mb-6 text-gray-700">
                        Are you sure you want to delete this recipe? This action cannot be undone.
                    </p>
                    <div class="flex justify-end space-x-3">
                        <button type="button" @click="cancelDelete"
                                class="cursor-pointer rounded-md border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 shadow-sm hover:bg-gray-50">
                            Cancel
                        </button>
                        <button type="button" @click="confirmDelete"
                                class="cursor-pointer rounded-md bg-red-600 px-4 py-2 text-sm font-medium text-white shadow-sm hover:bg-red-700">
                            Delete
                        </button>
                    </div>
                </div>
            </div>

            <!-- Recipe Content -->
            <div v-else-if="!showLoading && recipe" class="overflow-hidden rounded-lg bg-white shadow-lg wrap-anywhere">
                <!-- Recipe Header -->
                <div class="border-b border-gray-300 px-4 sm:px-6 pt-6 sm:pt-8 pb-6">
                    <!-- Title and Actions Row for Desktop -->
                    <div class="hidden md:flex md:items-start md:justify-between md:mb-4">
                        <h1 class="text-3xl font-bold text-gray-900 flex-1 pr-4">
                            {{ recipe?.title }}
                        </h1>
                        <div class="flex items-center space-x-2 flex-shrink-0">
                            <button type="button" @click="clickFavoriteRecipe"
                                    class="p-2 rounded-full hover:bg-gray-100 transition-colors duration-150"
                                    title="Favorite Recipe">
                                <svg v-if="recipe && userFavorites.includes(recipe.id)" xmlns="http://www.w3.org/2000/svg"
                                     stroke="none" viewBox="0 0 24 24" stroke-width="1.5"
                                     class="w-5 h-5 transition-colors duration-150">
                                    <path :fill="'#16a34a'" stroke-linecap="round" stroke-linejoin="round"
                                          d="M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12Z"/>
                                </svg>
                                <svg v-else xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
                                     stroke-width="1.5" stroke="currentColor"
                                     class="w-5 h-5 text-gray-500 hover:text-green-600 transition-colors duration-150">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12Z"/>
                                </svg>
                            </button>
                            <button type="button" v-if="isOwnRecipe" @click="editRecipe"
                                    class="p-2 rounded-full hover:bg-gray-100 transition-colors duration-150"
                                    title="Edit Recipe">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" stroke-width="1.5"
                                     stroke="currentColor"
                                     class="w-5 h-5 text-gray-500 hover:text-blue-600 transition-colors duration-150">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="m16.862 4.487 1.687-1.688a1.875 1.875 0 1 1 2.652 2.652L10.582 16.07a4.5 4.5 0 0 1-1.897 1.13L6 18l.8-2.685a4.5 4.5 0 0 1 1.13-1.897l8.932-8.931Zm0 0L19.5 7.125M18 14v4.75A2.25 2.25 0 0 1 15.75 21H5.25A2.25 2.25 0 0 1 3 18.75V8.25A2.25 2.25 0 0 1 5.25 6H10"/>
                                </svg>
                            </button>
                            <button type="button" v-if="isOwnRecipe" @click="deleteRecipe"
                                    class="p-2 rounded-full hover:bg-gray-100 transition-colors duration-150"
                                    title="Delete Recipe">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" stroke-width="1.5"
                                     stroke="currentColor"
                                     class="w-5 h-5 text-gray-500 hover:text-red-600 transition-colors duration-150">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="m14.74 9-.346 9m-4.788 0L9.26 9m9.968-3.21c.342.052.682.107 1.022.166m-1.022-.165L18.16 19.673a2.25 2.25 0 0 1-2.244 2.077H8.084a2.25 2.25 0 0 1-2.244-2.077L4.772 5.79m14.456 0a48.108 48.108 0 0 0-3.478-.397m-12 .562c.34-.059.68-.114 1.022-.165m0 0a48.11 48.11 0 0 1 3.478-.397m7.5 0v-.916c0-1.18-.91-2.164-2.09-2.201a51.964 51.964 0 0 0-3.32 0c-1.18.037-2.09 1.022-2.09 2.201v.916m7.5 0a48.667 48.667 0 0 0-7.5 0"/>
                                </svg>
                            </button>
                        </div>
                    </div>

                    <!-- Title for Mobile -->
                    <h1 class="block md:hidden mb-3 text-2xl sm:text-3xl font-bold text-gray-900">
                        {{ recipe?.title }}
                    </h1>

                    <!-- Action Buttons for Mobile -->
                    <div class="block md:hidden mb-4">
                        <div class="flex items-center justify-start space-x-1">
                            <button type="button" @click="clickFavoriteRecipe"
                                    class="inline-flex items-center px-3 py-2 text-sm font-medium rounded-lg border border-gray-300 bg-white hover:bg-gray-50 transition-colors duration-150"
                                    :class="recipe && userFavorites.includes(recipe.id) ? 'text-green-700 border-green-300' : 'text-gray-700'">
                                <svg v-if="recipe && userFavorites.includes(recipe.id)" xmlns="http://www.w3.org/2000/svg"
                                     stroke="none" viewBox="0 0 24 24" stroke-width="1.5"
                                     class="w-4 h-4 mr-1.5">
                                    <path :fill="'#16a34a'" stroke-linecap="round" stroke-linejoin="round"
                                          d="M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12Z"/>
                                </svg>
                                <svg v-else xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24"
                                     stroke-width="1.5" stroke="currentColor"
                                     class="w-4 h-4 mr-1.5">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12Z"/>
                                </svg>
                                <span v-if="recipe && userFavorites.includes(recipe.id)">Favorited</span>
                                <span v-else>Favorite</span>
                            </button>
                            <button type="button" v-if="isOwnRecipe" @click="editRecipe"
                                    class="inline-flex items-center px-3 py-2 text-sm font-medium text-gray-700 rounded-lg border border-gray-300 bg-white hover:bg-gray-50 transition-colors duration-150">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" stroke-width="1.5"
                                     stroke="currentColor"
                                     class="w-4 h-4 mr-1.5">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="m16.862 4.487 1.687-1.688a1.875 1.875 0 1 1 2.652 2.652L10.582 16.07a4.5 4.5 0 0 1-1.897 1.13L6 18l.8-2.685a4.5 4.5 0 0 1 1.13-1.897l8.932-8.931Zm0 0L19.5 7.125M18 14v4.75A2.25 2.25 0 0 1 15.75 21H5.25A2.25 2.25 0 0 1 3 18.75V8.25A2.25 2.25 0 0 1 5.25 6H10"/>
                                </svg>
                                Edit
                            </button>
                            <button type="button" v-if="isOwnRecipe" @click="deleteRecipe"
                                    class="inline-flex items-center px-3 py-2 text-sm font-medium text-red-700 rounded-lg border border-red-300 bg-white hover:bg-red-50 transition-colors duration-150">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" stroke-width="1.5"
                                     stroke="currentColor"
                                     class="w-4 h-4 mr-1.5">
                                    <path fill="none" stroke-linecap="round" stroke-linejoin="round"
                                          d="m14.74 9-.346 9m-4.788 0L9.26 9m9.968-3.21c.342.052.682.107 1.022.166m-1.022-.165L18.16 19.673a2.25 2.25 0 0 1-2.244 2.077H8.084a2.25 2.25 0 0 1-2.244-2.077L4.772 5.79m14.456 0a48.108 48.108 0 0 0-3.478-.397m-12 .562c.34-.059.68-.114 1.022-.165m0 0a48.11 48.11 0 0 1 3.478-.397m7.5 0v-.916c0-1.18-.91-2.164-2.09-2.201a51.964 51.964 0 0 0-3.32 0c-1.18.037-2.09 1.022-2.09 2.201v.916m7.5 0a48.667 48.667 0 0 0-7.5 0"/>
                                </svg>
                                Delete
                            </button>
                        </div>
                    </div>
                    <p class="mb-4 text-lg text-gray-600">
                        {{ recipe?.description }}
                    </p>

                    <div class="mb-4 flex flex-wrap items-center gap-4 text-sm text-gray-500">
                        <div class="flex items-center">
                            <span class="mr-1">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" fill="currentColor"
                                     class="size-4">
                                    <path fill-rule="evenodd"
                                          d="M11.013 2.513a1.75 1.75 0 0 1 2.475 2.474L6.226 12.25a2.751 2.751 0 0 1-.892.596l-2.047.848a.75.75 0 0 1-.98-.98l.848-2.047a2.75 2.75 0 0 1 .596-.892l7.262-7.261Z"
                                          clip-rule="evenodd"/>
                                </svg>
                            </span>
                            <span v-if="!recipe.author">Anonymous</span>
                            <span v-else-if="isOwnRecipe">{{ recipe.author.username }} (Me)</span>
                            <span v-else>{{ recipe.author.username }}</span>
                        </div>
                        <div class="flex items-center">
                            <span class="mr-1">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" fill="currentColor"
                                     class="size-4">
                                    <path
                                        d="M8 8a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5ZM3.156 11.763c.16-.629.44-1.21.813-1.72a2.5 2.5 0 0 0-2.725 1.377c-.136.287.102.58.418.58h1.449c.01-.077.025-.156.045-.237ZM12.847 11.763c.02.08.036.16.046.237h1.446c.316 0 .554-.293.417-.579a2.5 2.5 0 0 0-2.722-1.378c.374.51.653 1.09.813 1.72ZM14 7.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0ZM3.5 9a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3ZM5 13c-.552 0-1.013-.455-.876-.99a4.002 4.002 0 0 1 7.753 0c.136.535-.324.99-.877.99H5Z"/>
                                </svg>
                            </span>
                            <span>{{ recipe.numServings }} servings</span>
                        </div>
                        <div v-if="recipe.preparationTime" class="flex items-center">
                            <span class="mr-1">
                                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" fill="currentColor"
                                     class="size-4">
                                    <path fill-rule="evenodd"
                                          d="M1 8a7 7 0 1 1 14 0A7 7 0 0 1 1 8Zm7.75-4.25a.75.75 0 0 0-1.5 0V8c0 .414.336.75.75.75h3.25a.75.75 0 0 0 0-1.5h-2.5v-3.5Z"
                                          clip-rule="evenodd"/>
                                </svg>
                            </span>
                            <span>{{
                                    PreparationTime[recipe.preparationTime as keyof typeof PreparationTime]
                                }}</span>
                        </div>
                    </div>
                </div>
                <!-- Recipe Body (Main section)-->
                <div class="space-y-8 p-4 sm:p-6">
                    <!-- Ingredients Section -->
                    <div>
                        <h2 class="mb-4 text-xl font-semibold text-gray-900">
                            Ingredients
                        </h2>
                        <ul class="space-y-2">
                            <li v-for="ingredient in recipe?.ingredients || []" :key="ingredient.description"
                                class="flex items-start">
                                <span class="mt-2 mr-3 h-2 w-2 flex-shrink-0 rounded-full bg-green-600"></span>
                                <div>
                                    <span class="font-medium text-gray-800">{{ ingredient.description }}</span>
                                </div>
                            </li>
                        </ul>
                    </div>

                    <!-- Instructions Section -->
                    <div>
                        <h2 class="mb-4 text-xl font-semibold text-gray-900">
                            Instructions
                        </h2>
                        <ol class="space-y-4">
                            <li v-for="(step, number) in recipe?.preparationSteps || []" :key="step.description"
                                class="flex items-start">
                                <span
                                    class="mr-3 mt-1 flex h-5 w-5 flex-shrink-0 items-center justify-center rounded-full bg-green-600 text-xs font-medium text-white">
                                    {{ number + 1 }}
                                </span>
                                <p class="leading-relaxed text-gray-700">
                                    {{ step.description }}
                                </p>
                            </li>
                        </ol>
                    </div>
                </div>
            </div>
        </div>
    </div>
</template>

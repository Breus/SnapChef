<script setup lang="ts">
import {onMounted, ref, watch} from "vue";
import {useRouter} from "vue-router";
import {getAllRecipeSummaries} from "../api/recipeSummaryApi.ts";
import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import RecipeSummaryComponent from "./RecipeSummary.vue";
import AddRecipeCard from "./AddRecipeCard.vue";
import {useAuth} from "../auth/useAuth.ts";
import {listIsLoading, listLoaded} from "../router/recipeListPosition.ts";

const router = useRouter();
const recipeSummaries = ref<RecipeSummary[]>([]);
const {username, isLoggedIn} = useAuth();
const isLoading = ref<boolean>(true);
const showLoading = ref<boolean>(false);
let loadingTimer: number | null = null;


// Recipe summaries overview filtering
type RecipeFilterType = "ALL" | "MY" | "FAVORITES";

const storedFilter = localStorage.getItem("filter") as RecipeFilterType;
const filterType = ref<RecipeFilterType>(storedFilter && isLoggedIn() ? storedFilter : "ALL");

const isMobile = ref(window.innerWidth < 640);
window.addEventListener("resize", () => {
    isMobile.value = window.innerWidth < 640;
});
const shortLabels: Record<RecipeFilterType, string> = {
    ALL: "All",
    MY: "My",
    FAVORITES: "Favorites"
};

const filterOptions = [
    {
        value: "ALL" as RecipeFilterType,
        label: "All Recipes",
        icon: `<svg class='w-5 h-5' stroke='currentColor' viewBox='0 0 24 24'><path fill="none" stroke-linecap='round' stroke-linejoin='round' stroke-width='2' d='M4 6h16M4 12h16M4 18h16'/></svg>`
    },
    {
        value: "MY" as RecipeFilterType,
        label: "My Recipes",
        icon: `<svg class='w-5 h-5' stroke='currentColor' viewBox='0 0 24 24'><path fill="none" stroke-linecap='round' stroke-linejoin='round' stroke-width='2' d='M5.121 17.804A13.937 13.937 0 0112 15c2.5 0 4.847.657 6.879 1.804M15 11a3 3 0 11-6 0 3 3 0 016 0z'/></svg>`
    },
    {
        value: "FAVORITES" as RecipeFilterType,
        label: "Favorite Recipes",
        icon: `<svg class='w-5 h-5' stroke='currentColor' viewBox='0 0 24 24'><path fill="none" stroke-linecap='round' stroke-linejoin='round' stroke-width='2' d='M21 8.25c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.1 3.75 3 5.765 3 8.25c0 7.22 9 12 9 12s9-4.78 9-12Z'/></svg>`
    }
];

const selectFilter = (filter: RecipeFilterType) => {
    if (filter !== "ALL" && !isLoggedIn()) {
        localStorage.setItem("filter", filter);
        router.push("/login");
        return;
    }
    filterType.value = filter;
};

watch(filterType, () => {
    fetchRecipeSummaries();
    localStorage.setItem("filter", filterType.value);
});

const error = ref<string | null>(null);

const fetchRecipeSummaries = async () => {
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
        recipeSummaries.value = await getAllRecipeSummaries(filterType.value);
        error.value = null;
    } catch (err) {
        console.error("Failed to load recipe summaries:", err);
        error.value = "Failed to load recipe summaries. Please try again later.";
        recipeSummaries.value = [];
    } finally {
        isLoading.value = false;
        showLoading.value = false;
        if (loadingTimer) {
            clearTimeout(loadingTimer);
        }
    }
};

listIsLoading();
onMounted(async () => {
    await fetchRecipeSummaries();
    await listLoaded();
});
</script>
<template>
    <div class="min-h-screen bg-gray-50">
        <div class="z-20 w-full bg-green-700 shadow-lg">
            <div class="mx-auto max-w-7xl px-4 lg:px-8 flex items-center justify-between py-4">
                <span class="text-2xl font-bold text-white tracking-tight">SnapChef</span>
                <div>
                    <template v-if="isLoggedIn()">
                        <button type="button" @click="$router.push('/profile')"
                                class="cursor-pointer rounded-md bg-white px-4 py-2 text-sm font-medium text-green-700 shadow hover:bg-green-50 flex items-center">
                            <span class="mr-2">{{ username }}</span>
                            <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" viewBox="0 0 24 24" fill="none"
                                 stroke="currentColor" stroke-width="2">
                                <path stroke-linecap="round" stroke-linejoin="round"
                                      d="M17.982 18.725A7.488 7.488 0 0 0 12 15.75a7.488 7.488 0 0 0-5.982 2.975m11.963 0a9 9 0 1 0-11.963 0m11.963 0A8.966 8.966 0 0 1 12 21a8.966 8.966 0 0 1-5.982-2.275M15 9.75a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z"/>
                            </svg>
                        </button>
                    </template>
                    <template v-else>
                        <button type="button" @click="$router.push('/login')"
                                class="cursor-pointer rounded-md bg-white px-4 py-2 text-sm font-medium text-green-700 shadow hover:bg-green-50">
                            Log In
                        </button>
                    </template>
                </div>
            </div>
        </div>
        <div class="mx-auto mt-3 md:mt-4 max-w-7xl px-2 sm:px-6 lg:px-8">
            <div class="mb-3 md:mb-5 flex flex-row items-center justify-center space-x-2">
                <button type="button"
                    v-for="option in filterOptions"
                    :key="option.value"
                    :class="[
      'flex items-center justify-center px-5 py-2 rounded-full font-medium transition-all duration-200 min-h-[35px] shadow-sm cursor-pointer text-base sm:mr-2',
      filterType === option.value
        ? 'bg-green-600 text-white shadow-lg'
        : 'bg-white text-green-700 border border-green-300 hover:bg-green-50',
    ]"
                    @click="selectFilter(option.value)"
                >
                    <span class="mr-2" v-html="option.icon"></span>
                    {{ isMobile ? shortLabels[option.value] : option.label }}
                </button>
            </div>
            <!-- Loading State -->
            <div v-if="showLoading" class="py-12 text-center">
                <div class="mb-4 text-6xl">⏳</div>
                <h3 class="mb-2 text-xl font-medium text-gray-900">
                    Loading recipes...
                </h3>
                <p class="text-gray-600">
                    Please wait while we fetch the recipes.
                </p>
            </div>

            <!-- Error State -->
            <div v-else-if="error" class="py-12 text-center">
                <div class="mb-4 text-6xl">❌</div>
                <h3 class="mb-2 text-xl font-medium text-gray-900">Error</h3>
                <p class="text-gray-600">{{ error }}</p>
            </div>

            <!-- Recipe Grid -->
            <div v-else-if="!showLoading && recipeSummaries.length > 0"
                 class="grid grid-cols-1 gap-2 md:grid-cols-2 md:gap-4 lg:grid-cols-3">
                <AddRecipeCard v-if="filterType !== 'FAVORITES'"/>
                <div v-for="recipeSummary in recipeSummaries" :key="recipeSummary.id"
                     class="flex h-full flex-col overflow-hidden rounded-lg bg-white shadow-md transition-shadow duration-300 hover:shadow-lg">
                    <RecipeSummaryComponent :recipeSummary="recipeSummary"/>
                </div>
            </div>

            <!-- Empty State -->
            <div v-else-if="!isLoading" class="py-12 text-center">
                <div class="mb-4 text-6xl">🍳</div>
                <template v-if="filterType === 'FAVORITES'">
                    <h3 class="mb-2 text-xl font-medium text-gray-900">
                        You have no favorite recipes yet.
                    </h3>
                    <p class="text-gray-600">
                        <button type="button"
                            @click="filterType = 'ALL'"
                            class="text-green-600 hover:text-green-700 underline cursor-pointer"
                        >
                            Find your new favorite recipes!
                        </button>
                    </p>
                </template>
                <template v-else>
                    <h3 class="mb-2 text-xl font-medium text-gray-900">
                        No recipes found
                    </h3>
                    <p class="text-gray-600">
                        <router-link
                            to="/recipe/create"
                            class="text-green-600 hover:text-green-700 underline"
                        >
                            Add your first recipe!
                        </router-link>
                    </p>
                </template>
            </div>
        </div>
    </div>
</template>

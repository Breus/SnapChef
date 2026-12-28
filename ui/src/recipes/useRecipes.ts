import { computed, nextTick, ref, watch } from "vue";
import { getAllRecipeSummaries } from "../api/recipeSummaryApi.ts";
import {
    addRecipeToUserFavorites,
    getUserFavoriteRecipesIds,
    removeRecipeFromUserFavorites,
} from "../api/userFavoriteRecipesApi.ts";
import { useAuth } from "../auth/useAuth.ts";
import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import { findCraving, satisfies } from "./cravings.ts";
import { matchesSearch } from "./matchesSearch.ts";

export type RecipeFilter = "ALL" | "MY" | "FAVORITES";
export type Sorting = "ingredient" | "time" | "title";

const { userId, isLoggedIn } = useAuth();

const recipes = ref<RecipeSummary[]>([]);
const favoriteIds = ref<number[]>([]);
const status = ref<"loading" | "ready" | "failed">("loading");
const search = ref("");
/** The id of the craving that recipes must satisfy, or empty for all recipes. */
const cravingId = ref("");
const sorting = ref<Sorting>((localStorage.getItem("sorting") as Sorting | null) ?? "ingredient");
const chosenFilter = ref<RecipeFilter>((localStorage.getItem("filter") as RecipeFilter | null) ?? "ALL");
const filter = computed<RecipeFilter>(() => (isLoggedIn() ? chosenFilter.value : "ALL"));

let resolveFirstLoad = () => {};
const firstLoad = new Promise<void>((resolve) => {
    resolveFirstLoad = resolve;
});

const visibleRecipes = computed(() => {
    const craving = findCraving(cravingId.value);
    return recipes.value.filter((recipe) => {
        if (filter.value === "MY" && recipe.author?.userId !== String(userId.value)) return false;
        if (filter.value === "FAVORITES" && !favoriteIds.value.includes(recipe.id)) return false;
        if (craving && !satisfies(recipe, craving)) return false;
        return matchesSearch(recipe, search.value);
    });
});

async function loadFavorites() {
    favoriteIds.value = isLoggedIn() && userId.value !== null ? await getUserFavoriteRecipesIds(userId.value) : [];
}

async function loadRecipes() {
    if (status.value === "failed") status.value = "loading";
    try {
        const [summaries] = await Promise.all([
            getAllRecipeSummaries("ALL"),
            loadFavorites().catch((error) => console.error("Failed to load favorites:", error)),
        ]);
        recipes.value = summaries;
        status.value = "ready";
    } catch (error) {
        console.error("Failed to load recipes:", error);
        if (recipes.value.length === 0) status.value = "failed";
    } finally {
        resolveFirstLoad();
    }
}

async function toggleFavorite(recipeId: number) {
    if (userId.value === null) return;
    const change = favoriteIds.value.includes(recipeId) ? removeRecipeFromUserFavorites : addRecipeToUserFavorites;
    favoriteIds.value = await change(userId.value, recipeId);
}

function clearFilters() {
    search.value = "";
    cravingId.value = "";
}

/** Resolves once the first list of recipes, or the message that it could not be loaded, is on the page. */
export async function recipesShown() {
    await firstLoad;
    await nextTick();
}

watch(chosenFilter, (value) => localStorage.setItem("filter", value));
watch(sorting, (value) => localStorage.setItem("sorting", value));
watch(userId, () => loadFavorites().catch((error) => console.error("Failed to load favorites:", error)));

/** The recipe list and its filters, shared by the whole app. */
export function useRecipes() {
    return {
        recipes,
        visibleRecipes,
        favoriteIds,
        status,
        search,
        cravingId,
        sorting,
        filter,
        chosenFilter,
        loadRecipes,
        toggleFavorite,
        clearFilters,
    };
}

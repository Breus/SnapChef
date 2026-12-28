import { computed, nextTick, ref, watch } from "vue";
import { HttpError } from "../api/httpClient.ts";
import { getAllRecipes, getRecipeById } from "../api/recipeApi.ts";
import {
    addRecipeToUserFavorites,
    getUserFavoriteRecipesIds,
    removeRecipeFromUserFavorites,
} from "../api/userFavoriteRecipesApi.ts";
import { useAuth } from "../auth/useAuth.ts";
import type Recipe from "../models/domain/Recipe.ts";
import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import { readStored, store } from "../offline/storage.ts";
import { findCraving, satisfies } from "./cravings.ts";
import { matchesSearch } from "./matchesSearch.ts";

export type RecipeFilter = "ALL" | "MY" | "FAVORITES";
export type Sorting = "ingredient" | "time" | "title";

const { userId, isLoggedIn } = useAuth();

interface StoredFavorites {
    userId: number | null;
    recipeIds: number[];
}

const storedRecipes = readStored<Recipe[]>("recipes");
const storedFavorites = readStored<StoredFavorites>("favorites");

/** All recipes, which are also kept on this device to show them right away and without internet. */
const fullRecipes = ref<Recipe[]>(storedRecipes ?? []);
const recipes = computed<RecipeSummary[]>(() =>
    fullRecipes.value.map((recipe) => ({
        ...recipe,
        ingredients: recipe.ingredients.map((ingredient) => ingredient.description),
    })),
);
const favoriteIds = ref<number[]>(
    storedFavorites && storedFavorites.userId === userId.value ? storedFavorites.recipeIds : [],
);
const status = ref<"loading" | "ready" | "failed">(storedRecipes ? "ready" : "loading");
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

if (storedRecipes) resolveFirstLoad();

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

let lastLoad = 0;

async function loadRecipes() {
    const load = ++lastLoad;
    if (status.value === "failed") status.value = "loading";
    try {
        const [loadedRecipes] = await Promise.all([
            getAllRecipes(),
            loadFavorites().catch((error) => console.error("Failed to load favorites:", error)),
        ]);
        // A later load has newer recipes.
        if (load === lastLoad) fullRecipes.value = loadedRecipes;
        status.value = "ready";
    } catch (error) {
        console.error("Failed to load recipes:", error);
        if (recipes.value.length === 0) status.value = "failed";
    } finally {
        resolveFirstLoad();
    }
}

const findRecipe = (recipeId: number) => fullRecipes.value.find((recipe) => recipe.id === recipeId);

/** Loads the current version of one recipe, and forgets the recipe if it no longer exists. */
async function refreshRecipe(recipeId: number) {
    try {
        const loadedRecipe = await getRecipeById(recipeId);
        fullRecipes.value = findRecipe(recipeId)
            ? fullRecipes.value.map((recipe) => (recipe.id === recipeId ? loadedRecipe : recipe))
            : [...fullRecipes.value, loadedRecipe];
    } catch (error) {
        if (error instanceof HttpError && error.status === 404) {
            fullRecipes.value = fullRecipes.value.filter((recipe) => recipe.id !== recipeId);
        }
        throw error;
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
watch(fullRecipes, (value) => store("recipes", value));
watch(favoriteIds, (value) => store("favorites", { userId: userId.value, recipeIds: value } satisfies StoredFavorites));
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
        findRecipe,
        refreshRecipe,
        toggleFavorite,
        clearFilters,
    };
}

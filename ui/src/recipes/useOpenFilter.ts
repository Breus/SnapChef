import { useRoute, useRouter } from "vue-router";
import { useAuth } from "../auth/useAuth.ts";
import { forgetListPosition } from "../router/recipeListPosition.ts";
import { type RecipeFilter, useRecipes } from "./useRecipes.ts";

/**
 * Returns a function that opens the top of the recipe list with a filter and without a search, after logging in when
 * that is needed.
 */
export function useOpenFilter() {
    const router = useRouter();
    const route = useRoute();
    const { chosenFilter, clearFilters } = useRecipes();
    const { isLoggedIn } = useAuth();
    return (filter: RecipeFilter) => {
        chosenFilter.value = filter;
        clearFilters();
        forgetListPosition();
        if (filter !== "ALL" && !isLoggedIn()) {
            router.push("/login");
        } else if (route.name !== "RecipeList") {
            router.push("/");
        } else {
            window.scrollTo(0, 0);
        }
    };
}

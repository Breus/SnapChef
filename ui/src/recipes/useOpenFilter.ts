import { useRoute, useRouter } from "vue-router";
import { useAuth } from "../auth/useAuth.ts";
import { type RecipeFilter, useRecipes } from "./useRecipes.ts";

/** Returns a function that opens the recipe list with a filter, after logging in when that is needed. */
export function useOpenFilter() {
    const router = useRouter();
    const route = useRoute();
    const { chosenFilter } = useRecipes();
    const { isLoggedIn } = useAuth();
    return (filter: RecipeFilter) => {
        chosenFilter.value = filter;
        if (filter !== "ALL" && !isLoggedIn()) {
            router.push("/login");
        } else if (route.name !== "RecipeList") {
            router.push("/");
        }
    };
}

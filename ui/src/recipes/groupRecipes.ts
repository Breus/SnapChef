import type { Messages } from "../i18n/en.ts";
import { type PreparationTime, preparationTimes } from "../models/domain/PreparationTime.ts";
import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import { type HeadingId, headingIds, mainIngredientOf } from "./cravings.ts";
import type { Sorting } from "./useRecipes.ts";

function groupBy<Key extends string>(recipes: RecipeSummary[], keyOf: (recipe: RecipeSummary) => Key): Map<Key, RecipeSummary[]> {
    const groups = new Map<Key, RecipeSummary[]>();
    for (const recipe of recipes) {
        const key = keyOf(recipe);
        groups.set(key, [...(groups.get(key) ?? []), recipe]);
    }
    return groups;
}

function withHeadings<Key extends string>(
    groups: Map<Key, RecipeSummary[]>,
    order: readonly Key[],
    headings: Record<Key, string>,
): [heading: string, recipes: RecipeSummary[]][] {
    return order.flatMap((key) => {
        const recipes = groups.get(key);
        return recipes ? [[headings[key], recipes]] : [];
    });
}

/** Returns the recipes per heading, or below one empty heading when sorted by title, with the headings and the recipes below them in reading order. */
export function groupRecipes(recipes: RecipeSummary[], sorting: Sorting, messages: Messages): [heading: string, recipes: RecipeSummary[]][] {
    const sortedRecipes = [...recipes].sort((a, b) => a.title.localeCompare(b.title));
    if (sorting === "ingredient") {
        return withHeadings<HeadingId>(groupBy(sortedRecipes, mainIngredientOf), headingIds, messages.headings);
    }
    if (sorting === "time") {
        const recipesPerTime = groupBy(sortedRecipes, (recipe) => recipe.preparationTime);
        return withHeadings<PreparationTime>(recipesPerTime, preparationTimes, messages.longestTimes);
    }
    return sortedRecipes.length > 0 ? [["", sortedRecipes]] : [];
}

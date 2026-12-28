import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import { allCravings, satisfies } from "./cravings.ts";
import { normalize } from "./normalize.ts";

const searchedTexts = new WeakMap<RecipeSummary, string>();

function searchedTextOf(recipe: RecipeSummary): string {
    let text = searchedTexts.get(recipe);
    if (text === undefined) {
        const ingredientNames = allCravings
            .filter((craving) => satisfies(recipe, craving))
            .flatMap((craving) => Object.values(craving.labels));
        text = normalize([recipe.title, recipe.description ?? "", ...recipe.ingredients, ...ingredientNames].join("\n"));
        searchedTexts.set(recipe, text);
    }
    return text;
}

const withoutSeparators = (text: string) => text.replace(/[ \-'’]/g, "");

/**
 * Whether the recipe contains every word of the search, or the search as a whole when spaces are ignored. Parts of
 * words count, and so do the English and Dutch names of its ingredients: "kip" finds a recipe with "chicken breast".
 */
export function matchesSearch(recipe: RecipeSummary, search: string): boolean {
    const text = searchedTextOf(recipe);
    const words = normalize(search).split(/\s+/).filter(Boolean);
    return words.every((word) => text.includes(word)) || withoutSeparators(text).includes(withoutSeparators(words.join("")));
}

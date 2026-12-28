import type { Messages } from "../i18n/en.ts";
import type Recipe from "../models/domain/Recipe.ts";

export function describeAsText(recipe: Recipe, messages: Messages): string {
    const sections = [
        recipe.title,
        recipe.description,
        `${messages.timeRanges[recipe.preparationTime]}, ${messages.recipe.servings(recipe.numServings)}`,
        [`${messages.ingredients}:`, ...recipe.ingredients.map(({ description }) => `- ${description}`)].join("\n"),
        [`${messages.instructions}:`, ...recipe.preparationSteps.map(({ description }, index) => `${index + 1}. ${description}`)].join("\n"),
    ];
    return `${sections.filter(Boolean).join("\n\n")}\n`;
}

/** Returns the title without the characters that file names can't contain. */
function fileNameOf(recipe: Recipe): string {
    const name = recipe.title
        .replace(/[\\/:*?"<>|\p{Control}]+/gu, " ")
        .replace(/\s+/g, " ")
        .replace(/^[. ]+|[. ]+$/g, "");
    return `${name || "recipe"}.txt`;
}

/** Downloads the recipe as a text file in the language of the app. */
export function downloadAsText(recipe: Recipe, messages: Messages) {
    const url = URL.createObjectURL(new Blob([describeAsText(recipe, messages)], { type: "text/plain;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = fileNameOf(recipe);
    link.click();
    // Some browsers only start reading the file after the click has been handled.
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
}

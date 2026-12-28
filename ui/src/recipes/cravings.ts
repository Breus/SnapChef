import type { Messages } from "../i18n/en.ts";
import type { Language } from "../i18n/useLanguage.ts";
import type RecipeSummary from "../models/domain/RecipeSummary.ts";
import { normalize } from "./normalize.ts";

export interface Craving {
    id: string;
    labels: Record<Language, string>;
    /** Matches the English and Dutch names, in lower case and without accents. */
    pattern: RegExp;
}

export const cravingGroups: { id: keyof Messages["cravingGroups"]; cravings: Craving[] }[] = [
    {
        id: "base",
        cravings: [
            { id: "pasta", labels: { NL: "Pasta", EN: "Pasta" }, pattern: /\b(pasta|spaghett|penne|macaroni|lasagn|tagliatelle|fusilli|linguine|rigatoni|farfalle|orzo|ravioli|tortellini|gnocchi)/ },
            { id: "rice", labels: { NL: "Rijst", EN: "Rice" }, pattern: /\b(rice\b(?! noodle| paper| flour)|risotto|arborio|basmati)|rijst(?!noedel|papier|e?vel|meel)/ },
            { id: "noodles", labels: { NL: "Noedels", EN: "Noodles" }, pattern: /noodle|noedel|\b(mie|mihoen|udon|ramen|soba|bami)\b/ },
            { id: "potatoes", labels: { NL: "Aardappelen", EN: "Potatoes" }, pattern: /potato|aardappel|\b(krieltjes|friet)/ },
            { id: "bread", labels: { NL: "Brood", EN: "Bread" }, pattern: /\b(bread|toast|baguette|ciabatta|tortillas?|wraps?)\b|(?<!banaan|bananen)brood(?!kruim)/ },
        ],
    },
    {
        id: "protein",
        cravings: [
            { id: "chicken", labels: { NL: "Kip", EN: "Chicken" }, pattern: /\bchicken|\bkip(?!per)|\bdrumstick/ },
            { id: "beef", labels: { NL: "Rundvlees", EN: "Beef" }, pattern: /\b(beef|steak|biefstuk|entrecote)|\brund/ },
            { id: "pork", labels: { NL: "Varkensvlees", EN: "Pork" }, pattern: /\b(pork|bacon|pancetta|chorizo|ham|hamblokjes|spek|spekjes)\b|\bvarken/ },
            { id: "salmon", labels: { NL: "Zalm", EN: "Salmon" }, pattern: /salmon|zalm/ },
            { id: "fish", labels: { NL: "Vis", EN: "Fish" }, pattern: /salmon|zalm|tuna\b|tonijn|\bcod\b|kabeljauw|tilapia|\b(haddock|schelvis|mackerel|makreel|sea bass|zeebaars|trout|forel)|\bfish|\b(wit)?vis(?!ite)/ },
            { id: "shrimp", labels: { NL: "Garnalen", EN: "Shrimp" }, pattern: /\b(shrimp|prawn|scampi)|garna(al|len)/ },
            { id: "eggs", labels: { NL: "Eieren", EN: "Eggs" }, pattern: /\b(eggs?|ei|eieren|eitjes|eidooiers?|omelette?)\b/ },
            { id: "beans", labels: { NL: "Bonen en linzen", EN: "Beans and lentils" }, pattern: /\b(beans?|lentils?|chickpeas?)\b|\b\w*(bonen|linzen|kikkererwten)\b/ },
            { id: "tofu", labels: { NL: "Tofu", EN: "Tofu" }, pattern: /\b(tofu|tahoe|tempeh?)\b/ },
            { id: "cheese", labels: { NL: "Kaas", EN: "Cheese" }, pattern: /\b(cheese|feta|parmesan|mozzarella|ricotta|halloumi|gorgonzola|cheddar)|\bparmezaan|kaas/ },
        ],
    },
    {
        id: "vegetables",
        cravings: [
            { id: "mushrooms", labels: { NL: "Champignons", EN: "Mushrooms" }, pattern: /mushroom|champignon|paddenstoel|shiitake/ },
            { id: "tomatoes", labels: { NL: "Tomaten", EN: "Tomatoes" }, pattern: /tomat|tomaat/ },
            { id: "peppers", labels: { NL: "Paprika", EN: "Bell peppers" }, pattern: /bell pepper|puntpaprika|\b(?<!smoked |gerookte )paprika('?s)?\b(?! ?(powder|poeder))/ },
            { id: "spinach", labels: { NL: "Spinazie", EN: "Spinach" }, pattern: /spina(ch|zie)/ },
            { id: "broccoli", labels: { NL: "Broccoli", EN: "Broccoli" }, pattern: /broccoli/ },
            { id: "courgette", labels: { NL: "Courgette", EN: "Courgette" }, pattern: /courgette|zucchini/ },
            { id: "aubergine", labels: { NL: "Aubergine", EN: "Aubergine" }, pattern: /aubergine|eggplant/ },
            { id: "carrots", labels: { NL: "Wortels", EN: "Carrots" }, pattern: /carrot|\b(winter)?wortel/ },
        ],
    },
    {
        id: "sweet",
        cravings: [
            { id: "chocolate", labels: { NL: "Chocolade", EN: "Chocolate" }, pattern: /chocola/ },
            { id: "apple", labels: { NL: "Appel", EN: "Apple" }, pattern: /\b(apples?|appels?|appeltaart)\b/ },
            { id: "banana", labels: { NL: "Banaan", EN: "Banana" }, pattern: /banana|banaan|bananen/ },
        ],
    },
];

export const allCravings = cravingGroups.flatMap((group) => group.cravings);

export function findCraving(id: string): Craving | undefined {
    return allCravings.find((craving) => craving.id === id);
}

/** Products that are named after an ingredient but don't taste like a dish with it, such as chicken stock and rice vinegar. */
const seasonings =
    /\w*[ -]?\w*(stock|broth|bouillon|vinegar|azijn|starch|zetmeel)\w*|(fish|oyster) sauce|vissaus|oestersaus|\w+ ?curry ?pasta|curry ?pasta/g;

function mentions(text: string, pattern: RegExp): boolean {
    return pattern.test(normalize(text).replace(seasonings, ""));
}

export function satisfies(recipe: RecipeSummary, craving: Craving): boolean {
    return [recipe.title, ...recipe.ingredients].some((text) => mentions(text, craving.pattern));
}

export type HeadingId = keyof Messages["headings"];

/** Kinds of dishes that are recognised by their title only. */
const dishes: [heading: HeadingId, pattern: RegExp][] = [
    ["soups", /soup|soep|\bramen\b/],
    ["salads", /salad|\bsla\b/],
    ["baking", /cookie|cake|muffin|brownie|pancake|pizza|\b(bread|pie|tart)\b|brood|taart|koek/],
];

/** The headings for the main ingredient. A recipe belongs to the first one that applies. */
const mainIngredients: [heading: HeadingId, cravingIds: string[]][] = [
    ["pasta", ["pasta"]],
    ["rice", ["rice"]],
    ["noodles", ["noodles"]],
    ["chicken", ["chicken"]],
    ["beef", ["beef"]],
    ["pork", ["pork"]],
    ["fish", ["salmon", "fish", "shrimp"]],
    ["potatoes", ["potatoes"]],
    ["beans", ["beans", "tofu"]],
    ["eggs", ["eggs"]],
    ["vegetables", ["mushrooms", "tomatoes", "peppers", "spinach", "broccoli", "courgette", "aubergine", "carrots"]],
    ["cheese", ["cheese"]],
];

/** In reading order. */
export const headingIds: HeadingId[] = [...mainIngredients.map(([heading]) => heading), ...dishes.map(([heading]) => heading), "other"];

/** Returns the heading for a recipe. What the title mentions counts before what the ingredients mention. */
export function mainIngredientOf(recipe: RecipeSummary): HeadingId {
    const findIn = (texts: string[]) =>
        mainIngredients.find(([, cravingIds]) =>
            cravingIds.some((id) => texts.some((text) => mentions(text, findCraving(id)?.pattern ?? /$^/))),
        )?.[0];
    const dish = dishes.find(([, pattern]) => pattern.test(normalize(recipe.title)))?.[0];
    return dish ?? findIn([recipe.title]) ?? findIn(recipe.ingredients) ?? "other";
}

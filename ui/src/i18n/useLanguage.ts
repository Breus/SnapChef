import { computed, ref, watchEffect } from "vue";
import { en, type Messages } from "./en.ts";
import { nl } from "./nl.ts";

export type Language = "NL" | "EN";

export const languageNames: Record<Language, string> = { NL: "Nederlands", EN: "English" };

const translations: Record<Language, Messages> = { NL: nl, EN: en };

const language = ref<Language>(localStorage.getItem("language") === "EN" ? "EN" : "NL");
const messages = computed(() => translations[language.value]);

watchEffect(() => {
    localStorage.setItem("language", language.value);
    document.documentElement.lang = language.value.toLowerCase();
    document.title = messages.value.pageTitle;
});

/** The language of the app on this device. It follows the account of the user when they log in. */
export function useLanguage() {
    return { language, messages };
}

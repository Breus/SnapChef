import { computed, ref } from "vue";

/** The event with which a browser offers to install the app. Not every browser has it, so it is not in the DOM types. */
interface BeforeInstallPromptEvent extends Event {
    prompt(): Promise<void>;
}

const installPrompt = ref<BeforeInstallPromptEvent | null>(null);
const standalone = window.matchMedia("(display-mode: standalone)");
const isInstalled = ref(standalone.matches || ("standalone" in navigator && navigator.standalone === true));

window.addEventListener("beforeinstallprompt", (event) => {
    event.preventDefault();
    installPrompt.value = event as BeforeInstallPromptEvent;
});
window.addEventListener("appinstalled", () => {
    isInstalled.value = true;
});
standalone.addEventListener("change", () => {
    isInstalled.value = standalone.matches;
});

// An iPad presents itself as a Mac.
const isApple =
    /iPhone|iPad|iPod/.test(navigator.userAgent) ||
    (navigator.userAgent.includes("Macintosh") && navigator.maxTouchPoints > 1);
const isAndroid = navigator.userAgent.includes("Android");

/** How the user can install the app: with a button, by hand in the browser of a device, or not at all (null). */
const installMethod = computed<"prompt" | "apple" | "android" | null>(() => {
    if (isInstalled.value) return null;
    if (installPrompt.value) return "prompt";
    if (isApple) return "apple";
    return isAndroid ? "android" : null;
});

/** Lets the browser ask the user whether to install the app. */
async function install() {
    // The browser accepts one use of each event, and sends a new one when the user declines.
    const event = installPrompt.value;
    installPrompt.value = null;
    await event?.prompt();
}

export function useInstall() {
    return { installMethod, install };
}

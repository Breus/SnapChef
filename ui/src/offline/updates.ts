import type { Router } from "vue-router";

const getScriptName = () => document.querySelector<HTMLScriptElement>("script[type=module][src]")?.src.split("/").pop();

/**
 * Makes the app open without internet, and moves an app that stays open to a new version. That happens when the user
 * goes to another page, so that they lose nothing they were doing.
 */
export function keepUpToDate(router: Router) {
    navigator.serviceWorker?.register("/sw.js").catch((error) => console.error("The app needs internet to open:", error));

    const currentScriptName = getScriptName();
    let hasNewVersion = false;

    document.addEventListener("visibilitychange", async () => {
        if (document.visibilityState !== "visible" || !currentScriptName) return;
        try {
            const response = await fetch("/", { cache: "no-cache" });
            if (response.ok) hasNewVersion = !(await response.text()).includes(currentScriptName);
        } catch {
            // Without internet there is no new version either.
        }
    });

    router.beforeResolve((to, from) => {
        if (!hasNewVersion || to.path === from.path) return;
        window.location.assign(to.fullPath);
        return false;
    });
}

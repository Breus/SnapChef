import { nextTick } from "vue";

let lastPosition = { left: 0, top: 0 };
let listIsShown = Promise.resolve();
let resolveListIsShown = () => {};

export function rememberListPosition() {
    lastPosition = { left: window.scrollX, top: window.scrollY };
}

export function getLastListPosition() {
    return lastPosition;
}

/** Call when the recipe list starts loading; scrolling to a position in it waits for `listLoaded`. */
export function listIsLoading() {
    listIsShown = new Promise((resolve) => {
        resolveListIsShown = resolve;
    });
}

export async function listLoaded() {
    await nextTick();
    resolveListIsShown();
}

export function waitUntilListIsShown() {
    return listIsShown;
}

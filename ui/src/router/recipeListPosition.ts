let lastPosition = { left: 0, top: 0 };

export function rememberListPosition() {
    lastPosition = { left: window.scrollX, top: window.scrollY };
}

/** Lets the recipe list open at the top the next time. */
export function forgetListPosition() {
    lastPosition = { left: 0, top: 0 };
}

export function getLastListPosition() {
    return lastPosition;
}

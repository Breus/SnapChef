let lastPosition = { left: 0, top: 0 };

export function rememberListPosition() {
    lastPosition = { left: window.scrollX, top: window.scrollY };
}

export function getLastListPosition() {
    return lastPosition;
}

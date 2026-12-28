/** Scrolls a `<details>` element into view when it opens, for its `toggle` event. */
export function showWhenOpened(event: Event) {
    const details = event.target as HTMLDetailsElement;
    if (details.open) details.scrollIntoView({block: "nearest", behavior: "smooth"});
}

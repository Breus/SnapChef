import { onMounted, onUnmounted, ref, watch } from "vue";
import { addShoppingListItems, getShoppingList, updateShoppingListItem } from "../api/shoppingListApi.ts";
import { useAuth } from "../auth/useAuth.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";

export const ITEM_MAX_LENGTH = 200;
const REFRESH_INTERVAL_MS = 20_000;

const { userId, isLoggedIn } = useAuth();

const list = ref<ShoppingList | null>(null);
const loadFailed = ref(false);

let changeCount = 0;
let changesInProgress = 0;
/** Changes are sent one by one, so that the answer to the last one is the current state. */
let previousChange: Promise<unknown> = Promise.resolve();

async function loadList() {
    if (!isLoggedIn()) return;
    const requestedFor = userId.value;
    const changeCountBefore = changeCount;
    loadFailed.value = false;
    try {
        const loadedList = await getShoppingList();
        // While the user changes the list, what was loaded may be older than what they see.
        const isOutdated = changesInProgress > 0 || changeCount !== changeCountBefore;
        if (requestedFor === userId.value && !(list.value && isOutdated)) list.value = loadedList;
    } catch (error) {
        console.error("Failed to load the shopping list:", error);
        loadFailed.value = true;
    }
}

/** Sends a change and shows the list that it results in. */
async function change(request: () => Promise<ShoppingList>) {
    changeCount++;
    changesInProgress++;
    const requestedFor = userId.value;
    const currentChange = previousChange.then(request);
    previousChange = currentChange.catch(() => {});
    try {
        const changedList = await currentChange;
        // The answers to the changes that are still on their way are newer.
        if (changesInProgress === 1 && requestedFor === userId.value) list.value = changedList;
    } catch (error) {
        // Shows the actual state again, once this change no longer counts as being in progress.
        setTimeout(loadList);
        throw error;
    } finally {
        changesInProgress--;
    }
}

const addItems = (descriptions: string[], checked = false) =>
    change(() => addShoppingListItems(descriptions, checked));

/** Shows the item as checked or unchecked right away, before it is saved. */
function setItemChecked(itemId: number, checked: boolean) {
    const item = list.value?.items.find((candidate) => candidate.id === itemId);
    if (item) item.checked = checked;
    return change(() => updateShoppingListItem(itemId, { checked }));
}

watch(
    userId,
    () => {
        list.value = null;
        loadList();
    },
    { immediate: true },
);

/** The shopping list of the user, shared by the whole app. It is null until it is loaded. */
export function useShoppingList() {
    return { list, loadFailed, loadList, change, addItems, setItemChecked };
}

/** Keeps the shopping list up to date with the changes of others for as long as the component is on the page. */
export function useCurrentShoppingList() {
    let timer: number | undefined;
    const refreshWhenVisible = () => {
        if (document.visibilityState === "visible") loadList();
    };
    onMounted(() => {
        loadList();
        timer = window.setInterval(refreshWhenVisible, REFRESH_INTERVAL_MS);
        document.addEventListener("visibilitychange", refreshWhenVisible);
    });
    onUnmounted(() => {
        window.clearInterval(timer);
        document.removeEventListener("visibilitychange", refreshWhenVisible);
    });
}

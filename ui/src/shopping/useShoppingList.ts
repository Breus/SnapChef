import { onMounted, onUnmounted, ref, watch } from "vue";
import { addShoppingListItems, getShoppingList, updateShoppingListItem } from "../api/shoppingListApi.ts";
import { isTemporary } from "../api/httpClient.ts";
import { useAuth } from "../auth/useAuth.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import { readStored, store } from "../offline/storage.ts";

export const ITEM_MAX_LENGTH = 200;
const REFRESH_INTERVAL_MS = 20_000;

const { userId, isLoggedIn } = useAuth();

/** What is kept on this device, to show the list right away and to tick off items without internet. */
interface StoredShoppingList {
    userId: number | null;
    list: ShoppingList | null;
    unsentChecks: Record<number, boolean>;
}

const STORAGE_KEY = "shoppingList";

const list = ref<ShoppingList | null>(null);
/** Per item id, whether the user ticked it off, for as long as the server does not know. */
const unsentChecks = ref<Record<number, boolean>>({});
/** Whether the last request failed, so that the list may not be up to date. */
const loadFailed = ref(false);

let changeCount = 0;
let changesInProgress = 0;
/** Changes are sent one by one, so that the answer to the last one is the current state. */
let previousChange: Promise<unknown> = Promise.resolve();

/** Shows a list from the server, with the items that the user ticked off in the meantime. */
function showList(newList: ShoppingList) {
    for (const item of newList.items) item.checked = unsentChecks.value[item.id] ?? item.checked;
    list.value = newList;
}

async function loadList() {
    if (!isLoggedIn()) return;
    sendChecks().catch((error) => console.error("Failed to tick off items:", error));
    const requestedFor = userId.value;
    const changeCountBefore = changeCount;
    try {
        const loadedList = await getShoppingList();
        loadFailed.value = false;
        // While the user changes the list, what was loaded may be older than what they see.
        const isOutdated = changesInProgress > 0 || changeCount !== changeCountBefore;
        if (requestedFor === userId.value && !(list.value && isOutdated)) showList(loadedList);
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
        loadFailed.value = false;
        // The answers to the changes that are still on their way are newer.
        if (changesInProgress === 1 && requestedFor === userId.value) showList(changedList);
    } catch (error) {
        if (isTemporary(error)) loadFailed.value = true;
        // Shows the actual state again, once this change no longer counts as being in progress.
        else setTimeout(loadList);
        throw error;
    } finally {
        changesInProgress--;
    }
}

const addItems = (descriptions: string[], checked = false) =>
    change(() => addShoppingListItems(descriptions, checked));

/** Sends one by one which items are ticked off, until everything is sent or there is no connection. */
async function sendAllChecks() {
    let failure: unknown = null;
    for (;;) {
        const [unsentCheck] = Object.entries(unsentChecks.value);
        if (!unsentCheck) break;
        const [itemId, checked] = [Number(unsentCheck[0]), unsentCheck[1]];
        try {
            await change(() => updateShoppingListItem(itemId, { checked }));
        } catch (error) {
            if (isTemporary(error)) return;
            failure = error;
        }
        // The user may have changed it again in the meantime.
        if (unsentChecks.value[itemId] === checked) delete unsentChecks.value[itemId];
    }
    if (failure) throw failure;
}

let sendingChecks: Promise<void> | null = null;

function sendChecks() {
    sendingChecks ??= sendAllChecks().finally(() => {
        sendingChecks = null;
    });
    return sendingChecks;
}

/** Shows the item as checked or unchecked right away, and saves it once there is a connection. */
function setItemChecked(itemId: number, checked: boolean) {
    const item = list.value?.items.find((candidate) => candidate.id === itemId);
    if (item) item.checked = checked;
    unsentChecks.value[itemId] = checked;
    return sendChecks();
}

watch(
    userId,
    () => {
        const stored = readStored<StoredShoppingList>(STORAGE_KEY);
        const isOfUser = stored !== null && userId.value !== null && stored.userId === userId.value;
        list.value = isOfUser ? stored.list : null;
        unsentChecks.value = isOfUser ? stored.unsentChecks : {};
        loadList();
    },
    { immediate: true },
);
watch(
    [list, unsentChecks],
    () => {
        const stored: StoredShoppingList = { userId: userId.value, list: list.value, unsentChecks: unsentChecks.value };
        store(STORAGE_KEY, stored);
    },
    { deep: true },
);
window.addEventListener("online", loadList);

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

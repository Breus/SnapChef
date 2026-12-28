import { onMounted, onUnmounted, ref, watch } from "vue";
import * as api from "../api/shoppingListApi.ts";
import { useAuth } from "../auth/useAuth.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";

export const ITEM_MAX_LENGTH = 200;
export const LIST_NAME_MAX_LENGTH = 100;
const REFRESH_INTERVAL_MS = 20_000;

const { userId, isLoggedIn } = useAuth();

const lists = ref<ShoppingList[]>([]);
const status = ref<"loading" | "ready" | "failed">("loading");

let changeCount = 0;
let changesInProgress = 0;
/** Changes are sent one by one, so that the answer to the last one is the current state. */
let previousChange: Promise<unknown> = Promise.resolve();

async function loadLists() {
    if (!isLoggedIn()) return;
    const requestedFor = userId.value;
    const changeCountBefore = changeCount;
    if (status.value === "failed") status.value = "loading";
    try {
        const loadedLists = await api.getShoppingLists();
        if (requestedFor !== userId.value) return;
        // While the user changes a list, what was loaded may be older than what they see.
        if (status.value === "ready" && (changesInProgress > 0 || changeCount !== changeCountBefore)) return;
        lists.value = loadedLists;
        status.value = "ready";
    } catch (error) {
        console.error("Failed to load shopping lists:", error);
        if (status.value === "loading") status.value = "failed";
    }
}

async function change<Result>(request: () => Promise<Result>, applyResult: (result: Result) => void): Promise<Result> {
    changeCount++;
    changesInProgress++;
    const currentChange = previousChange.then(request);
    previousChange = currentChange.catch(() => {});
    try {
        const result = await currentChange;
        applyResult(result);
        return result;
    } catch (error) {
        // Shows the actual state again, once this change no longer counts as being in progress.
        setTimeout(loadLists);
        throw error;
    } finally {
        changesInProgress--;
    }
}

function replaceList(changedList: ShoppingList) {
    // The answers to the changes that are still on their way are newer.
    if (changesInProgress > 1) return;
    lists.value = lists.value.map((list) => (list.id === changedList.id ? changedList : list));
}

function removeList(listId: number) {
    lists.value = lists.value.filter((list) => list.id !== listId);
}

const createList = (name: string) => change(() => api.createShoppingList(name), (list) => lists.value.push(list));
const renameList = (listId: number, name: string) => change(() => api.renameShoppingList(listId, name), replaceList);
const deleteList = (listId: number) => change(() => api.deleteShoppingList(listId), () => removeList(listId));
const shareList = (listId: number, username: string) => change(() => api.addShoppingListMember(listId, username), replaceList);
const addItems = (listId: number, descriptions: string[]) => change(() => api.addShoppingListItems(listId, descriptions), replaceList);
const deleteItem = (listId: number, itemId: number) => change(() => api.deleteShoppingListItem(listId, itemId), replaceList);
const deleteCheckedItems = (listId: number) => change(() => api.deleteCheckedShoppingListItems(listId), replaceList);
const renameItem = (listId: number, itemId: number, description: string) =>
    change(() => api.updateShoppingListItem(listId, itemId, { description }), replaceList);

/** Shows the item as checked or unchecked right away, before it is saved. */
function setItemChecked(listId: number, itemId: number, checked: boolean) {
    const item = lists.value.find((list) => list.id === listId)?.items.find((candidate) => candidate.id === itemId);
    if (item) item.checked = checked;
    return change(() => api.updateShoppingListItem(listId, itemId, { checked }), replaceList);
}

/** Stops sharing the list with someone, or leaves the list when that is the current user. */
function removeMember(listId: number, memberId: number) {
    return change(
        () => api.removeShoppingListMember(listId, memberId),
        () => {
            if (memberId === userId.value) {
                removeList(listId);
                return;
            }
            const list = lists.value.find((candidate) => candidate.id === listId);
            if (list) list.members = list.members.filter((member) => member.userId !== memberId);
        },
    );
}

watch(userId, () => {
    lists.value = [];
    status.value = "loading";
});

/** The shopping lists of the user and those shared with them, shared by the whole app. */
export function useShoppingLists() {
    return {
        lists,
        status,
        loadLists,
        createList,
        renameList,
        deleteList,
        shareList,
        removeMember,
        addItems,
        renameItem,
        setItemChecked,
        deleteItem,
        deleteCheckedItems,
    };
}

/** Loads the shopping lists and, for as long as the component is on the page, the changes that others make. */
export function useCurrentShoppingLists() {
    let timer: number | undefined;
    const refreshWhenVisible = () => {
        if (document.visibilityState === "visible") loadLists();
    };
    onMounted(() => {
        loadLists();
        timer = window.setInterval(refreshWhenVisible, REFRESH_INTERVAL_MS);
        document.addEventListener("visibilitychange", refreshWhenVisible);
    });
    onUnmounted(() => {
        window.clearInterval(timer);
        document.removeEventListener("visibilitychange", refreshWhenVisible);
    });
}

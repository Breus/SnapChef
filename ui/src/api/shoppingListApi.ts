import type ShoppingList from "../models/domain/ShoppingList.ts";
import type { ShoppingListItem } from "../models/domain/ShoppingList.ts";
import type { ShoppingListResponse, ShoppingListsResponse } from "../models/dto/ShoppingListResponse.ts";
import { del, get, patch, post, put } from "./httpClient.ts";

const auth = { auth: "accessToken" } as const;

export const getShoppingLists = async (): Promise<ShoppingList[]> =>
    (await get<ShoppingListsResponse>("shopping-lists", auth)).shoppingLists;

export const createShoppingList = async (name: string): Promise<ShoppingList> =>
    (await post<ShoppingListResponse>("shopping-lists", { name }, auth)).shoppingList;

export const renameShoppingList = async (listId: number, name: string): Promise<ShoppingList> =>
    (await put<ShoppingListResponse>(`shopping-lists/${listId}`, { name }, auth)).shoppingList;

export const deleteShoppingList = (listId: number): Promise<void> => del<void>(`shopping-lists/${listId}`, auth);

export const addShoppingListMember = async (listId: number, username: string): Promise<ShoppingList> =>
    (await post<ShoppingListResponse>(`shopping-lists/${listId}/members`, { username }, auth)).shoppingList;

export const removeShoppingListMember = (listId: number, userId: number): Promise<void> =>
    del<void>(`shopping-lists/${listId}/members/${userId}`, auth);

export const addShoppingListItems = async (listId: number, descriptions: string[]): Promise<ShoppingList> =>
    (await post<ShoppingListResponse>(`shopping-lists/${listId}/items`, { descriptions }, auth)).shoppingList;

export const updateShoppingListItem = async (
    listId: number,
    itemId: number,
    changes: Partial<Omit<ShoppingListItem, "id">>,
): Promise<ShoppingList> =>
    (await patch<ShoppingListResponse>(`shopping-lists/${listId}/items/${itemId}`, changes, auth)).shoppingList;

export const deleteShoppingListItem = async (listId: number, itemId: number): Promise<ShoppingList> =>
    (await del<ShoppingListResponse>(`shopping-lists/${listId}/items/${itemId}`, auth)).shoppingList;

export const deleteCheckedShoppingListItems = async (listId: number): Promise<ShoppingList> =>
    (await del<ShoppingListResponse>(`shopping-lists/${listId}/checked-items`, auth)).shoppingList;

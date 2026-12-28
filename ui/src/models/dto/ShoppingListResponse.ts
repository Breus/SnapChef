import type ShoppingList from "../domain/ShoppingList.ts";

export interface ShoppingListResponse {
    shoppingList: ShoppingList;
}

export interface ShoppingListsResponse {
    shoppingLists: ShoppingList[];
}

export interface ShoppingListUser {
    userId: number;
    username: string;
}

export interface ShoppingListItem {
    id: number;
    description: string;
    checked: boolean;
}

export default interface ShoppingList {
    id: number;
    name: string;
    owner: ShoppingListUser;
    /** The people the owner shares the list with. */
    members: ShoppingListUser[];
    items: ShoppingListItem[];
}

export interface ShoppingListItem {
    id: number;
    description: string;
    checked: boolean;
}

export interface ShoppingListMember {
    userId: number;
    username: string;
    /** Whether they accepted the invitation. */
    accepted: boolean;
}

export interface ShoppingListInvitation {
    id: number;
    ownerName: string;
}

/** The shopping list that the user currently uses: their own, or one that is shared with them. */
export default interface ShoppingList {
    owner: { userId: number; username: string };
    /** The people the owner invited. */
    members: ShoppingListMember[];
    items: ShoppingListItem[];
    /** The invitations that the user has not answered yet. */
    invitations: ShoppingListInvitation[];
}

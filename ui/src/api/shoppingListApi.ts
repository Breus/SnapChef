import type ShoppingList from "../models/domain/ShoppingList.ts";
import type { ShoppingListItem } from "../models/domain/ShoppingList.ts";
import type { ShoppingListResponse } from "../models/dto/ShoppingListResponse.ts";
import { del, get, patch, post } from "./httpClient.ts";

const PATH = "shopping-list";
const auth = { auth: "accessToken" } as const;

const listOf = async (response: Promise<ShoppingListResponse>): Promise<ShoppingList> => (await response).shoppingList;

export const getShoppingList = () => listOf(get(PATH, auth));

export const addShoppingListItems = (descriptions: string[]) => listOf(post(`${PATH}/items`, { descriptions }, auth));

export const updateShoppingListItem = (itemId: number, changes: Partial<Omit<ShoppingListItem, "id">>) =>
    listOf(patch(`${PATH}/items/${itemId}`, changes, auth));

export const deleteShoppingListItem = (itemId: number) => listOf(del(`${PATH}/items/${itemId}`, auth));

export const deleteCheckedShoppingListItems = () => listOf(del(`${PATH}/checked-items`, auth));

export const inviteToShoppingList = (username: string) => listOf(post(`${PATH}/members`, { username }, auth));

export const removeShoppingListMember = (userId: number) => listOf(del(`${PATH}/members/${userId}`, auth));

export const acceptShoppingListInvitation = (invitationId: number) =>
    listOf(post(`${PATH}/invitations/${invitationId}/accept`, undefined, auth));

export const declineShoppingListInvitation = (invitationId: number) =>
    listOf(del(`${PATH}/invitations/${invitationId}`, auth));

export const leaveSharedShoppingList = () => listOf(post(`${PATH}/leave`, undefined, auth));

<script setup lang="ts">
import {computed, ref} from "vue";
import {inviteToShoppingList, leaveSharedShoppingList, removeShoppingListMember} from "../api/shoppingListApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import AppIcon from "./AppIcon.vue";

const {list, attempt} = defineProps<{
    list: ShoppingList;
    /** Makes a change, tells the user when it fails, and returns whether it succeeded. */
    attempt: (request: () => Promise<ShoppingList>) => Promise<boolean>;
}>();
const {messages} = useLanguage();
const {userId} = useAuth();

const isOwner = computed(() => list.owner.userId === userId.value);
/** The names of the others who use the list. */
const others = computed(() => [
    ...(isOwner.value ? [] : [list.owner.username]),
    ...list.members.filter((member) => member.accepted && member.userId !== userId.value).map((member) => member.username),
]);
const username = ref("");

const invite = async () => {
    const invitedName = username.value.trim();
    if (invitedName && (await attempt(() => inviteToShoppingList(invitedName)))) username.value = "";
};
</script>

<template>
    <details class="panel">
        <summary class="min-h-11 px-4 py-3 font-semibold wrap-anywhere">
            {{ others.length ? messages.shopping.sharedWith(others.join(", ")) : messages.shopping.shareList }}
        </summary>
        <div class="px-4 pb-4">
            <template v-if="isOwner">
                <ul v-if="list.members.length" class="mb-2">
                    <li v-for="member in list.members" :key="member.userId" class="flex min-h-11 items-center gap-2">
                        <span class="min-w-0 wrap-anywhere">{{ member.username }}</span>
                        <span v-if="!member.accepted" class="text-sm text-muted">{{ messages.shopping.invited }}</span>
                        <button type="button" class="ml-auto flex h-11 w-11 shrink-0 items-center justify-center rounded-md text-muted hover:text-red-700"
                                :aria-label="messages.shopping.remove(member.username)" @click="attempt(() => removeShoppingListMember(member.userId))">
                            <AppIcon name="close" class="h-5! w-5!"/>
                        </button>
                    </li>
                </ul>
                <form @submit.prevent="invite">
                    <label for="share-with" class="label">{{ messages.shopping.shareWith }}</label>
                    <div class="flex flex-wrap gap-2">
                        <input id="share-with" v-model="username" type="text" maxlength="50" autocomplete="off" autocapitalize="none" spellcheck="false"
                               enterkeyhint="done" :placeholder="messages.register.username" class="field w-40! min-w-0 flex-1"/>
                        <button type="submit" class="button">{{ messages.shopping.invite }}</button>
                    </div>
                </form>
            </template>
            <button v-else type="button" class="button w-full" @click="attempt(leaveSharedShoppingList)">{{ messages.shopping.leave }}</button>
        </div>
    </details>
</template>

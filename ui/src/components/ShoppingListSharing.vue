<script setup lang="ts">
import {computed, nextTick, onUnmounted, ref, watch} from "vue";
import {inviteToShoppingList, leaveSharedShoppingList, removeShoppingListMember, suggestInvitees} from "../api/shoppingListApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type ShoppingList from "../models/domain/ShoppingList.ts";
import AppIcon from "./AppIcon.vue";
import {showWhenOpened} from "./showWhenOpened.ts";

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
const SUGGESTION_DELAY_MS = 250;
const username = ref("");
/** The usernames that match what is typed. It is null until they are known. */
const suggestions = ref<string[] | null>(null);
let suggestionTimer: number | undefined;

watch(username, (text) => {
    window.clearTimeout(suggestionTimer);
    suggestions.value = null;
    if (text.trim().length < 2) return;
    suggestionTimer = window.setTimeout(async () => {
        try {
            const usernames = await suggestInvitees(text.trim());
            if (text === username.value) suggestions.value = usernames;
        } catch (error) {
            // The username can still be typed in full.
            console.error("Failed to load suggestions:", error);
        }
    }, SUGGESTION_DELAY_MS);
});
onUnmounted(() => window.clearTimeout(suggestionTimer));

/** Moves the field to the top on a touch screen, so that the on-screen keyboard doesn't cover the suggestions. */
const hasRoomForSuggestions = ref(false);
const makeRoomForSuggestions = async (event: FocusEvent) => {
    if (!window.matchMedia("(pointer: coarse)").matches) return;
    hasRoomForSuggestions.value = true;
    await nextTick();
    (event.target as HTMLInputElement).scrollIntoView({block: "start", behavior: "smooth"});
};

const invite = async (invitedName: string) => {
    if (invitedName && (await attempt(() => inviteToShoppingList(invitedName)))) username.value = "";
};
const inviteTyped = () => invite((suggestions.value?.length === 1 && suggestions.value[0]) || username.value.trim());
</script>

<template>
    <details class="panel scroll-mb-36" @toggle="showWhenOpened">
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
                <form @submit.prevent="inviteTyped">
                    <label for="share-with" class="label">{{ messages.shopping.shareWith }}</label>
                    <input id="share-with" v-model="username" type="text" maxlength="50" autocomplete="off" autocapitalize="none" spellcheck="false"
                           enterkeyhint="done" :placeholder="messages.register.username" class="field scroll-mt-14"
                           @focus="makeRoomForSuggestions"/>
                    <div aria-live="polite">
                        <ul v-if="suggestions?.length" class="mt-2 overflow-hidden rounded-lg border border-line">
                            <li v-for="suggestion in suggestions" :key="suggestion" class="border-b border-line last:border-0">
                                <button type="button" class="flex min-h-12 w-full items-center justify-between gap-3 px-3 text-left -outline-offset-3 hover:bg-soft"
                                        @mousedown.prevent @click="invite(suggestion)">
                                    <span class="min-w-0 wrap-anywhere">{{ suggestion }}</span>
                                    <span class="shrink-0 font-semibold text-accent">{{ messages.shopping.invite }}</span>
                                </button>
                            </li>
                        </ul>
                        <p v-else-if="suggestions" class="mt-2 text-muted">{{ messages.shopping.nobodyFound }}</p>
                    </div>
                </form>
            </template>
            <button v-else type="button" class="button w-full" @click="attempt(leaveSharedShoppingList)">{{ messages.shopping.leave }}</button>
        </div>
    </details>
    <div v-if="hasRoomForSuggestions" class="h-[45vh]"></div>
</template>

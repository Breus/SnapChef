<script setup lang="ts">
import {computed, onMounted, ref} from "vue";
import {describeError} from "../api/describeError.ts";
import {getAllUsers, setAdmin} from "../api/userAdministrationApi.ts";
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import type UserSummary from "../models/domain/UserSummary.ts";
import AppIcon from "./AppIcon.vue";
import ConfirmDialog from "./ConfirmDialog.vue";
import MessagePage from "./MessagePage.vue";
import NotFoundView from "./NotFoundView.vue";

const {messages} = useLanguage();
const {isAdmin, userId} = useAuth();

const users = ref<UserSummary[] | null>(null);
const loadFailed = ref(false);
const search = ref("");
/** The user whose role changes once the change is confirmed. */
const userToChange = ref<UserSummary | null>(null);
const changeError = ref<string | null>(null);
const isChanging = ref(false);

const visibleUsers = computed(() => {
    const text = search.value.trim().toLowerCase();
    return users.value?.filter((user) => `${user.username}\n${user.emailAddress}`.toLowerCase().includes(text)) ?? [];
});

const loadUsers = async () => {
    loadFailed.value = false;
    try {
        users.value = await getAllUsers();
    } catch (error) {
        console.error("Failed to load users:", error);
        loadFailed.value = true;
    }
};

const askToChange = (user: UserSummary) => {
    changeError.value = null;
    userToChange.value = user;
};

const changeRole = async () => {
    const user = userToChange.value;
    if (!user) return;
    isChanging.value = true;
    try {
        await setAdmin(user.userId, !user.isAdmin);
        user.isAdmin = !user.isAdmin;
        userToChange.value = null;
    } catch (error) {
        changeError.value = describeError(error);
    } finally {
        isChanging.value = false;
    }
};

onMounted(() => {
    if (isAdmin.value) loadUsers();
});
</script>

<template>
    <NotFoundView v-if="!isAdmin"/>
    <MessagePage v-else-if="loadFailed" :title="messages.users.loadFailed" :message="messages.recipe.failedMessage">
        <button type="button" class="button button-primary" @click="loadUsers">{{ messages.tryAgain }}</button>
    </MessagePage>
    <div v-else-if="users" class="mx-auto max-w-lg px-3 pt-2 pb-8 sm:pt-8">
        <router-link to="/profile" class="button button-quiet -ml-1 gap-1 px-2 text-muted"><AppIcon name="back" class="h-5! w-5!"/> {{ messages.menu.profile }}</router-link>
        <h1 class="mt-1 mb-4 px-1 text-3xl font-bold">{{ messages.users.title }}</h1>
        <div class="relative mb-3">
            <AppIcon name="search" class="pointer-events-none absolute top-2.5 left-3 text-muted"/>
            <input v-model="search" type="search" class="field pl-11" autocapitalize="none" enterkeyhint="search"
                   :placeholder="messages.users.search" :aria-label="messages.users.search"/>
        </div>
        <ul v-if="visibleUsers.length" class="panel">
            <li v-for="user in visibleUsers" :key="user.userId" class="flex min-h-16 items-center gap-3 border-b border-line py-2 pl-4 last:border-0">
                <div class="min-w-0 flex-1">
                    <p class="font-semibold wrap-anywhere">{{ user.username }}</p>
                    <p class="text-sm wrap-anywhere text-muted">{{ user.emailAddress }}</p>
                </div>
                <label v-if="user.isEmailConfirmed" class="flex min-h-11 shrink-0 items-center gap-2 pr-4 pl-2 text-sm"
                       :class="user.userId === userId ? 'text-muted' : 'cursor-pointer'">
                    <input type="checkbox" class="h-5 w-5 accent-accent" :checked="user.isAdmin" :disabled="user.userId === userId"
                           :aria-label="messages.users.adminLabel(user.username)" @click.prevent="askToChange(user)"/>
                    {{ messages.users.admin }}
                </label>
                <span v-else class="max-w-28 shrink-0 pr-4 text-right text-sm text-muted">{{ messages.users.emailNotConfirmed }}</span>
            </li>
        </ul>
        <p v-else role="status" class="px-1 py-4 text-muted">{{ messages.users.nobodyFound }}</p>
        <ConfirmDialog v-if="userToChange"
                       :title="userToChange.isAdmin ? messages.users.removeTitle(userToChange.username) : messages.users.makeTitle(userToChange.username)"
                       :message="userToChange.isAdmin ? messages.users.removeMessage : messages.users.makeMessage"
                       :confirm-label="userToChange.isAdmin ? messages.users.remove : messages.users.make"
                       :error="changeError" :busy="isChanging" @confirm="changeRole" @cancel="userToChange = null"/>
    </div>
</template>

<script setup lang="ts">
import {useLanguage} from "./i18n/useLanguage.ts";
import {computed, onMounted, onUnmounted} from "vue";
import {useRoute} from "vue-router";
import {useAuth} from "./auth/useAuth.ts";
import AppIcon from "./components/AppIcon.vue";
import {useOpenFilter} from "./recipes/useOpenFilter.ts";
import {useShoppingList} from "./shopping/useShoppingList.ts";
import {type RecipeFilter, useRecipes} from "./recipes/useRecipes.ts";

const {messages} = useLanguage();
const route = useRoute();
const {isLoggedIn} = useAuth();
const {filter, loadRecipes} = useRecipes();
const {list} = useShoppingList();
const openFilter = useOpenFilter();

const isEditing = computed(() => route.name === "CreateRecipe" || route.name === "EditRecipe");
const isShown = (name: RecipeFilter) => (route.name === "RecipeList" && filter.value === name ? "page" : undefined);
const isInProfile = computed(() => route.name === "Profile" || route.name === "Users" || route.name === "Login");
/** Whether the page is reached through "more" on phones. */
const isInMore = computed(() => route.name === "More" || isInProfile.value || isShown("MY") !== undefined);
const itemClass = "flex min-h-16 flex-auto sm:flex-1 flex-col items-center justify-center gap-0.5 rounded-card text-sm font-semibold sm:text-xs text-muted hover:text-ink aria-[current=page]:text-accent lg:w-24 lg:flex-none lg:py-2 lg:aria-[current=page]:bg-soft";

/** An installed app can stay open for days. */
const refreshWhenVisible = () => {
    if (document.visibilityState === "visible") loadRecipes();
};
onMounted(() => {
    loadRecipes();
    document.addEventListener("visibilitychange", refreshWhenVisible);
});
onUnmounted(() => document.removeEventListener("visibilitychange", refreshWhenVisible));
</script>

<template>
    <div class="flex min-h-dvh flex-col lg:flex-row-reverse">
        <main class="min-w-0 flex-1">
            <router-view v-slot="{Component: page, route: shownRoute}">
                <component :is="page" :key="shownRoute.path" class="page"/>
            </router-view>
        </main>
        <nav :aria-label="messages.menu.label" :class="{'hidden lg:flex': isEditing}"
             class="sticky bottom-0 z-20 flex border-t border-line bg-surface px-1 pb-[env(safe-area-inset-bottom)] lg:top-0 lg:h-dvh lg:flex-col lg:gap-1 lg:overflow-y-auto lg:border-t-0 lg:border-r lg:p-2">
            <button type="button" :class="itemClass" :aria-current="isShown('ALL')" @click="openFilter('ALL')"><AppIcon name="book"/>{{ messages.menu.recipes }}</button>
            <button type="button" :class="itemClass" :aria-current="isShown('FAVORITES')" @click="openFilter('FAVORITES')"><AppIcon name="heart"/>{{ messages.menu.saved }}</button>
            <router-link to="/shopping-list" :class="itemClass">
                <span class="relative">
                    <AppIcon name="cart"/>
                    <span v-if="list?.invitations.length" class="absolute -top-1 -right-1.5 h-3 w-3 rounded-full border-2 border-surface bg-red-700"></span>
                </span>{{ messages.menu.shopping }}
            </router-link>
            <router-link to="/recipe/create" :class="itemClass" class="max-sm:hidden lg:order-first lg:mb-2">
                <span class="flex h-8 w-12 items-center justify-center rounded-full bg-accent text-white"><AppIcon name="plus"/></span>{{ messages.menu.create }}
            </router-link>
            <button type="button" :class="itemClass" class="max-sm:hidden" :aria-current="isShown('MY')" @click="openFilter('MY')"><AppIcon name="pencil"/>{{ messages.menu.mine }}</button>
            <router-link :to="isLoggedIn() ? '/profile' : '/login'" :class="itemClass" class="max-sm:hidden lg:mt-auto" :aria-current="isInProfile ? 'page' : undefined">
                <AppIcon name="person"/>{{ isLoggedIn() ? messages.menu.profile : messages.menu.login }}
            </router-link>
            <router-link to="/more" :class="itemClass" class="sm:hidden" :aria-current="isInMore ? 'page' : undefined"><AppIcon name="more"/>{{ messages.menu.more }}</router-link>
        </nav>
    </div>
</template>

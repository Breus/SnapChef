<script setup lang="ts">
import {useAuth} from "../auth/useAuth.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import {useOpenFilter} from "../recipes/useOpenFilter.ts";
import AppIcon from "./AppIcon.vue";
import InstallApp from "./InstallApp.vue";

const {messages} = useLanguage();
const {isLoggedIn} = useAuth();
const openFilter = useOpenFilter();

const rowClass = "flex min-h-16 w-full items-center gap-4 px-4 text-left text-lg font-semibold -outline-offset-3 hover:bg-soft";
</script>

<template>
    <div class="mx-auto max-w-lg px-3 pt-4 pb-8">
        <h1 class="sr-only">{{ messages.menu.more }}</h1>
        <ul class="panel overflow-hidden">
            <li class="border-b border-line">
                <router-link to="/recipe/create" :class="rowClass"><AppIcon name="plus" class="text-accent"/>{{ messages.form.newTitle }}</router-link>
            </li>
            <li class="border-b border-line">
                <button type="button" :class="rowClass" @click="openFilter('MY')"><AppIcon name="pencil" class="text-accent"/>{{ messages.list.titles.MY }}</button>
            </li>
            <li>
                <router-link :to="isLoggedIn() ? '/profile' : '/login'" :class="rowClass">
                    <AppIcon name="person" class="text-accent"/>{{ isLoggedIn() ? messages.menu.profile : messages.menu.login }}
                </router-link>
            </li>
        </ul>
        <InstallApp class="mt-3"/>
    </div>
</template>

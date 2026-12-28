<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {useRecipes} from "../recipes/useRecipes.ts";
import AppIcon from "./AppIcon.vue";

const {messages} = useLanguage();
const {search: searchText} = useRecipes();
</script>

<template>
    <div class="relative">
        <AppIcon name="search" class="pointer-events-none absolute top-2.5 left-3 text-muted"/>
        <input v-model="searchText" type="search" class="field pl-11" :placeholder="messages.list.search" :aria-label="messages.list.search"
               enterkeyhint="search" @keydown.enter="($event.target as HTMLInputElement).blur()"/>
    </div>
</template>

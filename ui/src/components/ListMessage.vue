<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {computed} from "vue";
import {useOpenFilter} from "../recipes/useOpenFilter.ts";
import {useRecipes} from "../recipes/useRecipes.ts";

const {messages} = useLanguage();
const {status, search, cravingId, filter, loadRecipes, clearFilters} = useRecipes();
const openFilter = useOpenFilter();
const isFiltered = computed(() => search.value.trim() !== "" || cravingId.value !== "");
</script>

<template>
    <div class="px-4 py-16 text-center" role="status">
        <p v-if="status === 'loading'" class="shown-late text-muted">{{ messages.list.loading }}</p>
        <template v-else-if="status === 'failed'">
            <p class="mb-4 text-lg">{{ messages.list.failed }}</p>
            <button type="button" class="button button-primary" @click="loadRecipes">{{ messages.tryAgain }}</button>
        </template>
        <template v-else-if="isFiltered">
            <p class="mb-4 text-lg">{{ messages.list.noMatches }}</p>
            <button type="button" class="button" @click="clearFilters">{{ messages.list.clearSearch }}</button>
        </template>
        <template v-else-if="filter === 'FAVORITES'">
            <p class="mb-4 text-lg">{{ messages.list.nothingSaved }}</p>
            <button type="button" class="button" @click="openFilter('ALL')">{{ messages.browseRecipes }}</button>
        </template>
        <template v-else>
            <p class="mb-4 text-lg">{{ messages.list.empty }}</p>
            <router-link to="/recipe/create" class="button button-primary">{{ messages.list.add }}</router-link>
        </template>
    </div>
</template>

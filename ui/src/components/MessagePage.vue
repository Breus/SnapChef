<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";

const {messages} = useLanguage();
defineProps<{
    title: string;
    message: string;
}>();
</script>

<template>
    <div class="flex min-h-[70vh] flex-col items-center justify-center px-6 py-6 text-center">
        <svg class="mb-6 h-44 max-h-[30vh] sm:h-56" viewBox="0 0 200 200" fill="none" aria-hidden="true">
            <circle cx="100" cy="100" r="96" class="fill-soft"/>
            <circle cx="100" cy="102" r="46" class="fill-surface stroke-accent" stroke-width="4"/>
            <circle cx="100" cy="102" r="31" class="stroke-line" stroke-width="3"/>
            <g class="stroke-accent" stroke-width="5" stroke-linecap="round" stroke-linejoin="round">
                <path d="M28 66v18a9 9 0 0 0 18 0V66M37 66v72"/>
                <path d="M163 138V66c-9 5-13 16-13 28 0 7 4 11 13 11"/>
            </g>
            <g class="fill-accent">
                <circle cx="89" cy="97" r="3.5"/>
                <circle cx="111" cy="97" r="3.5"/>
            </g>
            <path d="M90 113c5-6 15-6 20 0" class="stroke-accent" stroke-width="4" stroke-linecap="round"/>
        </svg>
        <h1 class="mb-3 text-2xl font-bold sm:text-3xl">{{ title }}</h1>
        <p class="mb-8 max-w-md text-muted sm:text-lg">{{ message }}</p>
        <slot>
            <router-link to="/" class="button button-primary">{{ messages.browseRecipes }}</router-link>
        </slot>
    </div>
</template>

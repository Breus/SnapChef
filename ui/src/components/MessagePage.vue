<script setup lang="ts">
defineProps<{
    title: string;
    message: string;
}>();
</script>

<template>
    <main class="flex min-h-[80vh] flex-col items-center justify-center px-6 py-6 text-center">
        <svg class="mb-6 h-44 max-h-[30vh] sm:h-56" viewBox="0 0 200 200" fill="none" aria-hidden="true">
            <circle cx="100" cy="100" r="96" class="fill-green-100"/>
            <ellipse cx="100" cy="158" rx="52" ry="6" class="fill-green-200"/>
            <circle cx="100" cy="102" r="46" class="fill-white stroke-green-700" stroke-width="4"/>
            <circle cx="100" cy="102" r="31" class="stroke-green-300" stroke-width="3"/>
            <g class="stroke-green-700" stroke-width="5" stroke-linecap="round" stroke-linejoin="round">
                <path d="M28 66v18a9 9 0 0 0 18 0V66M37 66v72"/>
                <path d="M163 138V66c-9 5-13 16-13 28 0 7 4 11 13 11"/>
            </g>
            <g class="fill-green-700">
                <circle cx="89" cy="97" r="3.5"/>
                <circle cx="111" cy="97" r="3.5"/>
            </g>
            <path d="M90 113c5-6 15-6 20 0" class="stroke-green-700" stroke-width="4" stroke-linecap="round"/>
        </svg>
        <h1 class="mb-3 text-2xl font-bold text-gray-900 sm:text-3xl">{{ title }}</h1>
        <p class="mb-8 max-w-md text-gray-600 sm:text-lg">{{ message }}</p>
        <slot>
            <router-link to="/"
                         class="inline-flex min-h-11 items-center rounded-md bg-green-700 px-6 font-medium text-white shadow-sm hover:bg-green-800">
                Browse recipes
            </router-link>
        </slot>
    </main>
</template>

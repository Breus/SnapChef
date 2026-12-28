<script setup lang="ts">
const paths = {
    book: "M12 6.5C10 5 7 4.5 3 5v13.5c4-.5 7 0 9 1.5 2-1.5 5-2 9-1.5V5c-4-.5-7 0-9 1.5ZM12 6.5V20",
    plus: "M12 5v14M5 12h14",
    person: "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM4.5 20.5a7.5 7.5 0 0 1 15 0",
    pencil: "M4 20h4L19 9l-4-4L4 16zM13 7l4 4",
    back: "M15 19l-7-7 7-7",
    next: "M9 5l7 7-7 7",
    heart: "M21 8.250c0-2.485-2.099-4.5-4.688-4.5-1.935 0-3.597 1.126-4.312 2.733-.715-1.607-2.377-2.733-4.313-2.733C5.100 3.750 3 5.765 3 8.250c0 7.220 9 12 9 12s9-4.780 9-12Z",
    search: "M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14ZM16 16l5 5",
    cart: "M3 4h2.200l2.300 11h9.800L19.500 7.500H6M9 19.500h.01M16.500 19.500h.01",
    more: "M4 7h16M4 12h16M4 17h16",
    trash: "M5 7h14M10 4h4M7 7l1 13h8l1-13M10.500 11v5.500M13.500 11v5.500",
    download: "M12 4v11M7.500 10.500 12 15l4.500-4.500M5 20h14",
    close: "M6 6l12 12M18 6L6 18",
};

defineProps<{name: keyof typeof paths; filled?: boolean}>();
</script>

<template>
    <svg class="h-6 w-6 shrink-0" viewBox="0 0 24 24" :fill="filled ? 'currentColor' : 'none'" stroke="currentColor"
         stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path :d="paths[name]"/>
    </svg>
</template>

<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {computed, onMounted, onUnmounted, ref, useTemplateRef} from "vue";
import type Recipe from "../models/domain/Recipe.ts";
import AppIcon from "./AppIcon.vue";
import IngredientChecklist from "./IngredientChecklist.vue";

const {messages} = useLanguage();
const {recipe} = defineProps<{recipe: Recipe}>();
const checkedIngredients = defineModel<number[]>("checkedIngredients", {required: true});
const emit = defineEmits<{close: []}>();

const dialog = useTemplateRef("dialog");
const stepIndex = ref(0);
const showIngredients = ref(false);
const step = computed(() => recipe.preparationSteps[stepIndex.value]);
const isLastStep = computed(() => stepIndex.value === recipe.preparationSteps.length - 1);

const goToStep = (index: number) => {
    stepIndex.value = Math.min(Math.max(index, 0), recipe.preparationSteps.length - 1);
    showIngredients.value = false;
};

/** Goes to the next step when the right half is tapped, and to the previous step for the left half. */
const goToTappedSide = (event: MouseEvent) => {
    // Selecting text also ends with a click.
    if (window.getSelection()?.isCollapsed === false) return;
    const {left, width} = (event.currentTarget as HTMLElement).getBoundingClientRect();
    goToStep(stepIndex.value + (event.clientX < left + width / 2 ? -1 : 1));
};

let wakeLock: WakeLockSentinel | null = null;
let isClosed = false;

const keepScreenOn = async () => {
    if (document.visibilityState !== "visible" || !("wakeLock" in navigator)) return;
    try {
        wakeLock = await navigator.wakeLock.request("screen");
        if (isClosed) await wakeLock.release();
    } catch (error) {
        console.info("The screen may turn off while cooking:", error);
    }
};

onMounted(() => {
    dialog.value?.showModal();
    keepScreenOn();
    document.addEventListener("visibilitychange", keepScreenOn);
});
onUnmounted(() => {
    isClosed = true;
    document.removeEventListener("visibilitychange", keepScreenOn);
    wakeLock?.release();
});
</script>

<template>
    <dialog ref="dialog" class="m-0 h-dvh max-h-none w-screen max-w-none bg-surface text-ink" :aria-label="messages.cooking.label"
            @cancel.prevent="emit('close')" @keydown.right="goToStep(stepIndex + 1)" @keydown.left="goToStep(stepIndex - 1)">
        <div class="flex h-full flex-col pt-[env(safe-area-inset-top)] pb-[env(safe-area-inset-bottom)]">
            <header class="flex items-center gap-2 border-b border-line px-2 py-1 sm:px-4">
                <p class="min-w-0 flex-1 truncate px-2 font-semibold">{{ recipe.title }}</p>
                <button type="button" class="button button-quiet lg:hidden" :aria-expanded="showIngredients"
                        @click="showIngredients = !showIngredients">
                    {{ showIngredients ? messages.cooking.step : messages.ingredients }}
                </button>
                <button type="button" class="button button-quiet px-3" :aria-label="messages.cooking.stop" @click="emit('close')">
                    <AppIcon name="close"/>
                </button>
            </header>
            <div class="flex min-h-0 flex-1">
                <aside class="w-full overflow-y-auto bg-page p-6 lg:block lg:w-80 lg:border-r lg:border-line xl:w-96" :class="{hidden: !showIngredients}">
                    <h2 class="mb-3 text-xl font-bold">{{ messages.ingredients }}</h2>
                    <IngredientChecklist v-model="checkedIngredients" :ingredients="recipe.ingredients"/>
                </aside>
                <!-- biome-ignore lint/a11y/noStaticElementInteractions: the buttons and arrow keys do the same -->
                <!-- biome-ignore lint/a11y/useKeyWithClickEvents: the buttons and arrow keys do the same -->
                <div class="min-w-0 flex-1 touch-manipulation flex-col overflow-y-auto p-6 sm:p-12 lg:flex" :class="showIngredients ? 'hidden' : 'flex'"
                     @click="goToTappedSide">
                    <div class="m-auto w-full max-w-3xl wrap-anywhere" aria-live="polite">
                        <p class="mb-4 text-lg text-muted">{{ messages.cooking.stepOf(stepIndex + 1, recipe.preparationSteps.length) }}</p>
                        <p class="text-3xl leading-snug sm:text-4xl lg:text-5xl lg:leading-tight">{{ step?.description }}</p>
                    </div>
                </div>
            </div>
            <progress class="h-1.5 w-full appearance-none bg-line [&::-moz-progress-bar]:bg-accent [&::-webkit-progress-bar]:bg-line [&::-webkit-progress-value]:bg-accent"
                      :value="stepIndex + 1" :max="recipe.preparationSteps.length" :aria-label="messages.cooking.progress"></progress>
            <footer class="grid grid-cols-2 gap-3 p-3 sm:p-4">
                <button type="button" class="button min-h-16 text-lg" :disabled="stepIndex === 0" @click="goToStep(stepIndex - 1)">
                    <AppIcon name="back"/> {{ messages.cooking.previous }}
                </button>
                <button v-if="isLastStep" type="button" class="button button-primary min-h-16 text-lg" @click="emit('close')">{{ messages.cooking.done }}</button>
                <button v-else type="button" class="button button-primary min-h-16 text-lg" @click="goToStep(stepIndex + 1)">
                    {{ messages.cooking.next }} <AppIcon name="next"/>
                </button>
            </footer>
        </div>
    </dialog>
</template>

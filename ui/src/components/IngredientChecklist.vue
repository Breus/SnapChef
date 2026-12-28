<script setup lang="ts">
import type Ingredient from "../models/domain/Ingredient.ts";

defineProps<{ingredients: Ingredient[]}>();
/** The positions of the ingredients that are ticked off. */
const checked = defineModel<number[]>({required: true});
</script>

<template>
    <ul class="wrap-anywhere">
        <li v-for="(ingredient, index) in ingredients" :key="index" class="border-b border-line last:border-0">
            <label class="flex min-h-11 cursor-pointer items-start gap-3 py-2.5 has-checked:text-muted has-checked:line-through">
                <input v-model="checked" type="checkbox" :value="index" class="mt-0.5 h-5 w-5 shrink-0 accent-accent"/>
                <span>{{ ingredient.description }}</span>
            </label>
        </li>
    </ul>
</template>

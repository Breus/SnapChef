<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {computed} from "vue";
import {cravingGroups, satisfies} from "../recipes/cravings.ts";
import {useRecipes} from "../recipes/useRecipes.ts";

const {language, messages} = useLanguage();
const {recipes, cravingId} = useRecipes();

/** Only ingredients that lead to a recipe. */
const groups = computed(() =>
    cravingGroups
        .map(({id, cravings}) => ({
            id,
            cravings: cravings.filter((craving) => recipes.value.some((recipe) => satisfies(recipe, craving))),
        }))
        .filter(({cravings}) => cravings.length > 0),
);
</script>

<template>
    <select v-model="cravingId" class="field w-30 sm:w-40" :aria-label="messages.list.withIngredient">
        <option value="">{{ messages.list.craving }}</option>
        <optgroup v-for="group in groups" :key="group.id" :label="messages.cravingGroups[group.id]">
            <option v-for="craving in group.cravings" :key="craving.id" :value="craving.id">{{ craving.labels[language] }}</option>
        </optgroup>
    </select>
</template>

<script setup lang="ts">
import {computed} from "vue";
import {useLanguage} from "../i18n/useLanguage.ts";
import {groupRecipes} from "../recipes/groupRecipes.ts";
import {useRecipes} from "../recipes/useRecipes.ts";
import IngredientSelect from "./IngredientSelect.vue";
import ListMessage from "./ListMessage.vue";
import SearchField from "./SearchField.vue";

const {messages} = useLanguage();
const {visibleRecipes, filter, sorting} = useRecipes();
const groups = computed(() => groupRecipes(visibleRecipes.value, sorting.value, messages.value));
</script>

<template>
    <div class="mx-auto max-w-5xl px-3 pt-4 pb-8 sm:px-6 lg:pt-8">
        <!-- The menu does not show this page on phones. -->
        <h1 :class="filter === 'MY' ? 'mb-3 px-1 text-2xl font-bold sm:sr-only' : 'sr-only'">{{ messages.list.titles[filter] }}</h1>
        <div class="flex gap-2">
            <SearchField class="min-w-0 flex-1"/>
            <IngredientSelect/>
        </div>
        <fieldset class="mt-2 mb-6 flex rounded-card bg-line p-1 sm:w-fit" :aria-label="messages.list.sortBy">
            <button v-for="(label, name) in messages.list.sortings" :key="name" type="button" :aria-pressed="sorting === name"
                    class="min-h-11 flex-1 rounded-lg px-3 whitespace-nowrap text-muted sm:px-6 hover:text-ink aria-pressed:bg-surface aria-pressed:font-semibold aria-pressed:text-ink"
                    @click="sorting = name">
                {{ label }}
            </button>
        </fieldset>
        <div v-if="groups.length" :class="{'gap-4 md:columns-2': sorting !== 'title'}">
            <section v-for="[heading, recipes] in groups" :key="heading" class="mb-5 break-inside-avoid-column">
                <h2 v-if="heading" class="mb-1.5 px-1 font-semibold text-muted">{{ heading }}</h2>
                <ul class="panel overflow-hidden" :class="{'gap-0 [column-rule:1px_solid_var(--line)] md:columns-2': !heading}">
                    <li v-for="recipe in recipes" :key="recipe.id" class="break-inside-avoid border-b border-line last:border-0">
                        <router-link :to="`/recipe/${recipe.id}`" class="flex min-h-14 items-center gap-4 px-4 py-3 -outline-offset-3 hover:bg-soft">
                            <span class="min-w-0 flex-1 font-semibold wrap-anywhere">{{ recipe.title }}</span>
                            <span class="shrink-0 text-sm text-muted">{{ messages.longestTimes[recipe.preparationTime] }}</span>
                        </router-link>
                    </li>
                </ul>
            </section>
        </div>
        <ListMessage v-else/>
    </div>
</template>

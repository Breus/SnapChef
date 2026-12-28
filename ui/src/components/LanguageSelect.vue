<script setup lang="ts">
import {type Language, languageNames, useLanguage} from "../i18n/useLanguage.ts";

defineProps<{disabled?: boolean}>();
const emit = defineEmits<{choose: [language: Language]}>();
const {language, messages} = useLanguage();
</script>

<template>
    <fieldset class="flex rounded-card bg-line p-1" :aria-label="messages.language" :disabled="disabled">
        <button v-for="(name, option) in languageNames" :key="option" type="button" :aria-pressed="language === option" :lang="option.toLowerCase()"
                class="min-h-11 flex-1 rounded-lg px-4 text-muted hover:text-ink aria-pressed:bg-surface aria-pressed:font-semibold aria-pressed:text-ink"
                @click="emit('choose', option)">
            {{ name }}
        </button>
    </fieldset>
</template>

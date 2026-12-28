<script setup lang="ts">
import {ref, useTemplateRef} from "vue";
import {useLanguage} from "../i18n/useLanguage.ts";

const {next} = defineProps<{
    id: string;
    label: string;
    autocomplete: "current-password" | "new-password";
    hint?: string;
    /** Where Enter leads to. Without it, Enter submits the form. */
    next?: () => void;
}>();
const password = defineModel<string>({required: true});

const {messages} = useLanguage();
const input = useTemplateRef("input");
const isShown = ref(false);

const goToNext = (event: KeyboardEvent) => {
    if (!next) return;
    event.preventDefault();
    next();
};

defineExpose({focus: () => input.value?.focus()});
</script>

<template>
    <div>
        <label :for="id" class="label">{{ label }}</label>
        <div class="relative">
            <input :id="id" ref="input" v-model="password" :type="isShown ? 'text' : 'password'" :autocomplete="autocomplete"
                   autocapitalize="none" autocorrect="off" spellcheck="false" :enterkeyhint="next ? 'next' : 'go'" class="field pr-24"
                   :aria-describedby="hint && `${id}-hint`" @keydown.enter="goToNext"/>
            <button type="button" class="absolute inset-y-0 right-0 min-w-20 px-3 font-semibold text-accent" :aria-controls="id"
                    @mousedown.prevent @click="isShown = !isShown">
                {{ isShown ? messages.hidePassword : messages.showPassword }}
            </button>
        </div>
        <p v-if="hint" :id="`${id}-hint`" class="mt-1 text-sm text-muted">{{ hint }}</p>
    </div>
</template>

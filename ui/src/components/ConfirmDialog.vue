<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {onMounted, useTemplateRef} from "vue";

const {messages} = useLanguage();
defineProps<{title: string; message: string; confirmLabel: string; error?: string | null; busy?: boolean}>();
const emit = defineEmits<{confirm: []; cancel: []}>();

const dialog = useTemplateRef("dialog");
onMounted(() => dialog.value?.showModal());
</script>

<template>
    <dialog ref="dialog" class="m-auto rounded-card bg-surface w-[calc(100%-2rem)] max-w-sm p-6 text-ink" aria-labelledby="confirm-title"
            @cancel.prevent="emit('cancel')">
        <h2 id="confirm-title" class="mb-2 text-xl font-bold">{{ title }}</h2>
        <p class="mb-6 text-muted">{{ message }}</p>
        <p v-if="error" role="alert" class="alert-error mb-4">{{ error }}</p>
        <div class="flex justify-end gap-3">
            <button type="button" class="button" autofocus @click="emit('cancel')">{{ messages.cancel }}</button>
            <button type="button" class="button button-danger" :disabled="busy" @click="emit('confirm')">{{ confirmLabel }}</button>
        </div>
    </dialog>
</template>

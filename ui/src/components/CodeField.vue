<script setup lang="ts">
import {useTemplateRef, watch} from "vue";
import {useLanguage} from "../i18n/useLanguage.ts";

defineProps<{ id: string }>();
const code = defineModel<string>({required: true});
/** Emitted when all digits of the code are typed. */
const emit = defineEmits<{ complete: [] }>();

const {messages} = useLanguage();
const input = useTemplateRef("input");

watch(code, (typedCode) => {
    if (/^\d{6}$/.test(typedCode.trim())) emit("complete");
});

defineExpose({focus: () => input.value?.focus()});
</script>

<template>
    <div>
        <label :for="id" class="label">{{ messages.code }}</label>
        <input :id="id" ref="input" v-model="code" type="text" inputmode="numeric" autocomplete="one-time-code"
               pattern="\s*[0-9]{6}\s*" :title="messages.codeFormat" required
               class="field text-center text-2xl tracking-[0.4em]"/>
    </div>
</template>

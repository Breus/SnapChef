<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import {useInstall} from "../install/useInstall.ts";
import AppIcon from "./AppIcon.vue";

const {messages} = useLanguage();
const {installMethod, install} = useInstall();

const rowClass = "flex min-h-16 w-full items-center gap-4 px-4 text-left text-lg font-semibold -outline-offset-3 hover:bg-soft";
</script>

<template>
    <div v-if="installMethod" class="panel overflow-hidden">
        <button v-if="installMethod === 'prompt'" type="button" :class="rowClass" @click="install">
            <AppIcon name="download" class="text-accent"/>{{ messages.install.title }}
        </button>
        <details v-else>
            <summary :class="rowClass"><AppIcon name="download" class="text-accent"/>{{ messages.install.title }}</summary>
            <ol class="list-decimal space-y-2 pr-4 pb-4 pl-14">
                <li v-for="step in messages.install.steps[installMethod]" :key="step">{{ step }}</li>
            </ol>
        </details>
    </div>
</template>

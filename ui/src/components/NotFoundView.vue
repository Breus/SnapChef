<script setup lang="ts">
import {useLanguage} from "../i18n/useLanguage.ts";
import MessagePage from "./MessagePage.vue";

const {messages} = useLanguage();
</script>

<template>
    <MessagePage :title="messages.notFound.title" :message="messages.notFound.message"/>
</template>

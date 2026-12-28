<script setup lang="ts">
import {computed, nextTick, onMounted, onUnmounted, ref, useTemplateRef, watch} from "vue";
import {VueDraggableNext} from "vue-draggable-next";
import type {Messages} from "../i18n/en.ts";
import {useLanguage} from "../i18n/useLanguage.ts";
import {createRow, type EditableRow, isBlank, splitPastedList} from "./editableRows.ts";

const {messages} = useLanguage();
const {itemMessages, numbered = false} = defineProps<{
    itemMessages: Messages["stepItems"];
    firstPlaceholder: string;
    numbered?: boolean;
    errorId?: string;
}>();
const rows = defineModel<EditableRow[]>({required: true});
const emit = defineEmits<{
    /** Enter was pressed in the empty last row. */
    finished: [];
}>();

const container = useTemplateRef<HTMLElement>("container");
/** The last row is always the empty one in which the next item can be typed. */
const isLast = (index: number) => index === rows.value.length - 1;
const canReorder = computed(() => rows.value.filter((row) => !isBlank(row)).length > 1);
const removed = ref<{row: EditableRow; index: number} | null>(null);

const findInRow = <T extends HTMLElement>(row: EditableRow, selector: string) =>
    container.value?.querySelector<T>(`[data-row-id="${row.id}"] ${selector}`);

const focusRow = async (row: EditableRow | undefined, caret?: number) => {
    await nextTick();
    const textarea = row && findInRow<HTMLTextAreaElement>(row, "textarea");
    if (!textarea) return;
    textarea.focus();
    const position = caret ?? textarea.value.length;
    textarea.setSelectionRange(position, position);
    textarea.scrollIntoView({block: "nearest"});
};

const fitHeights = () => {
    for (const textarea of container.value?.querySelectorAll("textarea") ?? []) {
        textarea.style.height = "auto";
        textarea.style.height = `${textarea.scrollHeight + 2}px`;
    }
};

const breakRow = (index: number, textBefore: string, textAfter: string) => {
    const row = rows.value[index];
    const nextRow = rows.value[index + 1];
    if (!row) return;
    row.text = textBefore;
    if (!textAfter.trim() && (!textBefore.trim() || (nextRow && isBlank(nextRow)))) {
        if (nextRow) {
            focusRow(nextRow);
        } else {
            emit("finished");
        }
        return;
    }
    const newRow = createRow(textAfter.trimStart());
    rows.value.splice(index + 1, 0, newRow);
    focusRow(newRow, 0);
};

const onInput = (index: number, event: Event) => {
    const textarea = event.target as HTMLTextAreaElement;
    const row = rows.value[index];
    if (!row) return;
    const {inputType} = event as InputEvent;
    if (inputType === "insertLineBreak" || inputType === "insertParagraph") {
        const caret = textarea.selectionStart;
        const textBefore = textarea.value.slice(0, caret - 1);
        const textAfter = textarea.value.slice(caret);
        textarea.value = textBefore;
        breakRow(index, textBefore, textAfter);
    } else {
        row.text = textarea.value;
    }
};

const onPaste = (index: number, event: ClipboardEvent) => {
    const pastedText = event.clipboardData?.getData("text/plain") ?? "";
    const row = rows.value[index];
    if (!row || !/[\r\n]/.test(pastedText.trim())) return;
    event.preventDefault();
    const textarea = event.target as HTMLTextAreaElement;
    const [firstItem = "", ...otherItems] = splitPastedList(pastedText);
    const textAfter = row.text.slice(textarea.selectionEnd);
    row.text = row.text.slice(0, textarea.selectionStart) + firstItem;
    const newRows = otherItems.map((item) => createRow(item));
    const lastRow = newRows.at(-1) ?? row;
    lastRow.text += textAfter;
    rows.value.splice(index + 1, 0, ...newRows);
    focusRow(lastRow);
};

const onBackspace = (index: number, event: KeyboardEvent) => {
    const {selectionStart, selectionEnd} = event.target as HTMLTextAreaElement;
    const row = rows.value[index];
    const previousRow = rows.value[index - 1];
    if (!row || !previousRow || selectionStart !== 0 || selectionEnd !== 0) return;
    event.preventDefault();
    const caret = previousRow.text.length;
    previousRow.text += row.text;
    if (index < rows.value.length - 1) {
        rows.value.splice(index, 1);
    }
    focusRow(previousRow, caret);
};

const removeRow = (index: number) => {
    const [row] = rows.value.splice(index, 1);
    removed.value = row && !isBlank(row) ? {row, index} : null;
};

const undoRemove = () => {
    if (!removed.value) return;
    const {row, index} = removed.value;
    rows.value.splice(index, 0, row);
    removed.value = null;
    focusRow(row);
};

const moveRow = (index: number, offset: -1 | 1) => {
    const row = rows.value[index];
    const target = rows.value[index + offset];
    if (!row || !target || isLast(index) || isLast(index + offset)) return;
    rows.value.splice(index, 1);
    rows.value.splice(index + offset, 0, row);
};

const moveWithHandle = async (index: number, offset: -1 | 1) => {
    const row = rows.value[index];
    moveRow(index, offset);
    await nextTick();
    if (row) findInRow(row, "[data-drag-handle]")?.focus();
};

/** Moves the row when Alt is pressed, and otherwise the cursor to the row above or below once it is at the edge of the text. */
const onArrow = (index: number, offset: -1 | 1, event: KeyboardEvent) => {
    const textarea = event.target as HTMLTextAreaElement;
    const row = rows.value[index];
    if (event.altKey) {
        event.preventDefault();
        moveRow(index, offset);
        focusRow(row, textarea.selectionStart);
        return;
    }
    const edge = offset === -1 ? 0 : textarea.value.length;
    const nextRow = rows.value[index + offset];
    if (event.shiftKey || !nextRow || textarea.selectionStart !== edge || textarea.selectionEnd !== edge) return;
    event.preventDefault();
    focusRow(nextRow, offset === -1 ? undefined : 0);
};

watch(
    rows,
    async (currentRows) => {
        const lastRow = currentRows.at(-1);
        if (!lastRow || !isBlank(lastRow)) {
            currentRows.push(createRow());
        }
        await nextTick();
        fitHeights();
    },
    {deep: true},
);

onMounted(() => {
    fitHeights();
    window.addEventListener("resize", fitHeights);
});
onUnmounted(() => window.removeEventListener("resize", fitHeights));

defineExpose({
    focusFirst: () => focusRow(rows.value[0]),
    focusLast: () => focusRow(rows.value.at(-1)),
});
</script>

<template>
    <div ref="container">
        <VueDraggableNext v-model="rows" handle="[data-drag-handle]" draggable=".is-movable" :animation="150" :force-fallback="true"
                          ghost-class="opacity-40">
            <div v-for="(row, index) in rows" :key="row.id" :data-row-id="row.id"
                 class="mb-2 flex items-start" :class="{'is-movable': !isLast(index)}">
                <div class="shrink-0 overflow-hidden transition-[width,margin,opacity] duration-200 ease-out motion-reduce:transition-none"
                     :class="canReorder ? '-ml-3 w-11' : 'w-0 opacity-0'" :inert="!canReorder" @transitionend="fitHeights">
                    <button v-if="!isLast(index)" type="button" tabindex="-1" data-drag-handle
                            :aria-label="itemMessages.move(index + 1)" :title="messages.form.moveHint"
                            class="flex h-11 w-11 cursor-grab touch-none items-center justify-center rounded-md text-muted hover:text-ink active:cursor-grabbing"
                            @keydown.up.prevent="moveWithHandle(index, -1)" @keydown.down.prevent="moveWithHandle(index, 1)">
                        <svg class="h-5 w-5" fill="currentColor" viewBox="0 0 20 20" aria-hidden="true">
                            <path d="M7 3a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3ZM7 8.5a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3ZM7 14a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Z"/>
                        </svg>
                        <span v-if="numbered" class="w-5 text-sm font-semibold text-accent">{{ index + 1 }}</span>
                    </button>
                </div>
                <div class="relative min-w-0 flex-1">
                    <textarea :value="row.text" rows="1" enterkeyhint="next"
                              :aria-label="itemMessages.item(index + 1)" :aria-describedby="errorId"
                              :placeholder="index === 0 ? firstPlaceholder : itemMessages.next"
                              class="field scroll-mb-28 resize-none overflow-hidden" :class="{'pr-11': !isLast(index)}"
                              @input="onInput(index, $event)" @paste="onPaste(index, $event)"
                              @keydown.backspace="onBackspace(index, $event)"
                              @keydown.up="onArrow(index, -1, $event)" @keydown.down="onArrow(index, 1, $event)"></textarea>
                    <button v-if="!isLast(index)" type="button" tabindex="-1" :aria-label="itemMessages.remove(index + 1)"
                            class="absolute top-0 right-0 flex h-11 w-11 items-center justify-center rounded-md text-muted hover:text-red-700"
                            @click="removeRow(index)">
                        <svg class="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-width="2" d="M6 6l12 12M18 6L6 18"/>
                        </svg>
                    </button>
                </div>
            </div>
        </VueDraggableNext>
        <div aria-live="polite">
            <div v-if="removed" class="flex items-center justify-between rounded-card bg-soft pl-3 text-sm text-ink">
                <span class="min-w-0 truncate">{{ messages.form.removed(removed.row.text) }}</span>
                <button type="button" class="h-11 shrink-0 cursor-pointer px-4 font-semibold text-accent" @click="undoRemove">
                    {{ messages.form.undo }}
                </button>
            </div>
        </div>
    </div>
</template>

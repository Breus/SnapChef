<script setup lang="ts">
import {computed, nextTick, onMounted, onUnmounted, ref, useTemplateRef, watch} from "vue";
import {VueDraggableNext} from "vue-draggable-next";
import {createRow, type EditableRow, isBlank, splitPastedList} from "./editableRows.ts";

const {itemName, numbered = false} = defineProps<{
    itemName: string;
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
const canReorder = computed(() => rows.value.filter((row) => !isBlank(row)).length > 1);
const removed = ref<{row: EditableRow; index: number} | null>(null);

const findInRow = <T extends HTMLElement>(row: EditableRow, selector: string) =>
    container.value?.querySelector<T>(`[data-row-id="${row.id}"] ${selector}`);

const focusRow = async (row: EditableRow | undefined, caret: "start" | "end" = "end") => {
    await nextTick();
    const textarea = row && findInRow<HTMLTextAreaElement>(row, "textarea");
    if (!textarea) return;
    textarea.focus();
    const position = caret === "start" ? 0 : textarea.value.length;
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
    focusRow(newRow, "start");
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
    const row = rows.value[index];
    const previousRow = rows.value[index - 1];
    if (!row || row.text || !previousRow) return;
    event.preventDefault();
    if (index < rows.value.length - 1) {
        rows.value.splice(index, 1);
    }
    focusRow(previousRow);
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

const moveRow = async (index: number, offset: -1 | 1) => {
    const row = rows.value[index];
    const target = rows.value[index + offset];
    if (!row || !target || isBlank(target)) return;
    rows.value.splice(index, 1);
    rows.value.splice(index + offset, 0, row);
    await nextTick();
    findInRow(row, "[data-drag-handle]")?.focus();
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
        <VueDraggableNext v-model="rows" handle="[data-drag-handle]" draggable=".is-filled" :animation="150" :force-fallback="true"
                          ghost-class="opacity-40">
            <div v-for="(row, index) in rows" :key="row.id" :data-row-id="row.id"
                 class="mb-2 flex items-start" :class="{'is-filled': !isBlank(row)}">
                <div class="flex shrink-0 overflow-hidden transition-[width,opacity] duration-200 ease-out motion-reduce:transition-none"
                     :class="canReorder ? [numbered ? 'w-16' : 'w-9', 'opacity-100'] : 'w-0 opacity-0'"
                     :inert="!canReorder" @transitionend="fitHeights">
                    <button v-if="!isBlank(row)" type="button" data-drag-handle
                            :aria-label="`Move ${itemName} ${index + 1}`" title="Drag to move, or use the arrow keys"
                            class="flex h-11 w-9 shrink-0 cursor-grab touch-none items-center justify-center rounded-md text-gray-400 hover:text-gray-700 active:cursor-grabbing"
                            @keydown.up.prevent="moveRow(index, -1)" @keydown.down.prevent="moveRow(index, 1)">
                        <svg class="h-5 w-5" fill="currentColor" viewBox="0 0 20 20" aria-hidden="true">
                            <path d="M7 3a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3ZM7 8.5a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3ZM7 14a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Zm6 0a1.5 1.5 0 1 1 0 3 1.5 1.5 0 0 1 0-3Z"/>
                        </svg>
                    </button>
                    <span v-else class="flex h-11 w-9 shrink-0 items-center justify-center text-xl text-gray-400"
                          aria-hidden="true">+</span>
                    <span v-if="numbered" class="mr-2 flex h-11 w-5 shrink-0 items-center justify-center text-sm font-semibold"
                          :class="isBlank(row) ? 'text-gray-400' : 'text-green-700'" aria-hidden="true">{{ index + 1 }}</span>
                </div>
                <div class="relative min-w-0 flex-1">
                    <textarea :value="row.text" rows="1" enterkeyhint="next"
                              :aria-label="`${itemName} ${index + 1}`" :aria-describedby="errorId"
                              :placeholder="index === 0 ? firstPlaceholder : `Next ${itemName}`"
                              class="block min-h-11 w-full scroll-mb-28 resize-none overflow-hidden rounded-lg border border-gray-300 bg-gray-50 py-2.5 pl-3 pr-11 text-base text-gray-900 placeholder:text-gray-500 focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600"
                              @input="onInput(index, $event)" @paste="onPaste(index, $event)"
                              @keydown.backspace="onBackspace(index, $event)"></textarea>
                    <button v-if="index < rows.length - 1" type="button" :aria-label="`Remove ${itemName} ${index + 1}`"
                            class="absolute top-0 right-0 flex h-11 w-11 cursor-pointer items-center justify-center rounded-md text-gray-400 hover:text-red-600"
                            @click="removeRow(index)">
                        <svg class="h-5 w-5" fill="none" stroke="currentColor" viewBox="0 0 24 24" aria-hidden="true">
                            <path stroke-linecap="round" stroke-width="2" d="M6 6l12 12M18 6L6 18"/>
                        </svg>
                    </button>
                </div>
            </div>
        </VueDraggableNext>
        <div aria-live="polite">
            <div v-if="removed" class="flex items-center justify-between rounded-lg bg-gray-100 pl-3 text-sm text-gray-700">
                <span class="min-w-0 truncate">Removed “{{ removed.row.text }}”</span>
                <button type="button" class="h-11 shrink-0 cursor-pointer px-4 font-semibold text-green-700" @click="undoRemove">
                    Undo
                </button>
            </div>
        </div>
    </div>
</template>

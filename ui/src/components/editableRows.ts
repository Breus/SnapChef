export interface EditableRow {
    id: number;
    text: string;
}

let nextRowId = 0;

export function createRow(text = ""): EditableRow {
    return { id: nextRowId++, text };
}

/** Returns a row for each text, followed by the empty row in which the next one can be typed. */
export function createRows(texts: string[]): EditableRow[] {
    return [...texts.map((text) => createRow(text)), createRow()];
}

export function isBlank(row: EditableRow): boolean {
    return !row.text.trim();
}

/** Returns the trimmed texts of the rows that are filled in. */
export function filledTexts(rows: EditableRow[]): string[] {
    return rows.filter((row) => !isBlank(row)).map((row) => row.text.trim());
}

/** Splits a pasted list into its items, without blank lines, bullets and numbering ("1. " or "1) "). */
export function splitPastedList(pastedText: string): string[] {
    return pastedText
        .split(/\r?\n/)
        .map((line) => line.replace(/^\s*(?:[-*•▢☐]\s*|\d+[.)]\s+)/, "").trim())
        .filter((line) => line);
}

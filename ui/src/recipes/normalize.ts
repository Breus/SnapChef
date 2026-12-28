/** Removes accents and case, so that "creme" finds "Crème". */
export function normalize(text: string): string {
    return text
        .normalize("NFD")
        .replace(/\p{Diacritic}/gu, "")
        .toLowerCase();
}

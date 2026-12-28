import type { Language } from "../../i18n/useLanguage.ts";

export default interface UserAccount {
    id: number;
    username: string;
    email: string;
    language: Language;
}
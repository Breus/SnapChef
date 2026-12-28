import type { Language } from "../i18n/useLanguage.ts";

export default interface RegistrationRequest {
    username: string;
    emailAddress: string;
    password: string;
    language: Language;
}

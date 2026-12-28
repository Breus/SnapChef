import { useLanguage } from "../i18n/useLanguage.ts";

/** Returns what is wrong with a password that a user chooses, or null if it can be used. */
export function findPasswordProblem(password: string): string | null {
    const texts = useLanguage().messages.value.register;
    if (!password) return texts.passwordRequired;
    if (password.length < 8) return texts.passwordTooShort;
    if (password.length > 200) return texts.passwordTooLong;
    if (!/[A-Z]/.test(password)) return texts.uppercaseMissing;
    if (!/[a-z]/.test(password)) return texts.lowercaseMissing;
    return null;
}

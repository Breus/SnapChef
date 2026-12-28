import {useLanguage} from "../i18n/useLanguage.ts";
import type {ConstraintViolationResponseBody} from "../models/dto/ConstraintViolationResponseBody.ts";
import type {ErrorResponseBody} from "../models/dto/ErrorResponseBody.ts";
import {HttpError} from "./httpClient.ts";

const {language, messages} = useLanguage();

function isErrorResponse(obj: unknown): obj is ErrorResponseBody {
    if (typeof obj !== "object" || obj === null) return false;
    const o = obj as Record<string, unknown>;
    return typeof o.title === "string" && typeof o.detail === "string" && typeof o.status === "number";
}

function isConstraintViolationResponse(obj: unknown): obj is ConstraintViolationResponseBody {
    return typeof obj === "object" && obj !== null && Array.isArray((obj as Record<string, unknown>).violations);
}

function describeViolations(response: ConstraintViolationResponseBody): string {
    const fieldLabels: Record<string, string> = {
        username: messages.value.register.username,
        emailAddress: messages.value.email,
        newEmail: messages.value.email,
        password: messages.value.password,
        newPassword: messages.value.profile.newPassword,
        code: messages.value.code,
    };
    return response.violations
        .map(({field}) => {
            const fieldName = field.split(".").pop() ?? field;
            return messages.value.errors.invalidField(fieldLabels[fieldName] ?? fieldName);
        })
        .join(" ");
}

function describeErrorResponse({title, detail}: ErrorResponseBody): string {
    if (language.value === "EN") return detail || title;
    return messages.value.backendErrors[detail] ?? messages.value.errors.unexpected;
}

/** Returns a message for the user that explains why a request or form submission failed. */
export function describeError(error: unknown): string {
    if (error instanceof HttpError && isErrorResponse(error.data)) {
        return describeErrorResponse(error.data);
    }
    if (error instanceof HttpError && isConstraintViolationResponse(error.data)) {
        return describeViolations(error.data);
    }
    return error instanceof Error ? error.message : messages.value.errors.unexpected;
}

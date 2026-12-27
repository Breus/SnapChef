import type {ConstraintViolationResponseBody} from "../models/dto/ConstraintViolationResponseBody.ts";
import type {ErrorResponseBody} from "../models/dto/ErrorResponseBody.ts";
import {HttpError} from "./httpClient.ts";

const fieldLabels: Record<string, string> = {
    username: "Username",
    emailAddress: "E-mail",
    newEmail: "E-mail",
    password: "Password",
    code: "Code",
};

function isErrorResponse(obj: unknown): obj is ErrorResponseBody {
    if (typeof obj !== "object" || obj === null) return false;
    const o = obj as Record<string, unknown>;
    return typeof o.title === "string" && typeof o.detail === "string" && typeof o.status === "number";
}

function isConstraintViolationResponse(obj: unknown): obj is ConstraintViolationResponseBody {
    return typeof obj === "object" && obj !== null && Array.isArray((obj as Record<string, unknown>).violations);
}

function describeViolations(response: ConstraintViolationResponseBody): string {
    return response.violations
        .map(({field, message}) => {
            const fieldName = field.split(".").pop() ?? field;
            return `${fieldLabels[fieldName] ?? fieldName}: ${message}.`;
        })
        .join(" ");
}

/** Returns a message for the user that explains why a request or form submission failed. */
export function describeError(error: unknown): string {
    if (error instanceof HttpError && isErrorResponse(error.data)) {
        return error.data.detail ? `${error.data.title} ${error.data.detail}` : error.data.title;
    }
    if (error instanceof HttpError && isConstraintViolationResponse(error.data)) {
        return describeViolations(error.data);
    }
    return error instanceof Error ? error.message : "An unexpected error occurred.";
}

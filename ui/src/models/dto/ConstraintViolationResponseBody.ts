export interface ConstraintViolationResponseBody {
    title: string;
    status: number;
    violations: {
        /** Path to the rejected value, e.g. "register.registrationRequest.username". */
        field: string;
        message: string;
    }[];
}

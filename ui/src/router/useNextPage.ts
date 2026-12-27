import { useRoute, useRouter } from "vue-router";

/** Returns a function that opens the page the visitor had to log in for, or the recipe list if there is none. */
export function useNextPage() {
    const router = useRouter();
    const route = useRoute();
    return () => router.replace(typeof route.query.next === "string" ? route.query.next : "/");
}

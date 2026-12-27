import { createRouter, createWebHistory } from "vue-router";
import { useAuth } from "../auth/useAuth.ts";
import CreateRecipe from "../components/CreateRecipe.vue";
import Login from "../components/LoginView.vue";
import Register from "../components/RegisterView.vue";
import RecipeSummaryList from "../components/RecipeSummaryList.vue";
import RecipeView from "../components/RecipeView.vue";
import ProfileView from "../components/ProfileView.vue";
import NotFoundView from "../components/NotFoundView.vue";
import { getLastListPosition, rememberListPosition, waitUntilListIsShown } from "./recipeListPosition.ts";

const routes = [
    {
        component: RecipeSummaryList,
        name: "RecipeList",
        path: "/",
    },
    {
        component: RecipeView,
        name: "RecipeView",
        path: "/recipe/:id(\\d+)",
        props: true,
    },
    {
        component: CreateRecipe,
        name: "CreateRecipe",
        path: "/recipe/create",
        meta: { requiresLogin: true },
    },
    {
        component: CreateRecipe,
        name: "EditRecipe",
        path: "/recipe/:id(\\d+)/edit",
        meta: { requiresLogin: true },
    },
    {
        component: Login,
        name: "Login",
        path: "/login",
    },
    {
        component: Register,
        name: "Register",
        path: "/register",
    },
    {
        component: ProfileView,
        name: "Profile",
        path: "/profile",
    },
    {
        component: NotFoundView,
        name: "NotFound",
        path: "/:path(.*)*",
    },
];

const router = createRouter({
    history: createWebHistory(),
    routes,
    async scrollBehavior(to, from, savedPosition) {
        const position = savedPosition ?? (to.name === "RecipeList" && from.name === "RecipeView" ? getLastListPosition() : { top: 0 });
        if (to.name === "RecipeList") {
            await waitUntilListIsShown();
        }
        return router.currentRoute.value.fullPath === to.fullPath ? position : false;
    },
});

router.beforeEach((to, from) => {
    if (from.name === "RecipeList") {
        rememberListPosition();
    }
    if (to.meta.requiresLogin && !useAuth().isLoggedIn()) {
        return { path: "/login", query: { next: to.fullPath } };
    }
});

export default router;

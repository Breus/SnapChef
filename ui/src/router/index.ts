import { createRouter, createWebHistory } from "vue-router";
import { useAuth } from "../auth/useAuth.ts";
import CreateRecipe from "../components/CreateRecipe.vue";
import Login from "../components/LoginView.vue";
import Register from "../components/RegisterView.vue";
import RecipeSummaryList from "../components/RecipeSummaryList.vue";
import RecipeView from "../components/RecipeView.vue";
import ProfileView from "../components/ProfileView.vue";

const routes = [
    {
        component: RecipeSummaryList,
        name: "RecipeList",
        path: "/",
    },
    {
        component: RecipeView,
        name: "RecipeView",
        path: "/recipe/:id",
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
        path: "/recipe/:id/edit",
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
];

const router = createRouter({
    history: createWebHistory(),
    routes,
});

router.beforeEach((to) => {
    if (to.meta.requiresLogin && !useAuth().isLoggedIn()) {
        return { path: "/login", query: { next: to.fullPath } };
    }
});

export default router;

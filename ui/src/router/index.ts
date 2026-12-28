import { createRouter, createWebHistory } from "vue-router";
import { useAuth } from "../auth/useAuth.ts";
import CreateRecipe from "../components/CreateRecipe.vue";
import Login from "../components/LoginView.vue";
import ForgotPasswordView from "../components/ForgotPasswordView.vue";
import Register from "../components/RegisterView.vue";
import RecipeListView from "../components/RecipeListView.vue";
import RecipeView from "../components/RecipeView.vue";
import ProfileView from "../components/ProfileView.vue";
import ShoppingListView from "../components/ShoppingListView.vue";
import UsersView from "../components/UsersView.vue";
import MoreView from "../components/MoreView.vue";
import NotFoundView from "../components/NotFoundView.vue";
import { recipesShown } from "../recipes/useRecipes.ts";
import { getLastListPosition, rememberListPosition } from "./recipeListPosition.ts";

const routes = [
    {
        component: RecipeListView,
        name: "RecipeList",
        path: "/",
    },
    {
        component: RecipeView,
        name: "RecipeView",
        path: "/recipe/:id(\\d+)",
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
        component: ShoppingListView,
        name: "ShoppingList",
        path: "/shopping-list",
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
        component: ForgotPasswordView,
        name: "ForgotPassword",
        path: "/forgot-password",
    },
    {
        component: MoreView,
        name: "More",
        path: "/more",
    },
    {
        component: ProfileView,
        name: "Profile",
        path: "/profile",
        meta: { requiresLogin: true },
    },
    {
        component: UsersView,
        name: "Users",
        path: "/users",
        meta: { requiresLogin: true },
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
        if (to.path === from.path) {
            return savedPosition ?? false;
        }
        const position = savedPosition ?? (to.name === "RecipeList" && from.name === "RecipeView" ? getLastListPosition() : { top: 0 });
        if (to.name === "RecipeList") {
            await recipesShown();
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

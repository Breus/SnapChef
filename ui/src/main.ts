import { createApp } from "vue";
import "./style.css";
import App from "./App.vue";
import { keepUpToDate } from "./offline/updates.ts";
import router from "./router";

// The development server has no built files to keep.
if (import.meta.env.PROD) keepUpToDate(router);

createApp(App).use(router).mount("#app");

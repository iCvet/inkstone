import { createPinia } from 'pinia'
import { createApp } from 'vue'
import { createWebHistory } from 'vue-router'
import 'element-plus/theme-chalk/base.css'
import App from './App.vue'
import { createAppRouter } from './router'
import './styles/base.css'

createApp(App)
  .use(createPinia())
  .use(createAppRouter(createWebHistory(import.meta.env.BASE_URL)))
  .mount('#app')

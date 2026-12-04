import { createRouter, type RouteRecordRaw, type RouterHistory } from 'vue-router'

// 路由级代码分割：页面组件一律按需加载
export const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../pages/home/HomePage.vue'),
    meta: { pageId: 'PG-001' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../pages/not-found/NotFoundPage.vue'),
  },
]

export function createAppRouter(history: RouterHistory) {
  return createRouter({ history, routes })
}

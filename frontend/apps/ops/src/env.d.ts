/// <reference types="vite/client" />

import 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    /** 交互说明中的页面编号（coding-standards 第 2 节） */
    pageId?: string
  }
}

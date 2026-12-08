import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vitest/config'

/** 开发代理目标；可用环境变量 INKSTONE_DEV_PROXY_TARGET 覆盖（architecture.md 8.1）。 */
const DEFAULT_PROXY_TARGET = 'http://localhost:8080'

export interface AppConfigOptions {
  /** 开发服务器端口：buyer 5173、merchant 5174、ops 5175 */
  port: number
  /** 部署基路径：buyer `/`、merchant `/merchant/`、ops `/ops/`（architecture.md 第 4 节） */
  base: string
  /** 测试时需要经 Vite 转换的依赖（如 Element Plus 按需引入的样式文件） */
  inlineDeps?: string[]
}

/** 三个应用共用的 Vite / Vitest 配置。 */
export function createAppConfig({ port, base, inlineDeps = [] }: AppConfigOptions) {
  const target = process.env.INKSTONE_DEV_PROXY_TARGET || DEFAULT_PROXY_TARGET
  return defineConfig({
    base,
    plugins: [vue()],
    server: {
      port,
      strictPort: true,
      // 同源三端：接口与文件经开发代理转发到后端（architecture.md 8.1）。WebSocket 在 /api/v1/{端}/ws，
      // 随 /api 代理一并升级，不另设 /ws 代理（设计澄清 V1.4，CR-T-002 澄清 3）
      proxy: {
        '/api': { target, ws: true },
        '/files': { target },
      },
    },
    preview: {
      port,
      strictPort: true,
    },
    build: {
      outDir: 'dist',
      emptyOutDir: true,
    },
    test: {
      environment: 'jsdom',
      include: ['src/**/*.spec.ts'],
      server: {
        deps: {
          inline: inlineDeps,
        },
      },
    },
  })
}

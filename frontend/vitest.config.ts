import { defineConfig } from 'vitest/config'

export default defineConfig({
  test: {
    projects: ['apps/*', 'packages/*'],
    coverage: {
      provider: 'v8',
      include: ['apps/*/src/**/*.{ts,vue}', 'packages/*/src/**/*.ts'],
      exclude: ['**/*.spec.ts', '**/*.d.ts', 'apps/*/src/main.ts'],
      reporter: ['text-summary', 'html'],
      reportsDirectory: 'coverage',
      thresholds: {
        // coding-standards 8.2：packages/shared 行覆盖 ≥ 80%
        'packages/shared/src/**': {
          lines: 80,
        },
      },
    },
  },
})

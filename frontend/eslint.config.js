import js from '@eslint/js'
import prettierConfig from 'eslint-config-prettier'
import { defineConfig } from 'eslint/config'
import pluginVue from 'eslint-plugin-vue'
import tseslint from 'typescript-eslint'

export default defineConfig(
  {
    ignores: ['**/node_modules/**', '**/dist/**', '**/coverage/**'],
  },
  js.configs.recommended,
  tseslint.configs.recommended,
  pluginVue.configs['flat/recommended'],
  {
    files: ['**/*.vue'],
    languageOptions: {
      parserOptions: {
        parser: tseslint.parser,
        extraFileExtensions: ['.vue'],
      },
    },
  },
  {
    files: ['**/*.{ts,vue}'],
    rules: {
      // 未定义标识符由 TypeScript 检查（typescript-eslint 推荐做法）
      'no-undef': 'off',
    },
  },
  {
    rules: {
      // coding-standards 第 11 节、RISK-04：禁止 v-html 渲染任何商家、买家或模型产生的内容
      'vue/no-v-html': 'error',
    },
  },
  // 关闭与 Prettier 冲突的格式类规则，格式统一交给 Prettier
  prettierConfig,
)

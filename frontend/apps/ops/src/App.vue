<script setup lang="ts">
// Element Plus 按需引入：只引用用到的组件及其样式，不全量注册
import { ElConfigProvider } from 'element-plus'
import 'element-plus/es/components/config-provider/style/css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
</script>

<template>
  <ElConfigProvider :locale="zhCn">
    <RouterView />
  </ElConfigProvider>
</template>

<script setup lang="ts">
import { ElButton, ElResult } from 'element-plus'
import 'element-plus/es/components/button/style/css'
import 'element-plus/es/components/result/style/css'
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.push({ name: 'Home' })
}
</script>

<template>
  <main class="not-found-page">
    <ElResult icon="warning" title="页面不存在">
      <template #extra>
        <ElButton type="primary" @click="goHome">返回首页</ElButton>
      </template>
    </ElResult>
  </main>
</template>

<style scoped>
.not-found-page {
  padding: 48px 24px;
}
</style>

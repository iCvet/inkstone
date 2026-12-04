<script setup lang="ts">
import { ElEmpty } from 'element-plus'
import 'element-plus/es/components/empty/style/css'
</script>

<template>
  <main class="home-page">
    <h1 class="home-page__title">商家后台</h1>
    <ElEmpty description="首页建设中" />
  </main>
</template>

<style scoped>
.home-page {
  padding: 48px 24px;
  text-align: center;
}

.home-page__title {
  margin: 0;
  font-size: 22px;
}
</style>

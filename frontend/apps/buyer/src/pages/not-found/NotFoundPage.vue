<template>
  <main class="not-found-page ink-container">
    <h1 class="not-found-page__title">页面不存在</h1>
    <RouterLink :to="{ name: 'Home' }">返回首页</RouterLink>
  </main>
</template>

<style scoped>
.not-found-page {
  padding-top: 48px;
  padding-bottom: 48px;
  text-align: center;
}

.not-found-page__title {
  margin: 0 0 16px;
  font-size: 20px;
}
</style>

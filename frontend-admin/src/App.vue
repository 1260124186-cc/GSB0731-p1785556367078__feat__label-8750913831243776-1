<template>
  <router-view />
</template>

<script setup>
import { useUserStore } from '@/store/user'

const userStore = useUserStore()

// 页面加载时检查登录状态
onMounted(() => {
  const token = localStorage.getItem('token')
  if (token) {
    userStore.getUserInfo()
  }
})
</script>

<style lang="scss">
html, body, #app {
  height: 100%;
  margin: 0;
  padding: 0;
}

* {
  box-sizing: border-box;
}
</style>

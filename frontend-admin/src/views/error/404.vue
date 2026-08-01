<template>
  <div class="not-found">
    <div class="content">
      <div class="code">404</div>
      <div class="title">页面未找到</div>
      <div class="description">抱歉，您访问的页面不存在</div>
      <div class="buttons">
        <el-button type="primary" @click="goHome">返回首页</el-button>
        <el-button v-if="!isLoggedIn" @click="goLogin">返回登录</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { getToken } from '@/utils/auth'

const router = useRouter()
const isLoggedIn = computed(() => !!getToken())

const goHome = () => {
  router.push('/')
}

const goLogin = () => {
  router.push('/login')
}
</script>

<style lang="scss" scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);

  .content {
    text-align: center;

    .code {
      font-size: 120px;
      font-weight: 700;
      color: $primary-color;
      line-height: 1;
      margin-bottom: 16px;
    }

    .title {
      font-size: 28px;
      font-weight: 600;
      color: $text-primary;
      margin-bottom: 8px;
    }

    .description {
      font-size: 16px;
      color: $text-secondary;
      margin-bottom: 24px;
    }

    .buttons {
      display: flex;
      gap: 12px;
      justify-content: center;
    }
  }
}
</style>

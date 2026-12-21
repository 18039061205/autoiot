<script setup lang="ts">
import { useRouter } from 'vue-router'
import AppLogo from '@/components/AppLogo.vue'

const router = useRouter()
</script>

<template>
  <div class="forbidden-page">
    <div class="forbidden-glow"></div>
    <div class="forbidden-card">
      <AppLogo />
      <span class="forbidden-code">403</span>
      <h1>这个空间暂未向你开放。</h1>
      <p>当前账号没有访问该页面的权限。你可以返回工作台，继续查看已经授权的项目和设备。</p>
      <el-button type="primary" class="pill-primary" @click="router.push('/home')">
        返回工作台 <el-icon><Right /></el-icon>
      </el-button>
    </div>
  </div>
</template>

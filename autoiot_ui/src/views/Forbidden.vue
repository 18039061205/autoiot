<script setup lang="ts">
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="login-page">
    <div class="card placeholder" style="width: 420px">
      <div style="font-size: 40px; font-weight: 600; color: #1677ff">403</div>
      <h3>没有访问权限</h3>
      <p>当前账号无权访问该页面，请联系管理员。</p>
      <el-button type="primary" @click="router.push('/home')">返回首页</el-button>
    </div>
  </div>
</template>

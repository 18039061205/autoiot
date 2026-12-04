<script setup lang="ts">
import { Cpu } from '@element-plus/icons-vue'
</script>

<template>
  <div>
    <h2 class="page-title">设备管理</h2>
    <div class="card placeholder">
      <el-icon :size="48" color="#9ca3af"><Cpu /></el-icon>
      <h3>功能开发中</h3>
      <p>后续将支持设备列表、设备状态、按项目查看设备。</p>
      <p>设备表 au_device 待定义，设备固定归属于一个项目。</p>
    </div>
  </div>
</template>

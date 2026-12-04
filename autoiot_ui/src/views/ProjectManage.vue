<script setup lang="ts">
import { Setting } from '@element-plus/icons-vue'
</script>

<template>
  <div>
    <h2 class="page-title">项目管理</h2>
    <div class="card placeholder">
      <el-icon :size="48" color="#9ca3af"><Setting /></el-icon>
      <h3>功能开发中</h3>
      <p>后续将支持新增、删除、修改项目信息，以及维护项目负责人。</p>
      <p>项目表 au_project 与项目服务接口待补充。</p>
    </div>
  </div>
</template>

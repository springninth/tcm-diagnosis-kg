<template>
  <div class="module-layout">
    <h2 class="module-title">
      <el-icon><Setting /></el-icon>
      系统管理模块
    </h2>
    <router-view />
  </div>
</template>

<script setup lang="ts">
import { Setting } from '@element-plus/icons-vue'
</script>

<style scoped>
.module-layout {
  padding: 20px;
}
.module-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 20px 0;
  font-size: 20px;
  color: var(--theme-primary-deep, #0f4a32);
}
</style>

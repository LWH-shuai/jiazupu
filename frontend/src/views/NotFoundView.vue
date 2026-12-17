<template>
  <div class="not-found">
    <el-result icon="warning" title="404" sub-title="页面不存在或已下线">
      <template #extra>
        <el-button type="primary" @click="router.push('/')">返回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100%;
  padding: 24px;
}

.not-found :deep(.el-result) {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  padding: 24px 48px;
}

.not-found :deep(.el-result__title) {
  font-family: var(--font-kai);
  color: var(--text-title);
  letter-spacing: 6px;
}

.not-found :deep(.el-result__subtitle p) {
  color: var(--text-muted);
}
</style>

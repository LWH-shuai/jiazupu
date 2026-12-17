<template>
  <div v-if="data" class="single-card">
    <div class="circle-box" :class="data.person?.gender === 2 ? 'female' : 'male'">
      <div v-if="avatar" class="avatar" :style="{ backgroundImage: `url(${avatar})` }" />
      <span v-else class="default-text">{{ (data.person?.name ?? '').charAt(0) }}</span>
    </div>
    <div class="name">{{ data.person?.name }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { PersonVO } from '@/api/genealogy'
import type { TreeDataNode } from '@/utils/genealogyLayout'

const props = defineProps<{ node?: { getData: () => TreeDataNode } }>()

const data = computed(() => props.node?.getData() as TreeDataNode | undefined)
const avatar = computed(() => {
  const p = data.value?.person as PersonVO | undefined
  return p?.avatarUrl || p?.photoUrl || undefined
})
</script>

<style scoped>
.single-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 80px;
  height: 88px;
}

.circle-box {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  border: 2.5px solid var(--gold-500, #b8894a);
  background: var(--card, #fdf9ee);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.circle-box.female {
  border-color: #c88bb5;
}

.avatar {
  width: 100%;
  height: 100%;
  /* background-image 替代 <img>：iOS Safari foreignObject 中 <img> 独立图层在画布变换时可能错位 */
  background-size: cover;
  background-position: center;
}

.default-text {
  font-family: var(--font-kai, 'KaiTi', serif);
  font-size: 24px;
  color: var(--gold-500, #b8894a);
}

.name {
  margin-top: 6px;
  font-family: var(--font-kai, 'KaiTi', serif);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-title, #3a2a18);
  letter-spacing: 1px;
  text-align: center;
  max-width: 80px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>

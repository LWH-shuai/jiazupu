<template>
  <div v-if="data" class="couple-card">
    <!-- 重叠双圆连体头像。
         DOM 顺序刻意为「右圆在前、左圆在后」+ row-reverse：
         视觉上仍是左(夫)右(妻)，且后绘制的左圆盖在右圆上。
         注意：节点内禁止 z-index / position —— WebKit 对 SVG foreignObject 内的
         层叠上下文元素与定位元素会拆出独立合成层，画布 transform 平移/缩放时
         该层不跟随变换，节点圆圈会"脱离"渲染在原点（左圆曾因此脱离）。 -->
    <div class="double-circle">
      <div class="circle right female">
        <div v-if="womanAvatar" class="avatar" :style="{ backgroundImage: `url(${womanAvatar})` }" />
        <span v-else class="default-text">{{ (data.woman?.name ?? '').charAt(0) }}</span>
      </div>
      <div class="circle left male">
        <div v-if="manAvatar" class="avatar" :style="{ backgroundImage: `url(${manAvatar})` }" />
        <span v-else class="default-text">{{ (data.man?.name ?? '').charAt(0) }}</span>
      </div>
    </div>
    <!-- 夫妻双人姓名 -->
    <div class="name">{{ data.man?.name }}、{{ data.woman?.name }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { PersonVO } from '@/api/genealogy'
import type { TreeDataNode } from '@/utils/genealogyLayout'

const props = defineProps<{ node?: { getData: () => TreeDataNode } }>()

const data = computed(() => props.node?.getData() as TreeDataNode | undefined)
const manAvatar = computed(() => {
  const p = data.value?.man as PersonVO | undefined
  return p?.avatarUrl || p?.photoUrl || undefined
})
const womanAvatar = computed(() => {
  const p = data.value?.woman as PersonVO | undefined
  return p?.avatarUrl || p?.photoUrl || undefined
})
</script>

<style scoped>
.couple-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 160px;
  height: 84px;
}

/* 花生连体：两圆负 margin 重叠。
   视觉层叠靠 DOM 顺序（后绘制的左圆在上），配合模板里的 row-reverse；
   禁用 z-index / position（WebKit foreignObject 会把这类元素拆出独立合成层导致错位脱离） */
.double-circle {
  display: flex;
  flex-direction: row-reverse;
  justify-content: flex-end;
  align-items: center;
}

.circle {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  border: 2.5px solid var(--gold-500, #b8894a);
  background: var(--card, #fdf9ee);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.circle.female {
  border-color: #c88bb5;
}

.left {
  margin-right: -10px;
}

.avatar {
  width: 100%;
  height: 100%;
  /* 用 background-image 替代 <img>：iOS Safari 的 foreignObject 中 <img> 是独立替换元素，
     画布变换时同样可能错位/残留；背景图随元素本身绘制，无此问题 */
  background-size: cover;
  background-position: center;
}

.default-text {
  font-family: var(--font-kai, 'KaiTi', serif);
  font-size: 22px;
  color: var(--gold-500, #b8894a);
}

.name {
  margin-top: 8px;
  font-family: var(--font-kai, 'KaiTi', serif);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-title, #3a2a18);
  letter-spacing: 1px;
  text-align: center;
  white-space: nowrap;
  max-width: 160px;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>

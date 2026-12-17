<template>
  <!-- 原 SVG 朱砂印章换为品牌 logo 图（logo1 红金家族树），对外 props 保持不变 -->
  <img class="antique-seal" :width="100" :height="100" :src="sealImg" :alt="text" />
</template>

<script setup lang="ts">
import sealImg from '@/assets/theme/logo4.png'

withDefaults(
  defineProps<{
    /** 替代图片的 alt 文案（原印文） */
    text?: string
    /** 边长 px */
    size?: number
  }>(),
  { text: '傳家', size: 80 }
)
</script>

<style scoped>
.antique-seal {
  display: inline-block;
  vertical-align: middle;
  object-fit: contain;
  /* 右移偏移：调大更靠右，负值向左 */
  transform: translateX(28px);
  filter: drop-shadow(0 2px 4px rgba(90, 20, 10, 0.25));
}
</style>

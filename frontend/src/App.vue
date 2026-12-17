<template>
  <router-view />
  <!-- 无感更新提示：检测到服务器发布新版时出现，点击刷新加载新版 -->
  <transition name="update-fade">
    <div v-if="showUpdateTip" class="update-tip" @click="reload">
      ✦ 平台已发布新版本，点击刷新体验
    </div>
  </transition>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

// ---- 无感更新检测 ----
// 页面加载后记住服务器当前构建版本号（build-version.json，nginx 禁缓存）
// 之后每分钟对比一次：版本变了说明平台已发布新版，弹出刷新提示
// 拉取失败（如首次部署还没生成该文件）则保持安静，绝不误报
const showUpdateTip = ref(false)
let baseline = ''
let timer: number | undefined

async function fetchBuildVersion(): Promise<string | null> {
  try {
    const res = await fetch(`/build-version.json?t=${Date.now()}`, { cache: 'no-store' })
    if (!res.ok) return null
    const text = (await res.text()).trim()
    return text || null
  } catch {
    return null
  }
}

onMounted(async () => {
  // 本地开发环境没有该文件，跳过检测
  if (import.meta.env.DEV) return
  baseline = (await fetchBuildVersion()) ?? ''
  timer = window.setInterval(async () => {
    const latest = await fetchBuildVersion()
    if (latest && baseline && latest !== baseline) showUpdateTip.value = true
  }, 60_000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})

function reload() {
  window.location.reload()
}
</script>

<style scoped>
.update-tip {
  position: fixed;
  right: 20px;
  bottom: 28px;
  z-index: 3000;
  padding: 10px 18px;
  border-radius: 999px;
  background: rgba(43, 33, 18, 0.92);
  border: 1px solid rgba(212, 169, 94, 0.5);
  color: #f0dfb8;
  font-size: 13px;
  letter-spacing: 1px;
  cursor: pointer;
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.25);
  transition: color 0.2s;
}

.update-tip:hover {
  color: #ffffff;
}

.update-fade-enter-active,
.update-fade-leave-active {
  transition: opacity 0.4s ease, transform 0.4s ease;
}

.update-fade-enter-from,
.update-fade-leave-to {
  opacity: 0;
  transform: translateY(10px);
}
</style>

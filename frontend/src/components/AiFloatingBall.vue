<template>
  <div class="ai-fab">
    <!-- 悬浮球：可拖动（pointer 事件统一处理鼠标/触摸），点击打开面板 -->
    <button
      v-show="!visible"
      class="fab-btn"
      :class="{ dragging }"
      type="button"
      title="AI 助手（可拖动）"
      :style="posReady ? fabStyle : undefined"
      @click="onFabClick"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
    >
      <!-- 机器人图标 -->
      <svg
        class="bot-icon"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        stroke-width="1.7"
        stroke-linecap="round"
        stroke-linejoin="round"
        aria-hidden="true"
      >
        <rect x="4.6" y="9.2" width="14.8" height="10" rx="2.6" />
        <circle cx="9.3" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
        <circle cx="14.7" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
        <path d="M9.8 16.6c.7.6 1.4.9 2.2.9s1.5-.3 2.2-.9" />
        <path d="M12 9.2V6.6" />
        <circle cx="12" cy="5.2" r="1.4" />
        <path d="M1.8 13.4v2.4" />
        <path d="M22.2 13.4v2.4" />
      </svg>
    </button>

    <!-- 对话框（挂载到 body 避免被布局裁剪） -->
    <teleport to="body">
      <transition name="ai-fade">
        <div v-if="visible" class="ai-mask" @click.self="close">
          <div class="ai-panel">
            <header class="ai-panel-head">
              <!-- AI 头像与悬浮球同款：机器人图标徽章（内联 SVG，不依赖图片文件） -->
              <span class="head-logo bot-badge" aria-hidden="true">
                <svg
                  class="bot-icon"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  stroke-width="1.7"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                >
                  <rect x="4.6" y="9.2" width="14.8" height="10" rx="2.6" />
                  <circle cx="9.3" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
                  <circle cx="14.7" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
                  <path d="M9.8 16.6c.7.6 1.4.9 2.2.9s1.5-.3 2.2-.9" />
                  <path d="M12 9.2V6.6" />
                  <circle cx="12" cy="5.2" r="1.4" />
                  <path d="M1.8 13.4v2.4" />
                  <path d="M22.2 13.4v2.4" />
                </svg>
              </span>
              <div class="head-text">
                <h3 class="head-title">家族 AI 助手</h3>
                <p class="head-sub">基于本家族族谱、大事记与馆藏资料作答</p>
              </div>
              <button class="close-btn" type="button" @click="close">×</button>
            </header>

            <!-- 快捷提问 -->
            <div v-if="msgs.length === 0" class="suggest-row">
              <el-tag
                v-for="q in suggestions"
                :key="q"
                class="suggest-chip"
                effect="plain"
                @click="send(q)"
              >
                {{ q }}
              </el-tag>
            </div>

            <!-- 对话区 -->
            <div ref="listRef" class="chat-list">
              <div v-for="(m, i) in msgs" :key="i" class="chat-row" :class="m.role">
                <!-- AI 消息头像与悬浮球同款机器人徽章（内联 SVG，不依赖图片文件） -->
                <span v-if="m.role === 'assistant'" class="chat-avatar bot-badge" aria-hidden="true">
                  <svg
                    class="bot-icon"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    stroke-width="1.7"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  >
                    <rect x="4.6" y="9.2" width="14.8" height="10" rx="2.6" />
                    <circle cx="9.3" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
                    <circle cx="14.7" cy="13.6" r="1.05" fill="currentColor" stroke="none" />
                    <path d="M9.8 16.6c.7.6 1.4.9 2.2.9s1.5-.3 2.2-.9" />
                    <path d="M12 9.2V6.6" />
                    <circle cx="12" cy="5.2" r="1.4" />
                    <path d="M1.8 13.4v2.4" />
                    <path d="M22.2 13.4v2.4" />
                  </svg>
                </span>
                <el-avatar v-else :size="36" class="chat-avatar user-avatar">
                  {{ authStore.user?.nickname?.charAt(0) || '我' }}
                </el-avatar>
                <div class="bubble" :class="[m.role, { error: m.error }]">
                  <p class="bubble-text">{{ m.content }}<span v-if="m.role === 'assistant' && streaming && i === msgs.length - 1" class="cursor">▌</span></p>
                  <p v-if="m.error" class="interrupt-tip">回答已中断</p>
                </div>
              </div>
              <el-empty v-if="msgs.length === 0" description="向 AI 助手提问，了解你的家族" />
            </div>

            <!-- 输入区 -->
            <div class="input-bar">
              <el-input
                v-model="draft"
                type="textarea"
                :autosize="{ minRows: 1, maxRows: 3 }"
                maxlength="1000"
                resize="none"
                placeholder="问问家族的故事…"
                :disabled="streaming"
                @keydown.enter.exact.prevent="handleSend"
              />
              <el-button v-if="!streaming" type="primary" :disabled="!draft.trim()" @click="handleSend">
                发送
              </el-button>
              <el-button v-else type="warning" plain @click="stop">停止</el-button>
            </div>
          </div>
        </div>
      </transition>
    </teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { streamChat, type ChatMsg } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const authStore = useAuthStore()
const familyId = computed(() => route.params.familyId as string)

const visible = ref(false)
const suggestions = [
  '请介绍一下这个家族',
  '家族里有哪些重要人物？',
  '家族发生过哪些大事？',
  '博物馆里收藏了什么？',
]

interface ChatItem extends ChatMsg {
  error?: boolean
}

const msgs = ref<ChatItem[]>([])
const draft = ref('')
const streaming = ref(false)
const listRef = ref<HTMLElement>()
let controller: AbortController | null = null
/** 会话序号：停止/关闭/新会话时递增，旧会话的异步回调据此失效，避免 controller/streaming 复用竞态 */
let sessionSeq = 0
/** 当前流式会话的回复消息，被中断时打上 error 标记 */
let currentReply: ChatItem | null = null

/** 给被中断的回复加 error 标记（复用既有 .bubble.error 样式与中断提示） */
function markInterrupted() {
  if (currentReply && !currentReply.error) {
    currentReply.error = true
    currentReply.content = currentReply.content || '回答已中断'
  }
}

function open() {
  visible.value = true
  scrollBottom()
}

function close() {
  stop()
  visible.value = false
}

async function scrollBottom() {
  await nextTick()
  listRef.value?.scrollTo({ top: listRef.value.scrollHeight, behavior: 'smooth' })
}

function handleSend() {
  if (!draft.value.trim() || streaming.value) return
  send(draft.value.trim())
  draft.value = ''
}

async function send(text: string) {
  if (streaming.value) return
  streaming.value = true
  const my = ++sessionSeq
  const history: ChatMsg[] = msgs.value.map(({ role, content }) => ({ role, content }))
  msgs.value.push({ role: 'user', content: text })
  const reply: ChatItem = { role: 'assistant', content: '' }
  msgs.value.push(reply)
  currentReply = reply
  scrollBottom()

  controller = new AbortController()
  let failed = false
  await streamChat(
    familyId.value,
    [...history, { role: 'user', content: text }],
    (piece) => {
      if (my !== sessionSeq) return // 会话已被中断/替换，丢弃过期增量
      reply.content += piece
      scrollBottom()
    },
    (message) => {
      if (my !== sessionSeq) return // 过期会话的错误不再提示
      failed = true
      reply.error = true
      reply.content = reply.content || message
      ElMessage.error(message)
    },
    controller.signal
  )
  if (my !== sessionSeq) return // 会话已被 stop/close 中断，收尾由中断方负责
  controller = null
  currentReply = null
  streaming.value = false
  if (!failed && !reply.content) {
    reply.content = '（AI 未返回内容，请重试）'
  }
}

function stop() {
  sessionSeq++ // 使当前会话所有异步回调失效
  markInterrupted()
  controller?.abort()
  controller = null
  currentReply = null
  streaming.value = false
}

// ---------------- 悬浮球拖动 ----------------
const POS_KEY = 'ai_fab_pos'
const pos = ref({ x: 0, y: 0 })
const posReady = ref(false)
const dragging = ref(false)
const fabStyle = computed(() => ({
  left: `${pos.value.x}px`,
  top: `${pos.value.y}px`,
  right: 'auto',
  bottom: 'auto',
}))

let dragStart = { px: 0, py: 0, x: 0, y: 0 }
let dragMoved = false

/** 球体尺寸（移动端略小，与 CSS 保持一致） */
function fabSize() {
  return window.innerWidth <= 768 ? 50 : 56
}

/** 位置约束在视口内（四周留 8px 边距；移动端底部额外避让 TabBar 高度） */
function clampPos(x: number, y: number) {
  const margin = 8
  // 移动端（宽≤768）底部再减 64px，避免球被底部 TabBar 遮挡
  const bottomSafe = window.innerWidth <= 768 ? 64 : 0
  const max = {
    x: window.innerWidth - fabSize() - margin,
    y: window.innerHeight - fabSize() - margin - bottomSafe,
  }
  return {
    x: Math.min(Math.max(margin, x), Math.max(margin, max.x)),
    y: Math.min(Math.max(margin, y), Math.max(margin, max.y)),
  }
}

function onPointerDown(e: PointerEvent) {
  const btn = e.currentTarget as HTMLElement
  const rect = btn.getBoundingClientRect()
  pos.value = { x: rect.left, y: rect.top }
  posReady.value = true
  dragStart = { px: e.clientX, py: e.clientY, x: rect.left, y: rect.top }
  dragMoved = false
  dragging.value = true
  btn.setPointerCapture(e.pointerId)
}

function onPointerMove(e: PointerEvent) {
  if (!dragging.value) return
  const dx = e.clientX - dragStart.px
  const dy = e.clientY - dragStart.py
  // 位移超过阈值才算拖动，否则视为点击（避免手抖误开面板 / 点击误判拖动）
  if (!dragMoved && Math.hypot(dx, dy) > 6) dragMoved = true
  if (dragMoved) pos.value = clampPos(dragStart.x + dx, dragStart.y + dy)
}

function onPointerUp(e: PointerEvent) {
  if (!dragging.value) return
  dragging.value = false
  ;(e.currentTarget as HTMLElement).releasePointerCapture(e.pointerId)
  if (dragMoved) {
    localStorage.setItem(POS_KEY, JSON.stringify(pos.value))
  }
}

function onFabClick() {
  // 拖动结束后浏览器仍会派发 click，用 dragMoved 拦截避免拖完误开面板
  if (dragMoved) return
  open()
}

function onWinResize() {
  if (posReady.value) pos.value = clampPos(pos.value.x, pos.value.y)
}

onMounted(() => {
  // 恢复上次拖动位置
  const saved = localStorage.getItem(POS_KEY)
  if (saved) {
    try {
      const { x, y } = JSON.parse(saved) as { x: number; y: number }
      if (typeof x === 'number' && typeof y === 'number') {
        pos.value = clampPos(x, y)
        posReady.value = true
      }
    } catch {
      localStorage.removeItem(POS_KEY)
    }
  }
  window.addEventListener('resize', onWinResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onWinResize)
})
</script>

<style scoped>
/* 悬浮球 */
.fab-btn {
  position: fixed;
  right: 28px;
  bottom: 36px;
  z-index: 999;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 2px solid var(--gold-border);
  background: var(--ink-nav);
  box-shadow: 0 6px 18px rgba(30, 18, 6, 0.35);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 6px;
  /* 触摸拖动时阻止页面滚动/手势冲突 */
  touch-action: none;
  -webkit-user-select: none;
  user-select: none;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}
.fab-btn:hover {
  transform: scale(1.08);
  box-shadow: 0 10px 24px rgba(30, 18, 6, 0.45);
}
/* 拖动中：禁用缩放过渡，跟手 */
.fab-btn.dragging {
  transition: none;
  transform: scale(1.05);
  cursor: grabbing;
}
.bot-icon {
  width: 30px;
  height: 30px;
  color: #f0dfb8;
  filter: drop-shadow(0 0 4px rgba(212, 169, 94, 0.4));
  pointer-events: none;
}

/* 遮罩 + 面板 */
.ai-mask {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(20, 12, 4, 0.45);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
}

.ai-panel {
  width: min(520px, 100%);
  height: min(640px, 92vh);
  display: flex;
  flex-direction: column;
  background: var(--paper);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card-hover);
  overflow: hidden;
}

.ai-panel-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  background: var(--ink-nav);
  border-bottom: 1px solid rgba(212, 169, 94, 0.28);
}

.head-logo {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
}

.head-text {
  flex: 1;
  min-width: 0;
}

.head-title {
  font-family: var(--font-kai);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 2px;
  color: #f0dfb8;
}

.head-sub {
  color: #d8c49a;
  font-size: 12px;
  margin-top: 2px;
}

.close-btn {
  border: none;
  background: transparent;
  color: #d8c49a;
  font-size: 26px;
  line-height: 1;
  cursor: pointer;
  padding: 4px 8px;
}
.close-btn:hover {
  color: #f0dfb8;
}

/* 快捷提问 */
.suggest-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 12px 14px 4px;
}

.suggest-chip {
  cursor: pointer;
  border-color: var(--gold-border);
  color: var(--gold-500);
  background: var(--card);
  font-family: var(--font-kai);
  letter-spacing: 1px;
}
.suggest-chip:hover {
  background: var(--gold-grad);
  color: #3a2a18;
  border-color: transparent;
}

/* 对话区 */
.chat-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  background: #ffffff;
}

.chat-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}
.chat-row.user {
  flex-direction: row-reverse;
}

.chat-avatar {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
}

/* AI 头像徽章：与悬浮球同款（深墨底 + 金边 + 金色机器人图标），内联 SVG 不依赖图片文件 */
.bot-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  border: 2px solid var(--gold-border);
  background: var(--ink-nav);
  box-shadow: 0 4px 12px rgba(30, 18, 6, 0.3);
}
.bot-badge .bot-icon {
  width: 58%;
  height: 58%;
  color: #f0dfb8;
  filter: drop-shadow(0 0 4px rgba(212, 169, 94, 0.4));
}
.user-avatar {
  background: var(--gold-grad);
  color: #3a2a18;
  font-family: var(--font-kai);
  font-weight: 700;
}

.bubble {
  max-width: 78%;
  min-width: 0;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.8;
  overflow-wrap: anywhere;
}
.bubble.assistant {
  background: var(--card);
  border: 1px solid var(--gold-border);
  color: var(--text-body);
  white-space: pre-wrap;
}
.bubble.user {
  background: var(--gold-grad);
  color: #3a2a18;
}
.bubble.error {
  border-color: rgba(180, 60, 40, 0.45);
}
/* 中断提示小字 */
.interrupt-tip {
  margin: 4px 0 0;
  font-size: 12px;
  color: rgba(180, 60, 40, 0.85);
}

.cursor {
  animation: blink 1s step-start infinite;
  color: var(--gold-500);
}
@keyframes blink {
  50% {
    opacity: 0;
  }
}

/* 输入区 */
.input-bar {
  display: flex;
  align-items: flex-end;
  gap: 10px;
  background: var(--card);
  border-top: 1px solid var(--gold-border);
  padding: 10px 12px;
}
.input-bar :deep(.el-textarea__inner) {
  box-shadow: none;
  background: transparent;
}

/* 过渡 */
.ai-fade-enter-active,
.ai-fade-leave-active {
  transition: opacity 0.2s ease;
}
.ai-fade-enter-from,
.ai-fade-leave-to {
  opacity: 0;
}

/* 移动端：悬浮球避让 TabBar，面板近全屏 */
@media (max-width: 768px) {
  .fab-btn {
    right: 16px;
    bottom: 72px;
    width: 50px;
    height: 50px;
  }

  .ai-mask {
    padding: 8px;
  }

  .ai-panel {
    width: 100%;
    height: 96vh;
    height: 96dvh;
    border-radius: 12px;
  }

  .bubble {
    max-width: 88%;
  }
}
</style>
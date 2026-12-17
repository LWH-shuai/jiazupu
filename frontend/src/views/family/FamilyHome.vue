﻿﻿﻿﻿﻿﻿﻿﻿﻿﻿<template>
  <div v-if="familyStore.detail" class="family-home">
    <!-- 家族信息卡 -->
    <el-card shadow="never" class="info-card">
      <div class="info-head">
        <div class="cover" :style="familyStore.detail.coverUrl ? { backgroundImage: `url(${familyStore.detail.coverUrl})` } : {}">
          <span v-if="!familyStore.detail.coverUrl">{{ familyStore.detail.name.charAt(0) }}</span>
        </div>
        <div class="info-main">
          <h2>
            {{ familyStore.detail.name }}
            <span v-if="familyStore.detail.surname" class="surname">（{{ familyStore.detail.surname }}氏）</span>
          </h2>
          <div class="meta">
            <span v-if="familyStore.detail.originPlace">发源地：{{ familyStore.detail.originPlace }}</span>
            <span>{{ familyStore.detail.memberCount ?? 0 }} 位成员</span>
            <span>{{ familyStore.detail.personCount ?? 0 }} 名族人</span>
            <span>{{ familyStore.detail.householdCount ?? 0 }} 个分支</span>
            <span>创建于 {{ formatDate(familyStore.detail.createdAt) }}</span>
          </div>
          <p v-if="familyStore.detail.intro" class="intro">{{ familyStore.detail.intro }}</p>
        </div>
      </div>
      <!-- 邀请码（仅家族管理员） -->
      <div v-if="familyStore.isFamilyAdmin && familyStore.detail.inviteCode" class="invite-bar">
        <span>家族邀请码：<b>{{ familyStore.detail.inviteCode }}</b></span>
        <el-button size="small" type="primary" plain @click="handleResetCode">重置邀请码</el-button>
      </div>
    </el-card>

    <!-- 功能入口 -->
    <div class="entry-grid">
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/tree`)">
        <el-icon :size="32" color="#8c5a3b"><Share /></el-icon>
        <h3>族谱树</h3>
        <p>查看全家族世系图谱，按分支浏览</p>
      </el-card>
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/timeline`)">
        <el-icon :size="32" color="#a67c52"><Timer /></el-icon>
        <h3>家族时间轴</h3>
        <p>按年代记录家族百年大事，全员可投稿</p>
      </el-card>
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/history`)">
        <el-icon :size="32" color="#b8894a"><EditPen /></el-icon>
        <h3>家族历史</h3>
        <p>全员共同书写，修改经管理员审核后生效</p>
      </el-card>
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/museum`)">
        <el-icon :size="32" color="#a67c52"><Collection /></el-icon>
        <h3>家史博物馆</h3>
        <p>老照片、旧家谱、口述史——家族数字馆藏</p>
      </el-card>
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/messages`)">
        <el-icon :size="32" color="#8c5a3b"><ChatDotRound /></el-icon>
        <h3>留言墙</h3>
        <p>留言寄语、缅怀先辈、分享家族故事</p>
      </el-card>
      <el-card shadow="hover" class="entry-card" @click="router.push(`/family/${familyId}/contacts`)">
        <el-icon :size="32" color="#b8894a"><User /></el-icon>
        <h3>通讯录</h3>
        <p>家族内部成员信息，仅家族成员可见</p>
      </el-card>
      <!-- 家族管理入口：仅家族管理员/分支管理员可见，右上角待审核数量角标（与其他卡片同构，保证等宽等高） -->
      <el-card
        v-if="familyStore.canEditGenealogy"
        shadow="hover"
        class="entry-card admin-entry"
        @click="router.push(`/family/${familyId}/admin`)"
      >
        <span v-if="pendingTotal > 0" class="pending-corner">{{ pendingTotal > 99 ? '99+' : pendingTotal }}</span>
        <el-icon :size="32" color="#8c5a3b"><Setting /></el-icon>
        <h3>家族管理</h3>
        <p>分户 / 成员 / 审核中心 / 公告 / 设置</p>
      </el-card>
    </div>

    <!-- 最新公告 -->
    <el-card shadow="never" class="notice-card">
      <template #header>
        <div class="notice-head">
          <b>家族公告</b>
          <el-button v-if="familyStore.isFamilyAdmin" link type="primary" @click="router.push(`/family/${familyId}/admin`)">
            管理公告
          </el-button>
        </div>
      </template>
      <el-empty v-if="notices.length === 0" description="暂无公告" :image-size="60" />
      <div v-else class="notice-list">
        <!-- 有正文的公告可点击查看详情 -->
        <div
          v-for="n in notices"
          :key="n.id"
          class="notice-item"
          :class="{ clickable: !!n.content }"
          @click="openNotice(n)"
        >
          <span class="notice-title">
            <el-tag v-if="n.isTop === 1" type="danger" size="small">置顶</el-tag>
            {{ n.title }}
          </span>
          <span class="notice-meta">{{ n.publisherName }} · {{ formatTime(n.createdAt) }}</span>
        </div>
      </div>
    </el-card>

    <!-- 公告详情 -->
    <el-dialog v-model="noticeVisible" :title="activeNotice?.title" width="560px" class="notice-dialog">
      <template v-if="activeNotice">
        <div class="notice-detail-meta">
          <el-tag v-if="activeNotice.isTop === 1" type="danger" size="small">置顶</el-tag>
          {{ activeNotice.publisherName || '家族管理员' }} · {{ formatTime(activeNotice.createdAt) }}
        </div>
        <p class="notice-detail-content">{{ activeNotice.content }}</p>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatDotRound, Collection, EditPen, Setting, Share, Timer, User } from '@element-plus/icons-vue'
import { useFamilyStore } from '@/stores/family'
import { resetInviteCode, getPendingCount } from '@/api/family'
import { getNotices, type NoticeVO } from '@/api/notice'

const route = useRoute()
const router = useRouter()
const familyStore = useFamilyStore()

const familyId = computed(() => route.params.familyId as string)
const notices = ref<NoticeVO[]>([])

// 公告详情弹窗
const noticeVisible = ref(false)
const activeNotice = ref<NoticeVO | null>(null)

// 各模块待审核数量（管理入口角标）
const pendingCount = ref({ joinRequests: 0, timelineEvents: 0, museumItems: 0, proposals: 0 })
const pendingTotal = computed(
  () =>
    pendingCount.value.joinRequests +
    pendingCount.value.timelineEvents +
    pendingCount.value.museumItems +
    pendingCount.value.proposals
)

function formatTime(value: string): string {
  return value ? value.replace('T', ' ').substring(0, 16) : ''
}

function formatDate(value: string): string {
  return value ? value.substring(0, 10) : ''
}

async function loadNotices() {
  const res = await getNotices(familyId.value, 1, 5)
  notices.value = res.data.list
}

/** 打开公告详情（无正文的公告不可点击） */
function openNotice(n: NoticeVO) {
  if (!n.content) return
  activeNotice.value = n
  noticeVisible.value = true
}

/** 管理员查询各模块待审核数量，用于管理入口角标 */
async function loadPendingCount() {
  if (!familyStore.canEditGenealogy) return
  const res = await getPendingCount(familyId.value)
  pendingCount.value = res.data
}

async function handleResetCode() {
  const confirmed = await ElMessageBox.confirm('重置后旧邀请码立即失效，确定重置吗？', '重置邀请码', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  const res = await resetInviteCode(familyId.value)
  ElMessage.success('邀请码已重置')
  familyStore.detail!.inviteCode = res.data
}

onMounted(() => {
  loadNotices()
  loadPendingCount()
})
</script>

<style scoped>
.family-home {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.info-card {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.info-head {
  display: flex;
  gap: 20px;
}

.cover {
  width: 120px;
  height: 120px;
  border-radius: 10px;
  background: var(--banner-grad);
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 1px solid var(--gold-border);
}

.cover span {
  color: #f0dfb8;
  font-family: var(--font-kai);
  font-size: 44px;
  font-weight: 600;
}

.info-main h2 {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 22px;
  letter-spacing: 2px;
}

.surname {
  font-size: 14px;
  color: var(--text-muted);
  font-weight: 400;
}

.meta {
  display: flex;
  gap: 14px;
  color: var(--text-muted);
  font-size: 13px;
  margin: 8px 0;
  flex-wrap: wrap;
}

.intro {
  color: var(--text-body);
  font-size: 14px;
  line-height: 1.8;
}

.invite-bar {
  margin-top: 16px;
  padding: 12px 16px;
  background: #f6efdd;
  border: 1px dashed var(--gold-border);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.invite-bar b {
  color: var(--gold-500);
  letter-spacing: 2px;
  font-size: 16px;
}

.entry-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.entry-card {
  text-align: center;
  cursor: pointer;
  padding: 8px 0;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

/* 家族管理卡片：与其他卡片同构（直接作为网格项），右上角绝对定位待审角标 */
.admin-entry {
  position: relative;
  /* el-card 自带 overflow:hidden（裁圆角用），会把挂在卡片外沿的待审角标裁掉，显式放开 */
  overflow: visible;
}

.pending-corner {
  position: absolute;
  top: -10px;
  right: -10px;
  min-width: 22px;
  height: 22px;
  padding: 0 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e2544a;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  border-radius: 11px;
  border: 1px solid #fdf9ee;
  box-shadow: 0 2px 6px rgba(180, 60, 40, 0.3);
  z-index: 1;
}

.entry-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(90, 60, 20, 0.14);
}

.entry-card.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.entry-card h3 {
  margin: 10px 0 6px;
  font-family: var(--font-kai);
  color: var(--text-title);
  letter-spacing: 2px;
}

.entry-card p {
  color: var(--text-muted);
  font-size: 13px;
}

.notice-card {
  margin-top: 4px;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.notice-head b {
  font-family: var(--font-kai);
  color: var(--text-title);
  letter-spacing: 2px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.notice-title {
  color: var(--text-body);
  font-size: 14px;
}

.notice-title .el-tag {
  margin-right: 6px;
}

.notice-meta {
  color: var(--text-muted);
  font-size: 12px;
  flex-shrink: 0;
}

/* 有正文的公告可点击查看详情 */
.notice-item.clickable {
  cursor: pointer;
}

.notice-item.clickable:hover .notice-title {
  color: var(--gold-500);
}

/* 公告详情弹窗 */
.notice-detail-meta {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
  font-size: 12px;
  color: var(--text-muted);
}

.notice-detail-content {
  font-size: 14px;
  line-height: 1.9;
  color: var(--text-body);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

@media (max-width: 768px) {
  .info-head {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .meta {
    justify-content: center;
  }

  .invite-bar {
    flex-direction: column;
    gap: 8px;
  }
}
</style>

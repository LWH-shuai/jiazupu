<template>
  <div>
    <!-- 平台介绍 Hero -->
    <section class="hero antique-banner">
      <div class="page-container hero-inner">
        <h1 class="banner-title">建族 · 分户 · 修谱 · 存史 · 传家</h1>
        <p class="subtitle banner-sub">
          为每一个家族打造专属的传承平台——分层权限管控、分户族谱、家族历史留存，
          让百年家史代代相传。
        </p>
        <div class="hero-actions">
          <el-button type="primary" size="large" @click="goCreate">创建我的家族</el-button>
          <el-button size="large" @click="goJoin">凭邀请码加入家族</el-button>
        </div>
      </div>
    </section>

    <!-- 核心功能 -->
    <section class="page-container features">
      <h2 class="section-title antique-section-title">核心功能</h2>
      <div class="feature-grid">
        <el-card v-for="f in features" :key="f.title" shadow="hover" class="feature-card">
          <el-icon :size="36" :color="f.color"><component :is="f.icon" /></el-icon>
          <h3>{{ f.title }}</h3>
          <p>{{ f.desc }}</p>
        </el-card>
      </div>
    </section>

    <!-- 角色说明 -->
    <section class="page-container roles">
      <h2 class="section-title antique-section-title">双层管理员体系</h2>
      <div class="role-grid">
        <el-card shadow="never" class="role-card">
          <template #header><b>家族管理员</b><span class="tag">总管理员</span></template>
          <p>创建家族自动成为管理员。分户管理、任免家庭管理员、审核入族申请与全部投稿、编辑全族族谱。</p>
        </el-card>
        <el-card shadow="never" class="role-card">
          <template #header><b>家庭管理员</b><span class="tag">分户级</span></template>
          <p>由家族管理员任命，负责自己家庭分支的族人档案与族谱维护，无权干涉其他家庭。</p>
        </el-card>
        <el-card shadow="never" class="role-card">
          <template #header><b>家族成员</b><span class="tag">全员</span></template>
          <p>查看全族族谱、时间轴与家史博物馆，可投稿家族故事、老物件、编辑家族历史（需管理员审核）。</p>
        </el-card>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { Histogram, Collection, Timer, House, EditPen, ChatDotRound } from '@element-plus/icons-vue'

const router = useRouter()
const authStore = useAuthStore()

const features = [
  { icon: Histogram, color: '#b8894a', title: '分户式家族树', desc: '大家族按家庭分支分层展示、分层管理，支持多配偶、多分支的完整世系图谱' },
  { icon: Collection, color: '#a67c52', title: '家史博物馆', desc: '老照片、旧家谱、家书、口述史录音——家族的私人数字档案馆' },
  { icon: Timer, color: '#8a5a24', title: '家族时间轴', desc: '按年代记录迁徙、祭祖、喜事、变故，完整呈现家族百年历程' },
  { icon: House, color: '#c1954c', title: '家庭分户管理', desc: '大家族拆分独立家庭分支，各分支独立管理成员与族谱，权限清晰' },
  { icon: EditPen, color: '#a0522d', title: '家族历史', desc: '全员共同书写家族史，修改经家族管理员审核后生效，版本可追溯' },
  { icon: ChatDotRound, color: '#6f4a1e', title: '公告与留言', desc: '祭祖聚会通知、成员寄语缅怀，家族内部的温暖互动空间' },
]

function goCreate() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/families' } })
  } else {
    router.push('/families')
  }
}

function goJoin() {
  if (!authStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: '/join' } })
  } else {
    router.push('/join')
  }
}
</script>

<style scoped>
.hero {
  padding: 80px 0;
}

.hero-inner {
  text-align: center;
}

.hero h1 {
  font-size: 38px;
  margin-bottom: 16px;
}

.subtitle {
  font-size: 16px;
  max-width: 640px;
  margin: 0 auto 32px;
  line-height: 1.8;
}

.hero-actions {
  display: flex;
  gap: 16px;
  justify-content: center;
}

.hero-actions :deep(.el-button--large:not(.el-button--primary)) {
  background: #fdf9ee;
  border-color: var(--gold-border);
  color: #6f4a1e;
}

.section-title {
  text-align: center;
  font-size: 26px;
  letter-spacing: 6px;
  margin: 48px 0 24px;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.feature-card {
  text-align: center;
  padding: 12px 0;
}

.feature-card h3 {
  margin: 12px 0 8px;
  letter-spacing: 2px;
}

.feature-card p {
  color: var(--text-muted);
  font-size: 13px;
  line-height: 1.7;
}

.roles {
  padding-bottom: 56px;
}

.role-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.role-card :deep(.el-card__header) {
  display: flex;
  align-items: center;
  gap: 8px;
}

.role-card p {
  color: var(--text-body);
  font-size: 13px;
  line-height: 1.8;
}

.tag {
  font-size: 12px;
  color: #8a5a24;
  background: #f6efdd;
  border: 1px solid var(--gold-border);
  border-radius: 999px;
  padding: 2px 10px;
}

@media (max-width: 768px) {
  .hero {
    padding: 48px 0;
  }

  .hero h1 {
    font-size: 24px;
  }

  .feature-grid,
  .role-grid {
    grid-template-columns: 1fr;
  }
}
</style>

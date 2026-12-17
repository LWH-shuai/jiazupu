<template>
  <div class="layout">
    <header class="layout-header">
      <div class="page-container header-inner">
        <router-link to="/" class="logo">
          <el-icon :size="26" color="#d4a95e"><OfficeBuilding /></el-icon>
          <span>家族传承平台</span>
        </router-link>
        <nav class="nav">
          <router-link to="/" class="nav-item" exact-active-class="active">首页</router-link>
          <router-link to="/families" class="nav-item" active-class="active">我的家族</router-link>
        </nav>
        <div class="user-area">
          <template v-if="authStore.isLoggedIn">
            <el-badge :value="notificationStore.unreadCount" :hidden="notificationStore.unreadCount === 0" class="bell-badge">
              <el-icon :size="20" class="bell-icon" @click="router.push('/me')"><Bell /></el-icon>
            </el-badge>
            <el-dropdown @command="handleCommand">
              <span class="user-trigger">
                <el-avatar :size="30" :src="authStore.user?.avatarUrl || undefined">
                  {{ authStore.user?.nickname?.charAt(0) }}
                </el-avatar>
                <span class="nickname">{{ authStore.user?.nickname }}</span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="me">个人中心</el-dropdown-item>
                  <el-dropdown-item command="families">我的家族</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="router.push('/login')">登录</el-button>
            <el-button type="primary" @click="router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="layout-main">
      <router-view />
    </main>

    <footer class="layout-footer" :class="{ 'family-route': isFamilyRoute }">
      <div class="page-container">
        <span class="footer-slogan">家族传承平台@2026版权所有</span>
        <a
          class="icp"
          href="https://beian.miit.gov.cn/#/Integrated/index"
          target="_blank"
          rel="noopener noreferrer"
        >豫ICP备2026051222号-1</a>
      </div>
    </footer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, OfficeBuilding } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useFamilyStore } from '@/stores/family'
import { useNotificationStore } from '@/stores/notification'
import { logout } from '@/api/auth'

const router = useRouter()
const route = useRoute()

/** 家族模块路由：手机端该模块自带底部 TabBar，隐藏全局 footer 避免双底栏 */
const isFamilyRoute = computed(() => route.path.startsWith('/family/'))
const authStore = useAuthStore()
const familyStore = useFamilyStore()
const notificationStore = useNotificationStore()

async function refreshUnread() {
  if (!authStore.isLoggedIn) {
    // 未登录时清掉残留计数，避免红点挂着
    notificationStore.clearAll()
    return
  }
  await notificationStore.refreshSilently()
}

async function handleCommand(command: string) {
  if (command === 'me') {
    router.push('/me')
  } else if (command === 'families') {
    router.push('/families')
  } else if (command === 'logout') {
    try {
      await logout()
    } finally {
      authStore.clear()
      // 登出后清空家族上下文（familyId/角色/详情），避免残留影响下次登录
      familyStore.reset()
      ElMessage.success('已退出登录')
      router.push('/')
    }
  }
}

onMounted(() => {
  refreshUnread()
  // 路由切换时刷新未读数
  watch(
    () => route.fullPath,
    () => refreshUnread()
  )
})
</script>

<style scoped>
.layout {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.layout-header {
  background: var(--ink-deep);
  border-bottom: 1px solid rgba(212, 169, 94, 0.28);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-inner {
  display: flex;
  align-items: center;
  height: 60px;
  gap: 32px;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-kai);
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 2px;
  color: #f0dfb8;
}

.nav {
  display: flex;
  gap: 8px;
  flex: 1;
}

.nav-item {
  padding: 6px 16px;
  border-radius: 999px;
  color: #d8c49a;
  font-size: 15px;
  transition: color 0.2s ease;
}

.nav-item:hover {
  color: #f0dfb8;
}

.nav-item.active {
  color: #3a2a18;
  background: var(--gold-grad);
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
}

.user-area {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-area :deep(.el-button.is-text) {
  color: #d8c49a;
}

.user-area :deep(.el-button.is-text:hover) {
  color: #f0dfb8;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  outline: none;
}

.bell-badge {
  margin-right: 4px;
}

.bell-icon {
  cursor: pointer;
  color: #d8c49a;
}

.nickname {
  font-size: 14px;
  color: #e8dcc4;
}

.layout-main {
  flex: 1;
}

.layout-footer {
  background: var(--ink-deep);
  border-top: 1px solid rgba(212, 169, 94, 0.28);
  padding: 20px 0;
  text-align: center;
  color: #b89f78;
  font-size: 13px;
  letter-spacing: 3px;
}

/* 版权文字与备案号同行排列，窄屏放不下时自动换行 */
.layout-footer .page-container {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 6px 14px;
}

.layout-footer .footer-slogan {
  margin: 0;
}

/* ICP 备案号：工信部要求底部展示并可跳转备案系统 */
.layout-footer .icp {
  display: inline-block;
  color: #8f7d5f;
  letter-spacing: 1px;
  text-decoration: none;
  transition: color 0.2s;
}

.layout-footer .icp:hover {
  color: #d4a95e;
  text-decoration: underline;
}

/* 移动端：导航紧跟 logo 之后，用户区靠右 */
@media (max-width: 768px) {
  /* 手机端家族模块有自己的底部 TabBar，隐藏全局 footer 避免双底栏 */
  .layout-footer.family-route {
    display: none;
  }

  .header-inner {
    height: 54px;
    gap: 8px;
  }

  .logo {
    font-size: 14px;
    letter-spacing: 0;
    flex-shrink: 0;
  }
  .logo .el-icon {
    font-size: 20px !important;
  }

  .nav {
    gap: 2px;
    flex: 1;
    justify-content: flex-start;
    overflow: hidden;
  }

  .nav-item {
    padding: 4px 8px;
    font-size: 13px;
    white-space: nowrap;
  }

  .nickname {
    display: none;
  }

  .user-area {
    margin-left: 2px;
    flex-shrink: 0;
  }

  .bell-badge {
    margin-right: 2px;
  }

  .user-trigger {
    gap: 4px;
  }
}
</style>

<template>
  <div class="auth-page antique-banner">
    <div class="auth-card">
      <h2>登录</h2>
      <p class="sub">登录后创建或加入你的家族</p>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent>
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号" maxlength="11" :prefix-icon="Iphone" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码"
            show-password
            :prefix-icon="Lock"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>
      <div class="footer">
        还没有账号？<router-link to="/register" class="link">立即注册</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Iphone, Lock } from '@element-plus/icons-vue'
import { login } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ phone: '', password: '' })

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await login(form)
    authStore.setLogin(res.data)
    ElMessage.success('登录成功')
    router.push((route.query.redirect as string) || '/')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100%;
  padding: 24px;
}

.auth-card {
  position: relative;
  width: 100%;
  max-width: 400px;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  padding: 40px 32px;
  box-shadow: 0 16px 48px rgba(0, 0, 0, 0.35);
}

.auth-card::before {
  content: '';
  position: absolute;
  inset: 5px;
  border: 1px solid rgba(184, 137, 74, 0.35);
  border-radius: 10px;
  pointer-events: none;
}

.auth-card h2 {
  text-align: center;
  font-size: 26px;
  letter-spacing: 8px;
  text-indent: 8px;
  color: var(--text-title);
}

.sub {
  text-align: center;
  color: var(--text-muted);
  font-size: 13px;
  margin: 8px 0 24px;
}

.submit {
  width: 100%;
}

.footer {
  margin-top: 16px;
  text-align: center;
  font-size: 14px;
  color: var(--text-body);
}

.link {
  color: var(--gold-500);
  font-weight: 500;
}
</style>

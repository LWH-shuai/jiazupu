<template>
  <div class="auth-page antique-banner">
    <div class="auth-card">
      <h2>注册</h2>
      <p class="sub">注册后即可创建专属家族，或凭邀请码加入家族</p>
      <el-form ref="formRef" :model="form" :rules="rules" size="large" @submit.prevent>
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号" maxlength="11" :prefix-icon="Iphone" />
        </el-form-item>
        <el-form-item prop="captchaCode">
          <div class="code-row">
            <el-input v-model="form.captchaCode" placeholder="验证码" maxlength="5" :prefix-icon="Message" />
            <img
              v-if="captchaImage"
              :src="captchaImage"
              class="captcha-img"
              title="看不清？点击刷新"
              @click="refreshCaptcha"
            />
          </div>
        </el-form-item>
        <el-form-item prop="nickname">
          <el-input v-model="form.nickname" placeholder="姓名（家人称呼你的名字）" maxlength="20" :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="密码（6-32 位）"
            show-password
            :prefix-icon="Lock"
          />
        </el-form-item>
        <el-button type="primary" size="large" class="submit" :loading="loading" @click="handleRegister">
          注册
        </el-button>
      </el-form>
      <div class="footer">
        已有账号？<router-link to="/login" class="link">直接登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Iphone, Lock, Message, User } from '@element-plus/icons-vue'
import { getCaptcha, register } from '@/api/auth'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const loading = ref(false)
const captchaImage = ref('')

const form = reactive({ phone: '', captchaId: '', captchaCode: '', nickname: '', password: '' })

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' },
  ],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需为 6-32 位', trigger: 'blur' },
  ],
}

async function refreshCaptcha() {
  const res = await getCaptcha()
  form.captchaId = res.data.captchaId
  form.captchaCode = ''
  captchaImage.value = res.data.image
}

onMounted(refreshCaptcha)

async function handleRegister() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await register(form)
    authStore.setLogin(res.data)
    ElMessage.success('注册成功')
    router.push('/families')
  } catch {
    // 验证码校验失败即失效，刷新重输
    refreshCaptcha()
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

.code-row {
  display: flex;
  gap: 8px;
  width: 100%;
}

.captcha-img {
  height: 40px;
  border-radius: 6px;
  cursor: pointer;
  flex-shrink: 0;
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

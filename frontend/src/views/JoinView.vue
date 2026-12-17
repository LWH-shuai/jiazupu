<template>
  <div class="join-page">
    <div class="join-card">
      <h2>凭邀请码加入家族</h2>
      <p class="sub">向家族管理员索取邀请码，加入你的家族</p>

      <!-- 第一步：输入邀请码 -->
      <div v-if="!family" class="invite-step">
        <el-input v-model="inviteCode" placeholder="请输入家族邀请码" maxlength="20" size="large" class="code-input">
          <template #prefix><el-icon><Key /></el-icon></template>
        </el-input>
        <el-button type="primary" size="large" :loading="querying" @click="handleQuery">查询家族</el-button>
      </div>

      <!-- 第二步：填写申请 -->
      <div v-else class="apply-step">
        <div class="family-info">
          <h3>{{ family.familyName }}</h3>
          <p v-if="family.intro">{{ family.intro }}</p>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
          <el-form-item label="所属分支" prop="householdId">
            <el-select v-model="form.householdId" placeholder="选择你的家庭分支（可选）" clearable style="width: 100%">
              <el-option v-for="h in family.households" :key="h.id" :label="h.name" :value="h.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="世数" prop="generation">
            <el-input-number v-model="form.generation" :min="1" :max="100" placeholder="第几世" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" placeholder="家人称呼你的名字（选填）" maxlength="50" />
          </el-form-item>
          <el-form-item label="关系说明" prop="reason">
            <el-input
              v-model="form.reason"
              type="textarea"
              :rows="3"
              placeholder="简单说明你与家族的关系，便于管理员审核（选填）"
              maxlength="500"
            />
          </el-form-item>
        </el-form>
        <div class="step-actions">
          <el-button @click="family = null">重新输入</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">提交申请</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Key } from '@element-plus/icons-vue'
import { applyJoin, getFamilyByInviteCode, type FamilyInviteVO } from '@/api/family'

const router = useRouter()

const inviteCode = ref('')
const querying = ref(false)
const family = ref<FamilyInviteVO | null>(null)

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive({
  householdId: null as string | null,
  generation: null as number | null,
  realName: '',
  reason: '',
})
const rules: FormRules = {}

async function handleQuery() {
  if (!inviteCode.value.trim()) {
    ElMessage.warning('请输入邀请码')
    return
  }
  querying.value = true
  try {
    const res = await getFamilyByInviteCode(inviteCode.value.trim())
    family.value = res.data
  } finally {
    querying.value = false
  }
}

async function handleSubmit() {
  if (!family.value) return
  submitting.value = true
  try {
    await applyJoin(family.value.familyId, {
      inviteCode: inviteCode.value.trim(),
      householdId: form.householdId,
      generation: form.generation,
      realName: form.realName || undefined,
      reason: form.reason || undefined,
    })
    ElMessage.success('申请已提交，请等待家族管理员审核')
    router.push('/families')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.join-page {
  display: flex;
  justify-content: center;
  padding: 48px 16px;
}

.join-card {
  position: relative;
  width: 100%;
  max-width: 480px;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  padding: 32px;
  box-shadow: var(--shadow-card);
}

.join-card::before {
  content: '';
  position: absolute;
  inset: 5px;
  border: 1px solid rgba(184, 137, 74, 0.3);
  border-radius: 10px;
  pointer-events: none;
}

.join-card h2 {
  text-align: center;
  font-size: 24px;
  letter-spacing: 4px;
}

.sub {
  text-align: center;
  color: var(--text-muted);
  font-size: 13px;
  margin: 8px 0 24px;
}

.invite-step {
  display: flex;
  gap: 8px;
}

.code-input {
  flex: 1;
}

.family-info {
  background: #f6efdd;
  border: 1px solid var(--gold-border);
  border-radius: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
}

.family-info h3 {
  color: var(--text-title);
  margin-bottom: 4px;
}

.family-info p {
  color: var(--text-muted);
  font-size: 13px;
}

.step-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>

<template>
  <div class="family-settings">
    <el-card shadow="never" header="家族资料">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" style="max-width: 560px">
        <el-form-item label="家族封面">
          <div>
            <div class="cover-wrap">
              <div v-loading="coverUploading" class="cover-box" :class="{ 'is-empty': !coverUrl }">
                <el-image
                  v-if="coverUrl"
                  :src="coverUrl"
                  fit="cover"
                  :preview-src-list="[coverUrl]"
                  preview-teleported
                  hide-on-click-modal
                  class="cover-img"
                />
                <template v-else>
                  <el-icon :size="28" color="#a67c52"><Picture /></el-icon>
                  <span>暂无封面</span>
                </template>
              </div>
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                accept=".jpg,.jpeg,.png,.webp"
                :on-change="handleCoverChange"
              >
                <el-button type="primary" plain :loading="coverUploading">
                  {{ coverUrl ? '更换封面' : '上传封面' }}
                </el-button>
              </el-upload>
            </div>
            <div class="cover-tip">展示在家族主页与家族列表，建议横向图片，支持 jpg/png/webp；点击封面可预览大图</div>
          </div>
        </el-form-item>
        <el-form-item label="家族名称" prop="name">
          <el-input v-model="form.name" maxlength="100" />
        </el-form-item>
        <el-form-item label="姓氏">
          <el-input v-model="form.surname" maxlength="20" />
        </el-form-item>
        <el-form-item label="发源地">
          <el-input v-model="form.originPlace" maxlength="100" />
        </el-form-item>
        <el-form-item label="家族简介">
          <el-input v-model="form.intro" type="textarea" :rows="4" maxlength="5000" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="handleSave">保存资料</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" header="邀请码" class="invite-card">
      <div class="invite-row">
        <div>
          <div class="invite-code">{{ familyStore.detail?.inviteCode }}</div>
          <div class="tip">将邀请码分享给家人，凭邀请码申请加入家族</div>
        </div>
        <el-button type="warning" plain @click="handleReset">重置邀请码</el-button>
      </div>
    </el-card>

    <el-card shadow="never" header="危险操作" class="danger-card">
      <div class="danger-row">
        <div>
          <div class="danger-title">解散家族</div>
          <div class="danger-desc">解散后家族树、博物馆、时间轴、家族史等全部数据将被删除且无法恢复</div>
        </div>
        <el-button type="danger" :loading="dissolving" @click="handleDissolve">解散家族</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { Picture, Upload } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { dissolveFamily, resetInviteCode, updateFamily, uploadFamilyCover } from '@/api/family'
import { useFamilyStore } from '@/stores/family'

const props = defineProps<{ familyId: string }>()
const familyStore = useFamilyStore()
const router = useRouter()

const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({ name: '', surname: '', originPlace: '', intro: '' })
const rules: FormRules = {
  name: [{ required: true, message: '请输入家族名称', trigger: 'blur' }],
}

const coverUrl = ref('')
const coverUploading = ref(false)

async function handleCoverChange(uploadFile: UploadFile) {
  if (uploadFile.status !== 'ready') return
  const raw = uploadFile.raw
  if (!raw) return
  coverUploading.value = true
  try {
    const url = await uploadFamilyCover(props.familyId, raw)
    coverUrl.value = url
    if (familyStore.detail) {
      familyStore.detail.coverUrl = url
    }
    ElMessage.success('封面已更新')
  } finally {
    coverUploading.value = false
  }
}

onMounted(() => {
  const d = familyStore.detail
  if (d) {
    form.name = d.name
    form.surname = d.surname ?? ''
    form.originPlace = d.originPlace ?? ''
    form.intro = d.intro ?? ''
    coverUrl.value = d.coverUrl ?? ''
  }
})

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await updateFamily(props.familyId, { ...form })
    ElMessage.success('资料已更新')
    familyStore.detail!.name = form.name
    familyStore.detail!.surname = form.surname
    familyStore.detail!.originPlace = form.originPlace
    familyStore.detail!.intro = form.intro
  } finally {
    saving.value = false
  }
}

async function handleReset() {
  const confirmed = await ElMessageBox.confirm('重置后旧邀请码立即失效，确定重置吗？', '重置邀请码', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  const res = await resetInviteCode(props.familyId)
  familyStore.detail!.inviteCode = res.data
  ElMessage.success('邀请码已重置')
}

const dissolving = ref(false)

async function handleDissolve() {
  try {
    await ElMessageBox.confirm('解散之后所有数据都会消失，如有需要请提前保存', '解散家族', {
      confirmButtonText: '我已保存',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return // 用户取消
  }
  dissolving.value = true
  try {
    await dissolveFamily(props.familyId)
    ElMessage.success('家族已解散')
    familyStore.reset()
    router.push('/families')
  } finally {
    dissolving.value = false
  }
}
</script>

<style scoped>
.family-settings {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 720px;
}

.cover-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.cover-box {
  width: 400px;
  max-width: 100%;
  height: 120px;
  border-radius: 8px;
  border: 1px solid #d8c9a3;
  background-color: #f0e7d8;
  overflow: hidden;
  position: relative;
}

.cover-box.is-empty {
  border-style: dashed;
  border-color: #c0c4cc;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: var(--text-muted);
  font-size: 13px;
}

.cover-img {
  width: 100%;
  height: 100%;
  display: block;
  cursor: zoom-in;
}

.cover-tip {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 6px;
}

.danger-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.danger-title {
  font-size: 14px;
  color: #f56c6c;
  font-weight: 600;
}

.danger-desc {
  color: var(--text-muted);
  font-size: 12px;
  margin-top: 4px;
}

.invite-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.invite-code {
  font-size: 24px;
  font-weight: 700;
  color: var(--gold-500);
  letter-spacing: 4px;
}

.tip {
  color: var(--text-muted);
  font-size: 13px;
  margin-top: 4px;
}

/* 移动端：卡片行纵向堆叠，封面占满整行 */
@media (max-width: 768px) {
  .invite-row,
  .danger-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
  }

  .cover-box {
    width: 100%;
    height: 140px;
  }

  .family-settings :deep(.el-card__body) {
    padding: 14px;
  }
}
</style>

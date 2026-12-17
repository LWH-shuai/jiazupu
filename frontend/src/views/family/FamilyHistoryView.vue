<template>
  <div class="history-page">
    <el-card shadow="never" v-loading="loading">
      <template #header>
        <div class="history-head">
          <div>
            <h2>{{ history?.title }}</h2>
            <span class="meta">
              第 {{ history?.version }} 版
              <template v-if="history?.updatedByName"> · 最后编辑：{{ history.updatedByName }}</template>
              <template v-if="history?.updatedAt"> · {{ formatDate(history.updatedAt) }}</template>
            </span>
          </div>
          <el-button type="primary" @click="openEdit">
            <el-icon><EditPen /></el-icon>&nbsp;编辑家族历史
          </el-button>
        </div>
      </template>

      <div v-if="history?.content" class="content" v-html="renderedContent" />
      <el-empty v-else description="家族历史还是空白，点击右上角「编辑家族历史」，与族人共同书写家族的故事" />
    </el-card>

    <!-- 编辑对话框（长表单：禁用遮罩点击/ESC 关闭，防止误触丢失内容） -->
    <el-dialog
      v-model="dialogVisible"
      title="编辑家族历史"
      width="720px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
    >
      <el-alert
        v-if="!familyStore.isFamilyAdmin"
        type="info"
        :closable="false"
        show-icon
        title="你的修改将提交给家族管理员审核，审核通过后才生效"
        class="edit-tip"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="60px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="正文" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="16"
            placeholder="书写家族的起源、迁徙、发展历程……支持换行分段"
            maxlength="100000"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
          v-if="familyStore.isFamilyAdmin"
          :loading="polishing"
          @click="handleAiPolish"
        >
          <el-icon><MagicStick /></el-icon>&nbsp;AI 优化
        </el-button>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          {{ familyStore.isFamilyAdmin ? '保存（立即生效）' : '提交审核' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { EditPen, MagicStick } from '@element-plus/icons-vue'
import {
  getFamilyHistory,
  polishFamilyHistory,
  submitFamilyHistoryEdit,
  updateFamilyHistoryDirect,
  type FamilyHistoryVO,
} from '@/api/history'
import { useFamilyStore } from '@/stores/family'

const route = useRoute()
const familyStore = useFamilyStore()
const familyId = computed(() => route.params.familyId as string)

const loading = ref(false)
const history = ref<FamilyHistoryVO | null>(null)

const dialogVisible = ref(false)
const saving = ref(false)
const polishing = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ title: '', content: '' })
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
}

/** 纯文本分段渲染（转义 HTML 后按换行分段） */
const renderedContent = computed(() => {
  const text = history.value?.content ?? ''
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .split('\n')
    .map((line) => (line.trim() ? `<p>${line}</p>` : ''))
    .join('')
})

function formatDate(value: string): string {
  return value ? value.substring(0, 10) : ''
}

async function load() {
  loading.value = true
  try {
    const res = await getFamilyHistory(familyId.value)
    history.value = res.data
  } finally {
    loading.value = false
  }
}

function openEdit() {
  form.title = history.value?.title ?? `${familyStore.detail?.name}家族史`
  form.content = history.value?.content ?? ''
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (familyStore.isFamilyAdmin) {
      const res = await updateFamilyHistoryDirect(familyId.value, { ...form })
      history.value = res.data
      ElMessage.success('已保存并生效')
    } else {
      await submitFamilyHistoryEdit(familyId.value, { ...form })
      ElMessage.success('修改提案已提交，等待家族管理员审核')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

/** AI 优化（仅家族管理员）：对编辑框当前内容润色，结果填回编辑框，保存后才生效 */
async function handleAiPolish() {
  if (!form.content?.trim()) {
    ElMessage.warning('当前没有可优化的内容')
    return
  }
  try {
    await ElMessageBox.confirm(
      'AI 将按权威家族史模板（谱序、源流、迁徙、世系、家训、人物、大事记等章节）对当前内容进行重组优化（不改变事实内容），并消耗 1 次今日 AI 额度。继续？',
      'AI 优化',
      { confirmButtonText: '开始优化', cancelButtonText: '取消', type: 'info' },
    )
  } catch {
    return
  }
  polishing.value = true
  try {
    const res = await polishFamilyHistory(familyId.value, { ...form })
    form.content = res.data
    ElMessage.success('AI 优化完成，已填入编辑框，请检查后保存')
  } finally {
    polishing.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.history-page {
  padding-bottom: 24px;
}

.history-page :deep(.el-card) {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.history-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.history-head h2 {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 20px;
  letter-spacing: 2px;
}

.meta {
  color: var(--text-muted);
  font-size: 13px;
}

.content {
  color: var(--text-body);
  font-size: 15px;
  line-height: 2;
  max-width: 800px;
}

.content :deep(p) {
  margin-bottom: 12px;
  text-indent: 2em;
}

.edit-tip {
  margin-bottom: 16px;
}

@media (max-width: 768px) {
  .history-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

<template>
  <div class="notice-manage">
    <div class="toolbar">
      <span class="tip">发布祭祖、聚会、家族新规等通知，全员可见</span>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;发布公告
      </el-button>
    </div>

    <el-table :data="notices" border stripe>
      <el-table-column label="标题" min-width="180">
        <template #default="{ row }">
          <el-tag v-if="row.isTop === 1" type="danger" size="small" class="top-tag">置顶</el-tag>
          {{ row.title }}
        </template>
      </el-table-column>
      <el-table-column prop="content" label="内容" min-width="220" show-overflow-tooltip />
      <el-table-column prop="publisherName" label="发布人" width="110" />
      <el-table-column prop="createdAt" label="发布时间" width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 移动端卡片列表（避免表格横向溢出） -->
    <div class="item-cards">
      <el-empty v-if="notices.length === 0" description="暂无公告" />
      <div v-for="row in notices" :key="row.id" class="item-card">
        <div class="card-head">
          <div class="card-title">
            <el-tag v-if="row.isTop === 1" type="danger" size="small">置顶</el-tag>
            <span class="name">{{ row.title }}</span>
          </div>
        </div>
        <p v-if="row.content" class="card-content">{{ row.content }}</p>
        <div class="card-meta">
          <span>{{ row.publisherName }}</span>
          <span>{{ formatTime(row.createdAt) }}</span>
        </div>
        <div class="card-actions">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </div>
      </div>
    </div>

    <div class="pagination">
      <el-pagination
        v-model:current-page="pageNo"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="reload"
      />
    </div>

    <!-- 发布/编辑公告 -->
    <el-dialog v-model="dialogVisible" :title="editing ? '编辑公告' : '发布公告'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="如：清明祭祖通知" maxlength="200" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="公告内容（选填）" maxlength="10000" />
        </el-form-item>
        <el-form-item label="置顶">
          <el-switch v-model="isTop" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { createNotice, deleteNotice, getNotices, updateNotice, type NoticeVO } from '@/api/notice'

const props = defineProps<{ familyId: string }>()

const notices = ref<NoticeVO[]>([])
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const dialogVisible = ref(false)
const editing = ref<NoticeVO | null>(null)
const saving = ref(false)
const isTop = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ title: '', content: '' })
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
}

function formatTime(value: string): string {
  return value ? value.replace('T', ' ').substring(0, 16) : ''
}

async function reload() {
  const res = await getNotices(props.familyId, pageNo.value, pageSize)
  notices.value = res.data.list
  total.value = res.data.total
}

function openCreate() {
  editing.value = null
  form.title = ''
  form.content = ''
  isTop.value = false
  dialogVisible.value = true
}

function openEdit(row: NoticeVO) {
  editing.value = row
  form.title = row.title
  form.content = row.content ?? ''
  isTop.value = row.isTop === 1
  dialogVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const payload = { title: form.title, content: form.content, isTop: isTop.value ? 1 : 0 }
    if (editing.value) {
      await updateNotice(props.familyId, editing.value.id, payload)
    } else {
      await createNotice(props.familyId, payload)
    }
    ElMessage.success('已发布')
    dialogVisible.value = false
    reload()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: NoticeVO) {
  const confirmed = await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  await deleteNotice(props.familyId, row.id)
  ElMessage.success('已删除')
  reload()
}

onMounted(reload)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  flex-wrap: wrap;
  gap: 8px;
}

.tip {
  color: var(--text-muted);
  font-size: 13px;
}

.top-tag {
  margin-right: 6px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

/* 移动端卡片列表（桌面隐藏） */
.item-cards {
  display: none;
}

.item-card {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card, 10px);
  box-shadow: var(--shadow-card);
  padding: 12px 14px;
  margin-bottom: 10px;
}

.card-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.card-title .name {
  font-family: var(--font-kai);
  font-size: 15px;
  color: var(--text-title);
  overflow-wrap: anywhere;
}

.card-content {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-body);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 8px;
  color: var(--text-muted);
  font-size: 12px;
}

.card-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 768px) {
  .notice-manage :deep(.el-table) {
    display: none;
  }
  .item-cards {
    display: block;
  }
  .pagination {
    justify-content: center;
  }
}
</style>

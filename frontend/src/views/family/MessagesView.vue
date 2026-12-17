<template>
  <div class="messages-page">
    <!-- 留言输入 -->
    <el-card shadow="never" class="input-card">
      <el-input
        v-model="draft"
        type="textarea"
        :rows="3"
        maxlength="1000"
        show-word-limit
        placeholder="留言寄语、缅怀先辈、分享家族故事……"
      />
      <div class="input-actions">
        <el-button type="primary" :loading="sending" @click="handleSend">留言</el-button>
      </div>
    </el-card>

    <!-- 留言列表 -->
    <div v-loading="loading" class="message-list">
      <el-empty v-if="!loading && messages.length === 0" description="留言墙还是空的，说点什么吧" />
      <div v-for="m in messages" :key="m.id" class="message-item antique-frame">
        <el-avatar :size="40" :src="m.avatarUrl || undefined">{{ m.nickname?.charAt(0) }}</el-avatar>
        <div class="message-body">
          <div class="message-head">
            <span class="nickname">{{ m.nickname }}</span>
            <span class="time">{{ formatTime(m.createdAt) }}</span>
            <el-button
              v-if="familyStore.isFamilyAdmin"
              link
              type="danger"
              size="small"
              @click="handleDelete(m)"
            >
              删除
            </el-button>
          </div>
          <p class="content">{{ m.content }}</p>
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
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { addMessage, deleteMessage, getMessages, type MessageVO } from '@/api/message'
import { useFamilyStore } from '@/stores/family'

const route = useRoute()
const familyStore = useFamilyStore()
const familyId = computed(() => route.params.familyId as string)

const loading = ref(false)
const messages = ref<MessageVO[]>([])
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const draft = ref('')
const sending = ref(false)

function formatTime(value: string): string {
  return value ? value.replace('T', ' ').substring(0, 16) : ''
}

async function reload() {
  loading.value = true
  try {
    const res = await getMessages(familyId.value, pageNo.value, pageSize)
    messages.value = res.data.list
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

async function handleSend() {
  if (!draft.value.trim()) {
    ElMessage.warning('请输入留言内容')
    return
  }
  sending.value = true
  try {
    await addMessage(familyId.value, draft.value.trim())
    draft.value = ''
    ElMessage.success('留言成功')
    pageNo.value = 1
    reload()
  } finally {
    sending.value = false
  }
}

async function handleDelete(m: MessageVO) {
  const confirmed = await ElMessageBox.confirm('确定删除这条留言吗？', '删除留言', { type: 'warning' }).catch(
    () => false
  )
  if (!confirmed) return
  await deleteMessage(familyId.value, m.id)
  ElMessage.success('已删除')
  reload()
}

onMounted(reload)
</script>

<style scoped>
.messages-page {
  padding-bottom: 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.input-card {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.input-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.message-list {
  min-height: 200px;
}

.message-item {
  display: flex;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid var(--gold-border);
  border-radius: 10px;
  margin-bottom: 10px;
  transition: box-shadow 0.2s ease;
}

.message-item:hover {
  box-shadow: var(--shadow-card);
}

.message-body {
  flex: 1;
}

.message-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.nickname {
  font-family: var(--font-kai);
  font-weight: 600;
  color: var(--text-title);
  font-size: 14px;
  letter-spacing: 1px;
}

.time {
  color: var(--text-muted);
  font-size: 12px;
  flex: 1;
}

.content {
  color: var(--text-body);
  font-size: 14px;
  line-height: 1.8;
  margin-top: 6px;
  white-space: pre-wrap;
}

.pagination {
  display: flex;
  justify-content: flex-end;
}
</style>

<template>
  <div class="museum-review">
    <div class="toolbar">
      <el-radio-group v-model="statusFilter" @change="reload">
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="APPROVED">已通过</el-radio-button>
        <el-radio-button value="REJECTED">已拒绝</el-radio-button>
        <el-radio-button value="ALL">全部</el-radio-button>
      </el-radio-group>
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="items" border stripe>
      <el-table-column prop="title" label="藏品名称" min-width="150" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">{{ typeLabel(row.type) }}</template>
      </el-table-column>
      <el-table-column prop="sortYear" label="年代" width="80">
        <template #default="{ row }">{{ row.sortYear || '-' }}</template>
      </el-table-column>
      <el-table-column prop="householdName" label="分支" width="100">
        <template #default="{ row }">{{ row.householdName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="submitterName" label="投稿人" width="110" />
      <el-table-column label="文件数" width="80">
        <template #default="{ row }">{{ row.media.length }}</template>
      </el-table-column>
      <el-table-column prop="description" label="背后故事" min-width="160" show-overflow-tooltip />
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <template v-if="row.status === 'PENDING'">
            <el-button link type="success" :loading="reviewingId === row.id" @click="handleReview(row, 'APPROVE')">通过</el-button>
            <el-button link type="danger" :loading="reviewingId === row.id" @click="handleReview(row, 'REJECT')">拒绝</el-button>
          </template>
          <span v-else class="no-op">-</span>
        </template>
      </el-table-column>
    </el-table>

    <!-- 移动端卡片列表（避免表格横向溢出） -->
    <div class="item-cards">
      <el-empty v-if="items.length === 0" :description="statusEmptyText()" />
      <div v-for="row in items" :key="row.id" class="item-card" @click="openDetail(row)">
        <div class="card-head">
          <div class="card-title">
            <span class="name">{{ row.title }}</span>
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </div>
        </div>
        <div class="card-rows">
          <p><span class="label">类型</span>{{ typeLabel(row.type) }}</p>
          <p v-if="row.sortYear"><span class="label">年代</span>{{ row.sortYear }} 年</p>
          <p v-if="row.householdName"><span class="label">分支</span>{{ row.householdName }}</p>
          <p v-if="row.tags"><span class="label">标签</span>{{ row.tags }}</p>
          <p><span class="label">文件</span>{{ row.media.length }} 个</p>
          <p v-if="row.description"><span class="label">故事</span>{{ row.description }}</p>
          <p><span class="label">投稿人</span>{{ row.submitterName || '-' }}</p>
        </div>
        <div class="card-tip">点击卡片查看完整详情与文件</div>
        <div v-if="row.status === 'PENDING'" class="card-actions">
          <el-button size="small" type="success" :loading="reviewingId === row.id" @click.stop="handleReview(row, 'APPROVE')">通过</el-button>
          <el-button size="small" type="danger" :loading="reviewingId === row.id" @click.stop="handleReview(row, 'REJECT')">拒绝</el-button>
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

    <!-- 藏品投稿详情（含媒体预览） -->
    <el-dialog v-model="detailVisible" title="藏品投稿详情" width="680px" class="review-detail-dialog" @close="detail = null">
      <template v-if="detail">
        <div class="detail-head">
          <el-tag :type="statusType(detail.status)" size="small">{{ statusLabel(detail.status) }}</el-tag>
          <span class="head-meta">投稿人：{{ detail.submitterName || '-' }}</span>
        </div>
        <div class="detail-rows">
          <p class="detail-title"><span class="label">名称</span>{{ detail.title }}</p>
          <p><span class="label">类型</span>{{ typeLabel(detail.type) }}</p>
          <p v-if="detail.sortYear"><span class="label">年代</span>{{ detail.sortYear }} 年</p>
          <p v-if="detail.householdName"><span class="label">分支</span>{{ detail.householdName }}</p>
          <p v-if="detail.tags"><span class="label">标签</span>{{ detail.tags }}</p>
          <p v-if="detail.description"><span class="label">故事</span><span class="content-text">{{ detail.description }}</span></p>
        </div>

        <div v-if="detail.media.length" class="media-section">
          <div class="media-title">上传文件（{{ detail.media.length }} 个）</div>
          <div class="media-grid">
            <div v-for="(m, idx) in detail.media" :key="m.id" class="media-cell">
              <el-image
                v-if="m.fileType === 'image'"
                :src="m.accessUrl"
                fit="cover"
                :preview-src-list="imageUrls"
                :initial-index="imageIndex(idx)"
                preview-teleported
                hide-on-click-modal
                class="media-thumb"
              />
              <video
                v-else-if="m.fileType === 'video'"
                :src="m.accessUrl"
                controls
                preload="metadata"
                class="media-thumb media-video"
              ></video>
              <div v-else class="media-thumb media-file" @click="openFile(m.accessUrl)">
                <span class="file-icon">{{ m.fileType === 'audio' ? '♪' : '📄' }}</span>
                <span class="file-open">点击打开</span>
              </div>
              <div class="media-name">{{ m.title || `${detail.title} ${idx + 1}` }}</div>
            </div>
          </div>
        </div>

        <div v-if="detail.reviewComment" class="review-comment">
          <span class="label">审核意见</span>{{ detail.reviewComment }}
        </div>

        <div v-if="detail.status === 'PENDING'" class="detail-actions">
          <el-button type="success" :loading="reviewingId === detail.id" @click="handleReview(detail, 'APPROVE')">通过投稿</el-button>
          <el-button type="danger" :loading="reviewingId === detail.id" @click="handleReview(detail, 'REJECT')">拒绝投稿</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMuseumPending, reviewMuseumItem, type MuseumItemVO, type MuseumMediaVO } from '@/api/museum'

const props = defineProps<{ familyId: string }>()

const items = ref<MuseumItemVO[]>([])
const statusFilter = ref('PENDING')
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const detailVisible = ref(false)
const detail = ref<MuseumItemVO | null>(null)

// 正在审核的记录 id：对应行按钮显示 loading，防重复提交
const reviewingId = ref<string>('')

const typeNames: Record<string, string> = {
  photo: '老照片',
  scan: '旧家谱扫描',
  letter: '家书',
  object: '老物件',
  audio: '口述史录音',
  video: '视频',
  other: '其他',
}

function typeLabel(type: string): string {
  return typeNames[type] ?? type
}

function statusLabel(status: string): string {
  switch (status) {
    case 'PENDING':
      return '待审核'
    case 'APPROVED':
      return '已通过'
    case 'REJECTED':
      return '已拒绝'
    default:
      return status
  }
}

function statusType(status: string): 'warning' | 'success' | 'danger' | 'info' {
  switch (status) {
    case 'PENDING':
      return 'warning'
    case 'APPROVED':
      return 'success'
    case 'REJECTED':
      return 'danger'
    default:
      return 'info'
  }
}

function statusEmptyText(): string {
  switch (statusFilter.value) {
    case 'PENDING':
      return '暂无待审核投稿'
    case 'APPROVED':
      return '暂无已通过投稿'
    case 'REJECTED':
      return '暂无已拒绝投稿'
    default:
      return '暂无投稿记录'
  }
}

async function reload() {
  const res = await getMuseumPending(props.familyId, pageNo.value, pageSize, statusFilter.value)
  items.value = res.data.list
  total.value = res.data.total
}

const imageUrls = computed(() =>
  detail.value ? detail.value.media.filter(m => m.fileType === 'image').map(m => m.accessUrl) : []
)

function imageIndex(idx: number): number {
  if (!detail.value) return 0
  const before = detail.value.media.slice(0, idx).filter(m => m.fileType === 'image').length
  return before
}

function openFile(url: string) {
  window.open(url, '_blank')
}

function openDetail(row: MuseumItemVO) {
  detail.value = row
  detailVisible.value = true
}

async function handleReview(row: MuseumItemVO, action: string) {
  const actionText = action === 'APPROVE' ? '通过' : '拒绝'
  let comment: string | undefined
  if (action === 'APPROVE') {
    const confirmed = await ElMessageBox.confirm(`确定通过藏品「${row.title}」吗？`, '通过投稿', {
      type: 'success',
    }).catch(() => false)
    if (!confirmed) return
  } else {
    // 拒绝时可填写理由（选填），随审核结果展示给投稿人
    const res = await ElMessageBox.prompt('可填写拒绝理由（选填），将展示给投稿人', '拒绝投稿', {
      confirmButtonText: '确认拒绝',
      cancelButtonText: '取消',
      inputPlaceholder: '拒绝理由（选填）',
      inputValidator: (v: string) => !v || v.length <= 200 || '最多200字',
      type: 'warning',
    }).catch(() => null)
    if (!res) return
    comment = res.value?.trim() || undefined
  }
  reviewingId.value = row.id
  try {
    await reviewMuseumItem(props.familyId, row.id, action, comment)
    ElMessage.success(`已${actionText}`)
    detailVisible.value = false
    reload()
  } finally {
    reviewingId.value = ''
  }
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

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.no-op {
  color: #c0c4cc;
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
  cursor: pointer;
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
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-rows {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px dashed var(--gold-border);
}

.card-rows p {
  margin: 4px 0;
  font-size: 13px;
  color: var(--text-body);
  overflow-wrap: anywhere;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.card-rows .label {
  display: inline-block;
  min-width: 60px;
  color: var(--text-muted);
  margin-right: 8px;
}

.card-tip {
  margin-top: 6px;
  font-size: 12px;
  color: var(--gold-dark, #a5854e);
}

.card-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

/* 详情弹窗 */
.detail-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.head-meta {
  font-size: 12px;
  color: var(--text-muted);
}

.detail-rows {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: 8px;
  padding: 10px 14px;
}

.detail-rows p {
  margin: 5px 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--text-body);
  overflow-wrap: anywhere;
}

.detail-rows p.detail-title {
  font-family: var(--font-kai);
  font-size: 15px;
  color: var(--text-title);
}

.detail-rows .label {
  display: inline-block;
  min-width: 60px;
  color: var(--text-muted);
  margin-right: 8px;
}

.detail-rows .content-text {
  white-space: pre-wrap;
}

.media-section {
  margin-top: 14px;
}

.media-title {
  font-size: 13px;
  color: var(--text-title);
  font-weight: 600;
  margin-bottom: 8px;
}

.media-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 10px;
}

.media-cell {
  border: 1px solid var(--gold-border);
  border-radius: 8px;
  overflow: hidden;
  background: var(--card);
}

.media-thumb {
  width: 100%;
  height: 96px;
  display: block;
  background: #f6f0e2;
  cursor: zoom-in;
}

.media-video {
  cursor: pointer;
}

.media-file {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  cursor: pointer;
}

.file-icon {
  font-size: 26px;
}

.file-open {
  font-size: 12px;
  color: var(--gold-dark, #a5854e);
}

.media-name {
  padding: 6px 8px;
  font-size: 12px;
  color: var(--text-body);
  overflow-wrap: anywhere;
}

.review-comment {
  margin-top: 12px;
  font-size: 13px;
  color: var(--text-body);
}

.review-comment .label {
  color: var(--text-muted);
  margin-right: 8px;
}

.detail-actions {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 768px) {
  .museum-review :deep(.el-table) {
    display: none;
  }
  .item-cards {
    display: block;
  }
  .pagination {
    justify-content: center;
  }
  .review-detail-dialog {
    width: 94% !important;
  }
  .media-grid {
    grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
  }
}
</style>

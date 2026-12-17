<template>
  <div class="proposal-review">
    <div class="toolbar">
      <el-radio-group v-model="statusFilter" @change="reload">
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="APPROVED">已通过</el-radio-button>
        <el-radio-button value="REJECTED">已拒绝</el-radio-button>
        <el-radio-button value="ALL">全部</el-radio-button>
      </el-radio-group>
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="proposals" border stripe>
      <el-table-column label="目标内容" min-width="150">
        <template #default="{ row }">
          <div>
            <div>{{ row.targetTitle || '（内容已删除）' }}</div>
            <div class="target-type">{{ targetTypeLabel(row.targetType) }}</div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="动作" width="80">
        <template #default="{ row }">
          <el-tag :type="row.action === 'UPDATE' ? 'warning' : 'danger'" size="small">
            {{ row.action === 'UPDATE' ? '修改' : '删除' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="userNickname" label="提案人" width="110" />
      <el-table-column prop="createdAt" label="提交时间" width="170">
        <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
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
      <el-empty v-if="proposals.length === 0" :description="statusEmptyText()" />
      <div v-for="row in proposals" :key="row.id" class="item-card" @click="openDetail(row)">
        <div class="card-head">
          <div class="card-title">
            <span class="name">{{ row.targetTitle || '（内容已删除）' }}</span>
            <el-tag :type="row.action === 'UPDATE' ? 'warning' : 'danger'" size="small">
              {{ row.action === 'UPDATE' ? '修改' : '删除' }}
            </el-tag>
          </div>
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </div>
        <div class="card-meta">
          <span>{{ targetTypeLabel(row.targetType) }}</span>
          <span>{{ row.userNickname }}</span>
          <span>{{ formatDate(row.createdAt) }}</span>
        </div>
        <div class="card-tip">点击卡片查看修改内容对比</div>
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

    <!-- 提案详情：当前内容 vs 提案修改内容 对比 -->
    <el-dialog v-model="detailVisible" title="提案详情 · 内容对比" width="720px" class="proposal-detail-dialog">
      <template v-if="detail">
        <div class="detail-head">
          <el-tag size="small">{{ targetTypeLabel(detail.targetType) }}</el-tag>
          <el-tag :type="detail.action === 'UPDATE' ? 'warning' : 'danger'" size="small">
            {{ detail.action === 'UPDATE' ? '修改提案' : '删除提案' }}
          </el-tag>
          <el-tag :type="statusType(detail.status)" size="small">{{ statusLabel(detail.status) }}</el-tag>
          <span class="head-meta">提案人：{{ detail.userNickname || '-' }} · {{ formatDate(detail.createdAt) }}</span>
        </div>

        <el-alert
          v-if="detail.action === 'DELETE'"
          type="error"
          :closable="false"
          show-icon
          title="此提案申请删除该内容，通过后将从系统中移除。下方为该内容当前的线上数据。"
          class="delete-alert"
        />

        <div v-if="detail.action === 'DELETE'" class="delete-current">
          <div v-for="row in diffRows" :key="row.key" class="delete-row">
            <span class="label">{{ row.label }}</span>
            <span class="value">{{ row.current }}</span>
          </div>
        </div>

        <div v-else class="diff-table">
          <div class="diff-head">
            <span class="col-field">字段</span>
            <span class="col-cur">当前线上内容</span>
            <span class="col-prop">提案修改后</span>
          </div>
          <div v-for="row in diffRows" :key="row.key" class="diff-row" :class="{ changed: row.changed }">
            <span class="col-field">{{ row.label }}</span>
            <span class="col-cur">{{ row.current }}</span>
            <span class="col-prop">{{ row.proposed }}</span>
          </div>
          <div class="diff-legend">
            <span class="legend-changed">金色底纹</span> = 有修改的字段；"—" = 该侧无值
          </div>
        </div>

        <div v-if="detail.reviewComment" class="review-comment">
          <span class="label">审核意见</span>{{ detail.reviewComment }}
        </div>

        <div v-if="detail.status === 'PENDING'" class="detail-actions">
          <el-button type="success" :loading="reviewingId === detail.id" @click="handleReview(detail, 'APPROVE')">通过提案</el-button>
          <el-button type="danger" :loading="reviewingId === detail.id" @click="handleReview(detail, 'REJECT')">拒绝提案</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getProposals, reviewProposal, type ProposalVO } from '@/api/proposal'

const props = defineProps<{ familyId: string }>()

const proposals = ref<ProposalVO[]>([])
const statusFilter = ref('PENDING')
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const detailVisible = ref(false)
const detail = ref<ProposalVO | null>(null)

// 正在审核的记录 id：对应行按钮显示 loading，防重复提交
const reviewingId = ref<string>('')

const museumTypeNames: Record<string, string> = {
  photo: '老照片',
  scan: '旧家谱扫描',
  letter: '家书',
  object: '老物件',
  audio: '口述史录音',
  video: '视频',
  other: '其他',
}

const FIELD_LABELS: Record<string, string> = {
  title: '标题',
  content: '内容',
  eventDateDesc: '开始时间',
  endDateDesc: '结束时间',
  category: '分类',
  tags: '标签',
  sortYear: '年代',
  type: '藏品类型',
  description: '背后故事',
}

function targetTypeLabel(type: string): string {
  switch (type) {
    case 'timeline_event':
      return '时间轴事件'
    case 'family_history':
      return '家族历史'
    case 'museum_item':
      return '博物馆藏品'
    default:
      return type
  }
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
      return '暂无待审核提案'
    case 'APPROVED':
      return '暂无已通过提案'
    case 'REJECTED':
      return '暂无已拒绝提案'
    default:
      return '暂无提案'
  }
}

function formatDate(value: string): string {
  return value ? value.replace('T', ' ').substring(0, 16) : ''
}

function fieldLabel(key: string): string {
  return FIELD_LABELS[key] ?? key
}

function formatValue(key: string, value: unknown): string {
  if (value === null || value === undefined || value === '') return '—'
  if (key === 'sortYear') return `${value} 年`
  if (key === 'type') return museumTypeNames[String(value)] ?? String(value)
  return String(value)
}

function safeParse(json: string | null): Record<string, unknown> {
  if (!json) return {}
  try {
    const parsed = JSON.parse(json)
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch {
    return {}
  }
}

const diffRows = computed(() => {
  if (!detail.value) return []
  const current = safeParse(detail.value.currentData)
  const proposed = safeParse(detail.value.proposedData)
  // householdId 为内部关联，不参与内容对比展示
  const keys = Array.from(new Set([...Object.keys(current), ...Object.keys(proposed)])).filter(k => k !== 'householdId')
  return keys.map(key => {
    const cur = current[key]
    const prop = proposed[key]
    return {
      key,
      label: fieldLabel(key),
      current: formatValue(key, cur),
      proposed: formatValue(key, prop),
      changed: String(cur ?? '') !== String(prop ?? ''),
    }
  })
})

function openDetail(row: ProposalVO) {
  detail.value = row
  detailVisible.value = true
}

async function reload() {
  const status = statusFilter.value === 'ALL' ? undefined : statusFilter.value
  const res = await getProposals(props.familyId, status, pageNo.value, pageSize)
  proposals.value = res.data.list
  total.value = res.data.total
}

async function handleReview(row: ProposalVO, action: string) {
  const actionText = action === 'APPROVE' ? '通过' : '拒绝'
  let comment: string | undefined
  if (action === 'APPROVE') {
    const confirmed = await ElMessageBox.confirm(
      `通过后修改将立即生效，确定通过「${row.userNickname}」的提案吗？`,
      '通过提案',
      { type: 'success' }
    ).catch(() => false)
    if (!confirmed) return
  } else {
    // 拒绝时可填写理由（选填），随审核结果展示给提案人
    const res = await ElMessageBox.prompt('可填写拒绝理由（选填），将展示给投稿人', '拒绝提案', {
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
    await reviewProposal(props.familyId, row.id, action, comment)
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

.target-type {
  font-size: 12px;
  color: var(--text-muted);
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

.card-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 8px;
  color: var(--text-muted);
  font-size: 12px;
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
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.head-meta {
  font-size: 12px;
  color: var(--text-muted);
}

.delete-alert {
  margin-bottom: 12px;
}

.delete-current {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: 8px;
  padding: 10px 14px;
}

.delete-row {
  display: flex;
  gap: 10px;
  padding: 4px 0;
  font-size: 13px;
  line-height: 1.6;
}

.delete-row .label {
  flex-shrink: 0;
  min-width: 72px;
  color: var(--text-muted);
}

.delete-row .value {
  color: var(--text-body);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.diff-table {
  border: 1px solid var(--gold-border);
  border-radius: 8px;
  overflow: hidden;
}

.diff-head,
.diff-row {
  display: grid;
  grid-template-columns: 88px 1fr 1fr;
  gap: 10px;
  padding: 9px 12px;
  font-size: 13px;
  line-height: 1.6;
}

.diff-head {
  background: rgba(166, 133, 78, 0.12);
  font-weight: 600;
  color: var(--text-title);
}

.diff-row {
  border-top: 1px solid var(--gold-border);
  align-items: start;
}

.diff-row .col-field {
  color: var(--text-muted);
}

.diff-row .col-cur,
.diff-row .col-prop {
  color: var(--text-body);
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.diff-row.changed {
  background: rgba(166, 133, 78, 0.1);
}

.diff-row.changed .col-prop {
  font-weight: 600;
  color: var(--gold-dark, #8a6d3b);
}

.diff-legend {
  padding: 8px 12px;
  font-size: 12px;
  color: var(--text-muted);
  border-top: 1px dashed var(--gold-border);
}

.legend-changed {
  display: inline-block;
  padding: 0 6px;
  border-radius: 4px;
  background: rgba(166, 133, 78, 0.18);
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
  .proposal-review :deep(.el-table) {
    display: none;
  }
  .item-cards {
    display: block;
  }
  .pagination {
    justify-content: center;
  }
  .proposal-detail-dialog {
    width: 94% !important;
  }
  .diff-head,
  .diff-row {
    grid-template-columns: 72px 1fr 1fr;
    padding: 8px 10px;
    gap: 8px;
    font-size: 12px;
  }
}
</style>

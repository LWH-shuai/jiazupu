<template>
  <div class="join-manage">
    <div class="toolbar">
      <el-radio-group v-model="statusFilter" @change="reload">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="APPROVED">已通过</el-radio-button>
        <el-radio-button value="REJECTED">已拒绝</el-radio-button>
      </el-radio-group>
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="requests" border stripe>
      <el-table-column label="申请人" min-width="150">
        <template #default="{ row }">
          <div class="member-cell">
            <el-avatar :size="32" :src="row.avatarUrl || undefined">{{ row.nickname?.charAt(0) }}</el-avatar>
            <div>
              <div>{{ row.nickname }}</div>
              <div class="phone">{{ row.phone }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="申请分支" min-width="110">
        <template #default="{ row }">{{ row.householdName || '未指定' }}</template>
      </el-table-column>
      <el-table-column label="世数" width="80">
        <template #default="{ row }">{{ row.generation ? `第${row.generation}世` : '-' }}</template>
      </el-table-column>
      <el-table-column label="绑定人物" min-width="110">
        <template #default="{ row }">{{ row.personName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="reason" label="关系说明" min-width="180" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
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
      <el-empty v-if="requests.length === 0" :description="statusEmptyText()" />
      <div v-for="row in requests" :key="row.id" class="item-card" @click="openDetail(row)">
        <div class="card-head">
          <el-avatar :size="36" :src="row.avatarUrl || undefined">{{ row.nickname?.charAt(0) }}</el-avatar>
          <div class="card-title">
            <span class="name">{{ row.nickname }}</span>
            <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </div>
          <span class="phone">{{ row.phone }}</span>
        </div>
        <div v-if="row.householdName || row.generation || row.personName || row.reason" class="card-rows">
          <p v-if="row.householdName"><span class="label">申请分支</span>{{ row.householdName }}</p>
          <p v-if="row.generation"><span class="label">世数</span>第{{ row.generation }}世</p>
          <p v-if="row.personName"><span class="label">绑定人物</span>{{ row.personName }}</p>
          <p v-if="row.reason"><span class="label">关系说明</span>{{ row.reason }}</p>
        </div>
        <div class="card-tip">点击卡片查看完整详情</div>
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

    <!-- 申请详情 -->
    <el-dialog v-model="detailVisible" title="入族申请详情" width="560px" class="review-detail-dialog">
      <template v-if="detail">
        <div class="detail-head">
          <el-avatar :size="44" :src="detail.avatarUrl || undefined">{{ detail.nickname?.charAt(0) }}</el-avatar>
          <div>
            <div class="detail-name">{{ detail.nickname }}</div>
            <div class="detail-phone">{{ detail.phone }}</div>
          </div>
          <el-tag :type="statusType(detail.status)" size="small" class="detail-status">{{ statusLabel(detail.status) }}</el-tag>
        </div>
        <div class="detail-rows">
          <p><span class="label">申请分支</span>{{ detail.householdName || '未指定' }}</p>
          <p><span class="label">世数</span>{{ detail.generation ? `第${detail.generation}世` : '未填写' }}</p>
          <p><span class="label">绑定人物</span>{{ detail.personName || '暂无' }}</p>
          <p v-if="detail.reason"><span class="label">关系说明</span><span class="content-text">{{ detail.reason }}</span></p>
        </div>
        <div v-if="detail.status === 'PENDING'" class="detail-actions">
          <el-button type="success" :loading="reviewingId === detail.id" @click="handleReview(detail, 'APPROVE')">通过申请</el-button>
          <el-button type="danger" :loading="reviewingId === detail.id" @click="handleReview(detail, 'REJECT')">拒绝申请</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getJoinRequests, reviewJoinRequest, type JoinRequestVO } from '@/api/family'

const props = defineProps<{ familyId: string }>()

const requests = ref<JoinRequestVO[]>([])
const statusFilter = ref('PENDING')
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const detailVisible = ref(false)
const detail = ref<JoinRequestVO | null>(null)

// 正在审核的记录 id：对应行按钮显示 loading，防重复提交
const reviewingId = ref<string>('')

function statusLabel(status: string): string {
  switch (status) {
    case 'PENDING':
      return '待审核'
    case 'APPROVED':
      return '已通过'
    case 'REJECTED':
      return '已拒绝'
    case 'CANCELLED':
      return '已撤销'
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
      return '暂无待审申请'
    case 'APPROVED':
      return '暂无已通过申请'
    case 'REJECTED':
      return '暂无已拒绝申请'
    default:
      return '暂无入族申请'
  }
}

async function reload() {
  const res = await getJoinRequests(props.familyId, statusFilter.value || undefined, pageNo.value, pageSize)
  requests.value = res.data.list
  total.value = res.data.total
}

function openDetail(row: JoinRequestVO) {
  detail.value = row
  detailVisible.value = true
}

async function handleReview(row: JoinRequestVO, action: string) {
  const actionText = action === 'APPROVE' ? '通过' : '拒绝'
  let comment: string | undefined
  if (action === 'APPROVE') {
    const confirmed = await ElMessageBox.confirm(`确定通过「${row.nickname}」的入族申请吗？`, '通过申请', {
      type: 'success',
    }).catch(() => false)
    if (!confirmed) return
  } else {
    // 拒绝时可填写理由（选填），随审核结果展示给申请人
    const res = await ElMessageBox.prompt('可填写拒绝理由（选填），将展示给投稿人', '拒绝申请', {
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
    await reviewJoinRequest(props.familyId, row.id, action, comment)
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

.member-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.phone {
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
}

.card-head {
  display: flex;
  align-items: center;
  gap: 10px;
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
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-head .phone {
  color: var(--text-muted);
  font-size: 12px;
  flex-shrink: 0;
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

.card-actions {
  margin-top: 10px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.card-tip {
  margin-top: 6px;
  font-size: 12px;
  color: var(--gold-dark, #a5854e);
}

.item-card {
  cursor: pointer;
}

/* 详情弹窗 */
.detail-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.detail-name {
  font-family: var(--font-kai);
  font-size: 16px;
  color: var(--text-title);
}

.detail-phone {
  font-size: 12px;
  color: var(--text-muted);
  margin-top: 2px;
}

.detail-status {
  margin-left: auto;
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

.detail-rows .label {
  display: inline-block;
  min-width: 72px;
  color: var(--text-muted);
  margin-right: 8px;
}

.detail-rows .content-text {
  white-space: pre-wrap;
}

.detail-actions {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 768px) {
  .join-manage :deep(.el-table) {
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
}
</style>

<template>
  <div class="member-manage">
    <div class="toolbar">
      <span class="tip">
        成员通讯录（家庭管理员仅可查看本分支；移出成员与任免管理员为家族管理员专属）
      </span>
      <el-button @click="loadData">刷新</el-button>
    </div>

    <el-table :data="members" border stripe>
      <el-table-column label="成员" min-width="160">
        <template #default="{ row }">
          <div class="member-cell">
            <el-avatar :size="32" :src="row.avatarUrl || undefined">{{ row.nickname?.charAt(0) }}</el-avatar>
            <span>{{ row.nickname }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column label="角色" width="120">
        <template #default="{ row }">
          <el-tag :type="row.role === 'family_admin' ? 'success' : row.role === 'household_admin' ? 'warning' : 'info'" size="small">
            {{ roleLabel(row.role) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="householdName" label="所属分支" min-width="110">
        <template #default="{ row }">{{ row.householdName || '-' }}</template>
      </el-table-column>
      <el-table-column label="绑定人物" min-width="130">
        <template #default="{ row }">
          {{ row.personName || '-' }}<span v-if="row.generation">（第{{ row.generation }}世）</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="320" fixed="right">
        <template #default="{ row }">
          <template v-if="familyStore.isFamilyAdmin && row.role !== 'family_admin'">
            <el-button link type="primary" @click="handleTransfer(row)">转让家族管理员</el-button>
            <el-button v-if="row.role !== 'household_admin'" link type="warning" @click="openAppoint(row)">
              任命分支管理员
            </el-button>
            <el-button v-else link type="info" @click="handleRevoke(row)">撤销分支管理员</el-button>
            <el-button link type="danger" @click="handleRemove(row)">移出</el-button>
          </template>
          <span v-else class="no-op">-</span>
        </template>
      </el-table-column>
    </el-table>

    <!-- 移动端卡片列表（避免表格横向溢出） -->
    <div class="item-cards">
      <el-empty v-if="members.length === 0" description="暂无成员" />
      <div v-for="row in members" :key="row.userId" class="item-card">
        <div class="card-head">
          <el-avatar :size="36" :src="row.avatarUrl || undefined">{{ row.nickname?.charAt(0) }}</el-avatar>
          <div class="card-title">
            <span class="name">{{ row.nickname }}</span>
            <el-tag
              :type="row.role === 'family_admin' ? 'success' : row.role === 'household_admin' ? 'warning' : 'info'"
              size="small"
            >
              {{ roleLabel(row.role) }}
            </el-tag>
          </div>
          <span class="phone">{{ row.phone }}</span>
        </div>
        <div v-if="row.householdName || row.personName" class="card-rows">
          <p v-if="row.householdName"><span class="label">所属分支</span>{{ row.householdName }}</p>
          <p v-if="row.personName">
            <span class="label">绑定人物</span>{{ row.personName }}<span v-if="row.generation">（第{{ row.generation }}世）</span>
          </p>
        </div>
        <div v-if="familyStore.isFamilyAdmin && row.role !== 'family_admin'" class="card-actions">
          <el-button size="small" type="primary" @click="handleTransfer(row)">转让家族管理员</el-button>
          <el-button v-if="row.role !== 'household_admin'" size="small" type="warning" @click="openAppoint(row)">
            任命分支管理员
          </el-button>
          <el-button v-else size="small" type="info" @click="handleRevoke(row)">撤销分支管理员</el-button>
          <el-button size="small" type="danger" @click="handleRemove(row)">移出</el-button>
        </div>
      </div>
    </div>

    <div class="pagination">
      <el-pagination
        v-model:current-page="pageNo"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadData"
      />
    </div>

    <!-- 任命管理员对话框 -->
    <el-dialog v-model="appointVisible" title="任命家庭管理员" width="440px">
      <el-form label-width="90px">
        <el-form-item label="目标分支">
          <el-select v-model="appointHouseholdId" placeholder="选择分支" style="width: 100%">
            <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appointVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleAppoint">任命</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getFamilyMembers, removeMember, transferAdmin, type FamilyMemberVO, type HouseholdVO } from '@/api/family'
import { appointAdmin, getHouseholds } from '@/api/household'
import { useFamilyStore } from '@/stores/family'
import { roleLabel } from '@/utils/role'

const props = defineProps<{ familyId: string }>()
const familyStore = useFamilyStore()

const members = ref<FamilyMemberVO[]>([])
const households = ref<HouseholdVO[]>([])
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)

const appointVisible = ref(false)
const appointUserId = ref<string | null>(null)
const appointHouseholdId = ref<string | null>(null)
const saving = ref(false)

async function loadData() {
  const [memberRes, householdRes] = await Promise.all([
    getFamilyMembers(props.familyId, pageNo.value, pageSize),
    getHouseholds(props.familyId),
  ])
  members.value = memberRes.data.list
  total.value = memberRes.data.total
  households.value = householdRes.data
}

function openAppoint(row: FamilyMemberVO) {
  appointUserId.value = row.userId
  appointHouseholdId.value = row.householdId
  appointVisible.value = true
}

async function handleAppoint() {
  if (!appointUserId.value || !appointHouseholdId.value) {
    ElMessage.warning('请选择分支')
    return
  }
  saving.value = true
  try {
    await appointAdmin(props.familyId, appointUserId.value, appointHouseholdId.value)
    ElMessage.success('已任命家庭管理员')
    appointVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleRevoke(row: FamilyMemberVO) {
  const confirmed = await ElMessageBox.confirm(`确定撤销「${row.nickname}」的家庭管理员吗？`, '撤销管理员', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  await appointAdmin(props.familyId, row.userId, null)
  ElMessage.success('已撤销')
  loadData()
}

async function handleRemove(row: FamilyMemberVO) {
  const confirmed = await ElMessageBox.confirm(
    `确定将「${row.nickname}」移出家族吗？移出后其将无法查看家族任何内容。`,
    '移出成员',
    { type: 'warning' }
  ).catch(() => false)
  if (!confirmed) return
  await removeMember(props.familyId, row.userId)
  ElMessage.success('已移出')
  loadData()
}

async function handleTransfer(row: FamilyMemberVO) {
  const confirmed = await ElMessageBox.confirm(
    `确定将家族管理员转让给「${row.nickname}」吗？转让后你将变为普通成员，且无法撤销（需对方再转让回给你）。`,
    '转让家族管理员',
    { type: 'warning', confirmButtonText: '确认转让', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!confirmed) return
  await transferAdmin(props.familyId, row.userId)
  ElMessage.success('已转让')
  // 自己的角色已变为普通成员，刷新角色缓存
  await familyStore.load(props.familyId)
  loadData()
}

onMounted(loadData)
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

.member-cell {
  display: flex;
  align-items: center;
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

@media (max-width: 768px) {
  .member-manage :deep(.el-table) {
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

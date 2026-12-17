<template>
  <div class="household-manage">
    <div class="toolbar">
      <span class="tip">一个大家族可按房系拆分为多个家庭分支，每个分支可任命专属家庭管理员</span>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>&nbsp;新建分支
      </el-button>
    </div>

    <el-table :data="households" border stripe>
      <el-table-column prop="name" label="分支名称" min-width="140" />
      <el-table-column prop="ancestorName" label="分支始祖" min-width="100">
        <template #default="{ row }">{{ row.ancestorName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="memberCount" label="族谱人数" width="90" />
      <el-table-column prop="intro" label="简介" min-width="160" show-overflow-tooltip />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="warning" @click="openAppoint(row)">任命管理员</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 移动端卡片列表（避免表格横向溢出） -->
    <div class="item-cards">
      <el-empty v-if="households.length === 0" description="暂无分支" />
      <div v-for="row in households" :key="row.id" class="item-card">
        <div class="card-head">
          <div class="card-title">
            <span class="name">{{ row.name }}</span>
          </div>
          <span class="count">{{ row.memberCount }} 人</span>
        </div>
        <div v-if="row.ancestorName || row.intro" class="card-rows">
          <p v-if="row.ancestorName"><span class="label">分支始祖</span>{{ row.ancestorName }}</p>
          <p v-if="row.intro"><span class="label">简介</span>{{ row.intro }}</p>
        </div>
        <div class="card-actions">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="warning" @click="openAppoint(row)">任命管理员</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </div>
      </div>
    </div>

    <!-- 新建/编辑分支 -->
    <el-dialog v-model="formVisible" :title="editing ? '编辑分支' : '新建分支'" width="440px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="分支名称" prop="name">
          <el-input v-model="form.name" placeholder="如：长房 / 二房 / XX公一支" maxlength="100" />
        </el-form-item>
        <el-form-item label="分支始祖">
          <el-select v-model="form.ancestorId" filterable clearable placeholder="选择始祖（可选）" style="width: 100%">
            <el-option v-for="p in persons" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.intro" type="textarea" :rows="2" placeholder="分支简介（选填）" maxlength="500" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>

    <!-- 任命管理员 -->
    <el-dialog v-model="appointVisible" :title="`任命「${appointTarget?.name}」的家庭管理员`" width="440px">
      <el-form label-width="90px">
        <el-form-item label="选择成员">
          <el-select v-model="appointUserId" filterable placeholder="选择要任命的成员" style="width: 100%">
            <el-option v-for="m in appointableMembers" :key="m.userId" :label="memberLabel(m)" :value="m.userId" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  getFamilyMembers,
  type FamilyMemberVO,
  type HouseholdVO,
} from '@/api/family'
import { appointAdmin, createHousehold, deleteHousehold, getHouseholds, updateHousehold } from '@/api/household'
import { getGenealogyTree, type PersonVO } from '@/api/genealogy'
import { roleLabel } from '@/utils/role'

const props = defineProps<{ familyId: string }>()

const households = ref<HouseholdVO[]>([])
const persons = ref<PersonVO[]>([])

const formVisible = ref(false)
const editing = ref<HouseholdVO | null>(null)
const saving = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({ name: '', ancestorId: null as string | null, intro: '', sortOrder: 0 })
const rules: FormRules = {
  name: [{ required: true, message: '请输入分支名称', trigger: 'blur' }],
}

const appointVisible = ref(false)
const appointTarget = ref<HouseholdVO | null>(null)
const appointUserId = ref<string | null>(null)
const members = ref<FamilyMemberVO[]>([])
const appointableMembers = computed(() => members.value.filter((m) => m.role !== 'family_admin'))

function memberLabel(m: FamilyMemberVO): string {
  return `${m.nickname}（${roleLabel(m.role)}${m.householdName ? ' · ' + m.householdName : ''}）`
}

async function loadData() {
  const [householdRes, treeRes, memberRes] = await Promise.all([
    getHouseholds(props.familyId),
    getGenealogyTree(props.familyId),
    getFamilyMembers(props.familyId, 1, 100),
  ])
  households.value = householdRes.data
  persons.value = treeRes.data.persons
  members.value = memberRes.data.list
}

function openCreate() {
  editing.value = null
  form.name = ''
  form.ancestorId = null
  form.intro = ''
  form.sortOrder = households.value.length
  formVisible.value = true
}

function openEdit(row: HouseholdVO) {
  editing.value = row
  form.name = row.name
  form.ancestorId = row.ancestorId
  form.intro = row.intro ?? ''
  form.sortOrder = row.sortOrder
  formVisible.value = true
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    if (editing.value) {
      await updateHousehold(editing.value.id, { ...form })
    } else {
      await createHousehold(props.familyId, { ...form })
    }
    ElMessage.success('保存成功')
    formVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: HouseholdVO) {
  const confirmed = await ElMessageBox.confirm(
    `确定删除分支「${row.name}」吗？分支为空才能删除。`,
    '删除分支',
    { type: 'warning' }
  ).catch(() => false)
  if (!confirmed) return
  await deleteHousehold(row.id)
  ElMessage.success('已删除')
  loadData()
}

function openAppoint(row: HouseholdVO) {
  appointTarget.value = row
  appointUserId.value = null
  appointVisible.value = true
}

async function handleAppoint() {
  if (!appointUserId.value || !appointTarget.value) {
    ElMessage.warning('请选择成员')
    return
  }
  saving.value = true
  try {
    await appointAdmin(props.familyId, appointUserId.value, appointTarget.value.id)
    ElMessage.success('已任命家庭管理员')
    appointVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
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

.card-head .count {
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
  .household-manage :deep(.el-table) {
    display: none;
  }
  .item-cards {
    display: block;
  }
}
</style>

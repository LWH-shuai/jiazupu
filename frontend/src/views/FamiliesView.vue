<template>
  <div class="families-page">
    <!-- 页头 banner -->
    <section class="antique-banner page-banner">
      <div class="page-container banner-inner">
        <div class="banner-title-wrap">
          <AntiqueSeal text="傳家" :size="44" />
          <div>
            <h2 class="banner-title">家族传承</h2>
            <p class="banner-sub">延续家风，记录每一位成员的故事</p>
          </div>
        </div>
        <div class="head-actions">
          <el-button @click="router.push('/join')">
            <el-icon><Key /></el-icon>&nbsp;凭邀请码加入
          </el-button>
          <el-button type="primary" @click="createDialogVisible = true">
            <el-icon><Plus /></el-icon>&nbsp;创建家族
          </el-button>
        </div>
      </div>
    </section>

    <div class="page-container families-body">

    <el-empty v-if="!loading && families.length === 0" description="还没有家族，创建一个专属家族或凭邀请码加入吧">
      <el-button type="primary" @click="createDialogVisible = true">创建我的家族</el-button>
    </el-empty>

    <div v-else class="family-grid">
      <el-card v-for="f in families" :key="f.id" shadow="hover" class="family-card" @click="router.push(`/family/${f.id}`)">
        <div class="card-cover" :style="f.coverUrl ? { backgroundImage: `url(${f.coverUrl})` } : {}">
          <span v-if="!f.coverUrl" class="cover-placeholder">{{ f.name.charAt(0) }}</span>
        </div>
        <div class="card-body">
          <div class="card-title">
            <span class="name">{{ f.name }}</span>
            <span class="member-count"><b>{{ f.personCount ?? 0 }}</b><i>位族人</i></span>
          </div>
          <div class="card-stats">
            <span class="stat"><b>{{ f.householdCount ?? 0 }}</b>个支派</span>
            <el-tag size="small" class="role-pill">{{ roleLabel(f.myRole) }}</el-tag>
          </div>
          <div v-if="f.householdName" class="card-sub">我的分支：{{ f.householdName }}</div>
          <div v-if="f.intro" class="card-intro">{{ f.intro }}</div>
        </div>
      </el-card>
    </div>
    </div>

    <!-- 创建家族对话框 -->
    <el-dialog v-model="createDialogVisible" title="创建我的家族" width="520px">
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="90px">
        <el-form-item label="家族名称" prop="name">
          <el-input v-model="createForm.name" placeholder="如：颍川陈氏" maxlength="100" />
        </el-form-item>
        <el-form-item label="姓氏" prop="surname">
          <el-input v-model="createForm.surname" placeholder="如：陈（选填）" maxlength="20" />
        </el-form-item>
        <el-form-item label="发源地" prop="originPlace">
          <el-input v-model="createForm.originPlace" placeholder="如：河南颍川（选填）" maxlength="100" />
        </el-form-item>
        <el-form-item label="家族简介" prop="intro">
          <el-input v-model="createForm.intro" type="textarea" :rows="3" placeholder="介绍你的家族（选填）" maxlength="5000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Key, Plus } from '@element-plus/icons-vue'
import { createFamily, getMyFamilies, type FamilySimpleVO } from '@/api/family'
import { roleLabel } from '@/utils/role'
import AntiqueSeal from '@/components/AntiqueSeal.vue'

const router = useRouter()

const loading = ref(false)
const families = ref<FamilySimpleVO[]>([])

const createDialogVisible = ref(false)
const creating = ref(false)
const createFormRef = ref<FormInstance>()
const createForm = reactive({ name: '', surname: '', originPlace: '', intro: '' })
const createRules: FormRules = {
  name: [{ required: true, message: '请输入家族名称', trigger: 'blur' }],
}

async function loadFamilies() {
  loading.value = true
  try {
    const res = await getMyFamilies()
    families.value = res.data
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) return
  creating.value = true
  try {
    const res = await createFamily({ ...createForm })
    ElMessage.success('家族创建成功，你已成为家族管理员')
    createDialogVisible.value = false
    router.push(`/family/${res.data.id}`)
  } finally {
    creating.value = false
  }
}

onMounted(loadFamilies)
</script>

<style scoped>
.page-banner {
  padding: 40px 0;
  margin-bottom: 8px;
}

.banner-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.banner-inner h2 {
  margin-bottom: 6px;
}

.banner-title-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
}

.head-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.head-actions :deep(.el-button:not(.el-button--primary)) {
  background: rgba(253, 249, 238, 0.92);
  border-color: var(--gold-border);
  color: #6f4a1e;
}

.families-body {
  padding-top: 24px;
  padding-bottom: 48px;
}

.family-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
}

.family-card {
  cursor: pointer;
  transition: transform 0.25s ease;
}

.family-card:hover {
  transform: translateY(-3px);
}

.family-card :deep(.el-card__body) {
  padding: 12px;
}

.card-cover {
  height: 160px;
  border-radius: 10px;
  background: var(--banner-grad);
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--gold-border);
}

.cover-placeholder {
  color: #f0dfb8;
  font-family: var(--font-kai);
  font-size: 40px;
  font-weight: 600;
}

.card-body {
  padding: 12px 6px 4px;
}

.card-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
}

.name {
  font-family: var(--font-kai);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 1px;
  color: var(--text-title);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.member-count {
  flex-shrink: 0;
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
}

.member-count b {
  font-family: var(--font-kai);
  font-size: 18px;
  font-weight: 700;
  color: var(--gold-500);
}

.member-count i {
  font-style: normal;
  font-size: 12px;
  color: var(--text-muted);
}

.card-stats {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.stat {
  font-size: 14px;
  color: var(--text-body);
}

.stat b {
  font-size: 16px;
  font-weight: 700;
  color: var(--gold-500);
  margin-right: 2px;
}

.role-pill {
  background: var(--gold-grad);
  color: #3a2a18;
  border: none;
  border-radius: 999px;
  font-weight: 600;
  letter-spacing: 1px;
}

.card-sub {
  color: var(--text-muted);
  font-size: 12px;
  margin-bottom: 6px;
}

.card-intro {
  color: var(--text-muted);
  font-size: 13px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

@media (max-width: 768px) {
  .banner-inner {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

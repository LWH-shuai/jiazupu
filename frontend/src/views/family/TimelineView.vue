<template>
  <div class="timeline-page">
    <!-- 筛选栏 -->
    <div class="toolbar">
      <el-select v-model="filters.householdId" placeholder="全部（含家族公共大事）" clearable style="width: 190px" @change="handleFilterChange">
        <el-option label="家族公共大事" :value="''" />
        <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
      </el-select>
      <el-input
        v-model="yearInput"
        placeholder="年份"
        clearable
        inputmode="numeric"
        maxlength="4"
        style="width: 190px"
        @input="onYearFilterInput"
      >
        <template #prefix><el-icon><Calendar /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="openSubmit">
        <el-icon><EditPen /></el-icon>&nbsp;投稿大事记
      </el-button>
    </div>

    <!-- 年份锚点导航：点击按年份跳转（再点取消），有记录的年份才显示 -->
    <div v-if="yearAnchors.length" class="year-anchor-bar">
      <span class="anchor-label">按年份</span>
      <el-tag
        v-for="y in yearAnchors"
        :key="y"
        class="year-anchor"
        type="warning"
        :effect="filters.year === y ? 'dark' : 'plain'"
        @click="jumpToYear(y)"
      >
        {{ y }}
      </el-tag>
    </div>

    <!-- 时间线 -->
    <div v-loading="loading" class="timeline-list">
      <el-empty v-if="!loading && events.length === 0" :description="emptyText">
        <el-button v-if="hasFilter" link type="primary" @click="clearFilters">清除筛选，查看全部</el-button>
      </el-empty>
      <el-timeline v-else>
        <el-timeline-item
          v-for="e in events"
          :key="e.id"
          placement="top"
          :type="timelineColor(e.category)"
        >
          <el-card shadow="hover" class="event-card" @click="openDetail(e)">
            <el-image
              v-if="e.coverUrl"
              :src="e.coverUrl"
              fit="cover"
              class="event-cover"
              lazy
              preview-teleported
              hide-on-click-modal
              @click.stop
            />
            <h3 class="event-title">{{ e.title }}</h3>
            <div class="event-meta">
              <span class="event-time">{{ dateText(e) }}</span>
              <el-tag v-if="e.householdName" size="small">{{ e.householdName }}</el-tag>
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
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

    <!-- 事件详情对话框 -->
    <el-dialog v-model="detailVisible" :title="currentEvent?.title" width="560px" class="timeline-detail-dialog">
      <el-image
        v-if="currentEvent?.coverUrl"
        :src="currentEvent.coverUrl"
        :preview-src-list="[currentEvent.coverUrl]"
        preview-teleported
        hide-on-click-modal
        fit="cover"
        class="detail-cover"
      />
      <el-descriptions v-if="currentEvent" :column="1" border size="small">
        <el-descriptions-item v-if="currentEvent.category" label="分类">
          {{ currentEvent.category }}
        </el-descriptions-item>
        <el-descriptions-item v-if="currentEvent.householdName" label="所属分支">
          {{ currentEvent.householdName }}
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">
          {{ currentEvent.eventDateDesc || (currentEvent.sortYear ? String(currentEvent.sortYear) : '年代不详') }}
        </el-descriptions-item>
        <el-descriptions-item v-if="currentEvent.endDateDesc" label="结束时间">
          {{ currentEvent.endDateDesc }}
        </el-descriptions-item>
      </el-descriptions>
      <div v-if="currentEvent?.tags" class="detail-tags">
        <el-tag v-for="t in tagList(currentEvent.tags)" :key="t" size="small" type="warning" effect="plain">
          {{ t }}
        </el-tag>
      </div>
      <div v-if="currentEvent?.content" class="detail-content">{{ currentEvent.content }}</div>
      <p v-if="currentEvent?.submitterName" class="detail-submitter">记录人：{{ currentEvent.submitterName }}</p>

      <!-- 点赞 + 楼中楼评论 -->
      <CommentSection
        v-if="currentEvent"
        :family-id="familyId"
        target-type="timeline_event"
        :target-id="currentEvent.id"
      />
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button
          v-if="familyStore.isFamilyAdmin"
          type="danger"
          @click="currentEvent && handleDelete(currentEvent)"
        >
          删除
        </el-button>
      </template>
    </el-dialog>

    <!-- 投稿对话框 -->
    <el-dialog v-model="dialogVisible" title="投稿家族大事记" width="520px" class="timeline-submit-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="如：举族迁居新址" maxlength="200" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属分支">
          <el-select v-model="form.householdId" placeholder="家族公共大事（可选）" clearable style="width: 100%">
            <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker
            v-model="form.eventDateDesc"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择开始时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker
            v-model="form.endDateDesc"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="时间段事件选填"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="年份">
          <el-input
            :model-value="form.sortYear ?? ''"
            inputmode="numeric"
            maxlength="4"
            placeholder="如 2026，选填（用于年份筛选）"
            @input="onFormYearInput"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：迁徙,抗战（选填）" maxlength="200" />
        </el-form-item>
        <el-form-item label="事件封面">
          <div class="cover-upload">
            <div class="cover-upload-bar">
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                accept=".jpg,.jpeg,.png,.webp"
                :on-change="handleCoverChange"
              >
                <el-button :loading="coverUploading">
                  {{ form.coverKey ? '更换封面' : '上传封面' }}
                </el-button>
              </el-upload>
              <span v-if="!coverPreviewUrl" class="cover-hint">选填，展示在时间轴卡片顶部</span>
            </div>
            <div v-if="coverPreviewUrl" class="cover-preview">
              <el-image :src="coverPreviewUrl" fit="cover" class="cover-img" />
              <el-button link type="danger" @click="removeCover">移除封面</el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="事件详情">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="事件的来龙去脉（选填）" maxlength="10000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交投稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { EditPen, Calendar } from '@element-plus/icons-vue'
import {
  deleteTimelineEvent,
  getTimeline,
  getTimelineYears,
  submitTimelineEvent,
  type TimelineEventVO,
} from '@/api/timeline'
import { getHouseholds } from '@/api/household'
import type { HouseholdVO } from '@/api/family'
import { uploadFile as uploadFileApi } from '@/api/file'
import { useFamilyStore } from '@/stores/family'
import CommentSection from '@/components/CommentSection.vue'

const route = useRoute()
const familyStore = useFamilyStore()
const familyId = computed(() => route.params.familyId as string)

const categories = ['迁徙', '祭祖', '喜事', '变故', '分支发展', '寿辰', '其他']

const loading = ref(false)
const events = ref<TimelineEventVO[]>([])
const households = ref<HouseholdVO[]>([])
const pageNo = ref(1)
const pageSize = 20
const total = ref(0)
const filters = reactive({ householdId: null as string | null, year: null as number | null })

// 筛选年份输入框的绑定值（字符串），转换为数字后再参与查询
const yearInput = ref('')
function onYearFilterInput(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 4)
  yearInput.value = digits
  filters.year = digits === '' ? null : Number(digits)
}

// 表单年份输入（如 2026），只允许数字
function onFormYearInput(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 4)
  form.sortYear = digits === '' ? null : Number(digits)
}

// 空状态文案：筛选无结果与真空记录区分开
const hasFilter = computed(() => !!(filters.householdId || filters.year))
const emptyText = computed(() =>
  hasFilter.value ? '当前筛选条件下没有找到大事记录' : '还没有记录，投稿第一条家族大事吧'
)
function clearFilters() {
  filters.householdId = null
  filters.year = null
  yearInput.value = ''
  pageNo.value = 1
  reload()
}

// ---------------- 年份锚点导航 ----------------
const yearAnchors = ref<number[]>([])

async function loadYears() {
  try {
    const res = await getTimelineYears(familyId.value)
    yearAnchors.value = res.data
  } catch {
    yearAnchors.value = []
  }
}

/** 点击年份锚点：按年份筛选；再次点击同一年份取消（刷新由 watch(filters.year) 统一驱动） */
function jumpToYear(y: number) {
  if (filters.year === y) {
    filters.year = null
    yearInput.value = ''
  } else {
    filters.year = y
    yearInput.value = String(y)
  }
}

const dialogVisible = ref(false)
const submitting = ref(false)
const formRef = ref<FormInstance>()
const form = reactive({
  title: '',
  category: '其他',
  householdId: null as string | null,
  eventDateDesc: '',
  endDateDesc: '',
  sortYear: null as number | null,
  tags: '',
  content: '',
  coverKey: null as string | null,
})
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
}

const coverUploading = ref(false)
const coverPreviewUrl = ref('')

function openSubmit() {
  // 每次打开完全重置上次输入（弹窗连续开合不残留）
  form.title = ''
  form.category = '其他'
  form.householdId = null
  form.eventDateDesc = ''
  form.endDateDesc = ''
  form.sortYear = null
  form.tags = ''
  form.content = ''
  form.coverKey = null
  coverPreviewUrl.value = ''
  dialogVisible.value = true
}

async function handleCoverChange(file: UploadFile) {
  if (file.status !== 'ready') return
  const raw = file.raw
  if (!raw) return
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('封面图片大小不能超过 5MB')
    return
  }
  coverUploading.value = true
  try {
    const res = await uploadFileApi(raw, 'timeline', familyId.value, 'image')
    form.coverKey = res.storageKey
    coverPreviewUrl.value = res.accessUrl
  } finally {
    coverUploading.value = false
  }
}

function removeCover() {
  form.coverKey = null
  coverPreviewUrl.value = ''
}

const detailVisible = ref(false)
const currentEvent = ref<TimelineEventVO | null>(null)

function tagList(tags: string | null): string[] {
  return tags ? tags.split(/[,，]/).map((t) => t.trim()).filter(Boolean) : []
}

function openDetail(e: TimelineEventVO) {
  currentEvent.value = e
  detailVisible.value = true
}

function dateText(e: TimelineEventVO): string {
  const start = e.eventDateDesc || (e.sortYear ? String(e.sortYear) : '')
  if (start && e.endDateDesc) return `${start} ~ ${e.endDateDesc}`
  return start || '年代不详'
}

function timelineColor(category: string | null): 'primary' | 'success' | 'warning' | 'danger' | 'info' {
  switch (category) {
    case '喜事':
      return 'success'
    case '变故':
      return 'danger'
    case '祭祖':
      return 'warning'
    default:
      return 'primary'
  }
}

/** 年份变化自动刷新（输入、删除、清空、锚点跳转统一走这里）；防抖避免逐位输入时多次请求 */
let yearWatchTimer: number | undefined
watch(() => filters.year, () => {
  window.clearTimeout(yearWatchTimer)
  yearWatchTimer = window.setTimeout(() => {
    pageNo.value = 1
    reload()
  }, 300)
})

function handleFilterChange() {
  pageNo.value = 1
  reload()
}

/** 列表请求序号：筛选/翻页快速切换时丢弃过期响应，防止旧结果覆盖新结果 */
let reloadSeq = 0

async function reload() {
  const my = ++reloadSeq
  loading.value = true
  try {
    const householdParam = filters.householdId === '' ? undefined : filters.householdId ?? undefined
    const res = await getTimeline(familyId.value, {
      householdId: filters.householdId === '' ? null : filters.householdId,
      year: filters.year,
      pageNo: pageNo.value,
      pageSize,
    })
    // 家族公共大事筛选：householdId=null 语义后端按 null 传（全部）；「公共大事」单独筛选暂以 null 表示全部
    void householdParam
    if (my !== reloadSeq) return // 已发出更新的请求，丢弃本次过期结果
    events.value = res.data.list
    total.value = res.data.total
  } finally {
    if (my === reloadSeq) loading.value = false
  }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await submitTimelineEvent(familyId.value, { ...form })
    ElMessage.success('投稿已提交，等待家族管理员审核')
    dialogVisible.value = false
    formRef.value?.resetFields()
    form.coverKey = null
    coverPreviewUrl.value = ''
    reload()
    loadYears() // 投稿可能改变列表/年份分布，异步刷新年份锚点（不阻塞）
  } finally {
    submitting.value = false
  }
}

async function handleDelete(e: TimelineEventVO) {
  const confirmed = await ElMessageBox.confirm(`确定删除「${e.title}」吗？`, '删除事件', { type: 'warning' }).catch(
    () => false
  )
  if (!confirmed) return
  await deleteTimelineEvent(familyId.value, e.id)
  ElMessage.success('已删除')
  detailVisible.value = false
  reload()
  loadYears() // 删除后年份锚点可能减少，异步刷新（不阻塞）
}

onMounted(async () => {
  // 分支数据加载失败不阻断列表展示：提示后仍执行 loadYears/reload
  try {
    const res = await getHouseholds(familyId.value)
    households.value = res.data
  } catch {
    ElMessage.error('加载分支数据失败，请刷新重试')
  }
  loadYears()
  reload()
})
</script>

<style scoped>
.timeline-page {
  padding-bottom: 24px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.toolbar .el-button {
  margin-left: auto;
}

/* 年份锚点导航 */
.year-anchor-bar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 14px;
}

.year-anchor-bar .anchor-label {
  font-size: 13px;
  color: #8a7a63;
}

.year-anchor {
  cursor: pointer;
}

.timeline-list {
  min-height: 200px;
}

.timeline-list :deep(.el-timeline-item__timestamp) {
  font-family: var(--font-kai);
  color: var(--gold-500);
  font-size: 14px;
  letter-spacing: 1px;
}

.event-card {
  cursor: pointer;
  margin-bottom: 4px;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.event-card:hover {
  transform: translateY(-1px);
}

.event-cover {
  width: 100%;
  height: 150px;
  border-radius: 8px;
  display: block;
  margin-bottom: 8px;
  cursor: zoom-in;
}

.detail-cover {
  width: 100%;
  max-height: 300px;
  border-radius: 8px;
  display: block;
  margin-bottom: 12px;
  cursor: zoom-in;
}

.cover-upload-bar {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cover-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.cover-preview {
  margin-top: 8px;
}

.cover-preview .cover-img {
  width: 100%;
  max-width: 320px;
  height: 140px;
  border-radius: 8px;
  display: block;
}

.cover-preview .el-button {
  margin-top: 4px;
}

.event-title {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 16px;
  letter-spacing: 1px;
  margin: 0 0 6px;
}

.event-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  color: var(--text-muted);
  font-size: 13px;
}

.event-time {
  color: var(--gold-500);
}

.detail-content {
  margin-top: 16px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--text-body);
  white-space: pre-wrap;
  word-break: break-word;
  overflow-wrap: anywhere;
}

.detail-submitter {
  margin-top: 12px;
  color: var(--text-muted);
  font-size: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

/* 移动端：筛选控件占满整行，按钮置底 */
@media (max-width: 768px) {
  .toolbar .el-select {
    width: 100% !important;
  }
  .toolbar .el-button {
    width: 100%;
    margin-left: 0;
  }
}
.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
}

.like-bar {
  margin-top: 12px;
}

.comment-section {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--gold-border);
}

.comment-title {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 14px;
  margin: 0 0 8px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 240px;
  overflow-y: auto;
}

.comment-item {
  display: flex;
  gap: 8px;
}

.comment-body {
  flex: 1;
  min-width: 0;
}

.comment-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.comment-head .cname {
  font-size: 13px;
  color: var(--text-title);
}

.comment-head .ctime {
  font-size: 12px;
  color: var(--text-muted);
}

.comment-body .ctext {
  margin: 2px 0 0;
  font-size: 13px;
  color: var(--text-body);
  overflow-wrap: anywhere;
}

.comment-empty {
  color: var(--text-muted);
  font-size: 13px;
  margin: 0 0 8px;
}

.comment-input {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

/* 移动端：详情弹窗内容不再横向溢出 */
@media (max-width: 768px) {
  .detail-content,
  .comment-body .ctext {
    overflow-wrap: anywhere;
  }

  /* 投稿/详情弹窗手机全宽化 */
  .timeline-detail-dialog,
  .timeline-submit-dialog {
    width: 94% !important;
  }
}
</style>

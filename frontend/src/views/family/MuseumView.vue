<template>
  <div class="museum-page">
    <!-- 筛选栏 -->
    <div class="toolbar">
      <el-select v-model="filters.type" placeholder="全部类型" clearable style="width: 130px" @change="handleFilterChange">
        <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
      </el-select>
      <el-select v-model="filters.householdId" placeholder="全部分支" clearable style="width: 150px" @change="handleFilterChange">
        <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
      </el-select>
      <el-input
        v-model="yearInput"
        placeholder="年份"
        clearable
        inputmode="numeric"
        maxlength="4"
        style="width: 150px"
        @input="onYearFilterInput"
      >
        <template #prefix><el-icon><Calendar /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="openSubmit">
        <el-icon><Upload /></el-icon>&nbsp;上传藏品
      </el-button>
    </div>

    <!-- 藏品网格 -->
    <div v-loading="loading" class="museum-grid">
      <el-empty v-if="!loading && items.length === 0" :description="emptyText">
        <el-button v-if="hasFilter" link type="primary" @click="clearFilters">清除筛选，查看全部</el-button>
      </el-empty>
      <el-card v-for="item in items" :key="item.id" shadow="hover" class="item-card" @click="openDetail(item)">
        <div class="thumb">
          <template v-if="firstMedia(item)?.fileType === 'image'">
            <el-image :src="firstMedia(item)!.accessUrl" fit="cover" class="thumb-img" lazy />
          </template>
          <template v-else-if="firstMedia(item)?.fileType === 'video'">
            <!-- 展示优先级：封面 > 视频第一帧 > 占位图 -->
            <el-image v-if="item.coverUrl" :src="item.coverUrl" fit="cover" class="thumb-img" lazy />
            <video
              v-else-if="!videoThumbFailed[item.id]"
              :src="firstMedia(item)!.accessUrl + '#t=0.1'"
              class="thumb-video"
              preload="metadata"
              muted
              @error="videoThumbFailed[item.id] = true"
            ></video>
            <div v-else class="thumb-placeholder">
              <el-icon :size="40" color="#a67c52"><VideoCamera /></el-icon>
            </div>
          </template>
          <template v-else>
            <div class="thumb-placeholder">
              <el-icon :size="40" color="#a67c52"><Microphone v-if="firstMedia(item)?.fileType === 'audio'" /><Document v-else /></el-icon>
            </div>
          </template>
          <span class="type-tag">{{ typeLabel(item.type) }}</span>
        </div>
        <div class="item-body">
          <h3>{{ item.title }}</h3>
          <div class="item-meta">
            <span v-if="item.sortYear">{{ item.sortYear }} 年</span>
            <span v-if="item.householdName">{{ item.householdName }}</span>
            <span>{{ item.viewCount }} 次浏览</span>
          </div>
          <p v-if="item.description" class="item-desc">{{ item.description }}</p>
        </div>
      </el-card>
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

    <!-- 详情弹窗（B 站风格：播放器 + 信息 + 评论区） -->
    <el-dialog
      v-model="detailVisible"
      width="880px"
      top="4vh"
      destroy-on-close
      class="museum-detail-dialog"
      @close="onDetailClose"
    >
      <div v-if="detail" class="bili-detail">
        <!-- 播放器区（大播放框 + 选集列表） -->
        <div class="player-zone">
          <div v-if="detail.media?.length" class="player-main">
            <template v-if="currentMedia">
              <video
                v-if="currentMedia.fileType === 'video'"
                :key="currentMedia.id"
                :src="currentMedia.accessUrl"
                controls
                preload="metadata"
                class="player-video"
              ></video>
              <el-image
                v-else-if="currentMedia.fileType === 'image'"
                :key="currentMedia.id"
                :src="currentMedia.accessUrl"
                fit="contain"
                class="player-img"
                :preview-src-list="[currentMedia.accessUrl]"
                hide-on-click-modal
              />
              <div v-else-if="currentMedia.fileType === 'audio'" class="player-block player-audio">
                <el-icon :size="46" color="#a67c52"><Microphone /></el-icon>
                <p class="player-audio-title">{{ currentTitle }}</p>
                <audio :src="currentMedia.accessUrl" controls class="media-audio"></audio>
              </div>
              <div v-else class="player-block player-doc">
                <a :href="currentMedia.accessUrl" target="_blank" rel="noopener" class="pdf-link">
                  <el-icon><Document /></el-icon>&nbsp;查看文档
                </a>
              </div>
            </template>
          </div>
          <!-- 选集标题列表（B 站右侧选集栏） -->
          <div v-if="detail.media?.length > 1" class="playlist">
            <div class="playlist-title">选集（{{ detail.media.length }}）</div>
            <div class="playlist-items">
              <div
                v-for="(m, idx) in detail.media"
                :key="m.id"
                class="playlist-item"
                :class="{ active: idx === currentMediaIndex }"
                @click="currentMediaIndex = idx"
              >
                <el-icon class="ptype">
                  <VideoCamera v-if="m.fileType === 'video'" />
                  <Microphone v-else-if="m.fileType === 'audio'" />
                  <Document v-else-if="m.fileType === 'pdf'" />
                  <Picture v-else />
                </el-icon>
                <span class="ptitle" :title="mediaTitle(m, idx)">{{ mediaTitle(m, idx) }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 标题与数据栏 -->
        <div class="bili-head">
          <div class="bili-title">
            <h2>{{ detail.title }}</h2>
            <div class="bili-meta">
              <span><el-icon><View /></el-icon>{{ detail.viewCount }}</span>
              <span v-if="detail.sortYear">{{ detail.sortYear }} 年</span>
              <span v-if="detail.householdName">{{ detail.householdName }}</span>
              <span v-if="detail.submitterName">上传人：{{ detail.submitterName }}</span>
            </div>
          </div>
          <div class="bili-actions">
            <el-button v-if="familyStore.isFamilyAdmin" size="small" type="danger" plain @click="handleDelete(detail)">
              删除藏品
            </el-button>
          </div>
        </div>

        <!-- 标签 -->
        <div v-if="detail.tags" class="detail-tags">
          <el-tag v-for="t in tagList(detail.tags)" :key="t" size="small" type="warning" effect="plain">
            {{ t }}
          </el-tag>
        </div>

        <!-- 简介区 -->
        <div v-if="detail.description" class="bili-desc">
          <h4>背后故事</h4>
          <p>{{ detail.description }}</p>
        </div>

        <!-- 点赞 + 楼中楼评论 -->
        <CommentSection
          v-if="detail"
          :family-id="familyId"
          target-type="museum_item"
          :target-id="detail.id"
        />
      </div>
    </el-dialog>

    <!-- 上传对话框 -->
    <el-dialog v-model="submitVisible" title="上传藏品" width="560px" class="museum-submit-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="藏品类型" prop="type">
          <el-select v-model="form.type" style="width: 100%">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="藏品名称" prop="title">
          <el-input v-model="form.title" placeholder="如：曾祖父手写家书" maxlength="200" />
        </el-form-item>
        <el-form-item label="年代">
          <el-input
            :model-value="form.sortYear ?? ''"
            inputmode="numeric"
            maxlength="4"
            placeholder="如 2026，选填"
            @input="onFormYearInput"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：家书,抗战（选填）" maxlength="200" />
        </el-form-item>
        <el-form-item label="归档分支">
          <el-select v-model="form.householdId" clearable placeholder="选填" style="width: 100%">
            <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="文件类型" prop="uploadType">
          <el-radio-group v-model="form.uploadType">
            <el-radio-button value="image">照片</el-radio-button>
            <el-radio-button value="video">视频</el-radio-button>
            <el-radio-button value="audio">音频</el-radio-button>
            <el-radio-button value="pdf">文档</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="文件" prop="files">
          <el-upload
            v-model:file-list="fileList"
            :auto-upload="false"
            multiple
            :accept="acceptByType"
            :limit="9"
            :on-change="handleFileChange"
            class="media-upload"
          >
            <el-button>选择文件</el-button>
            <template #tip>
              <div class="el-upload__tip">{{ uploadTip }}</div>
            </template>
            <template #file="{ file }">
              <div class="upload-file-row">
                <img v-if="file.url" :src="file.url" class="file-thumb" alt="" />
                <el-icon v-else :size="22" color="#a67c52"><Document /></el-icon>
                <span class="fname" :title="file.name">{{ file.name }}</span>
                <!-- @keydown.stop：阻止键盘事件冒泡到 el-upload 列表项，
                     否则在标题框按 Backspace/Delete 会触发 el-upload 默认的"删除文件"行为 -->
                <el-input
                  v-model="mediaTitles[file.uid]"
                  size="small"
                  placeholder="标题（选填）"
                  maxlength="200"
                  class="title-input"
                  @keydown.stop
                />
                <!-- 移除按钮：独立放在行尾，避免误触；点击后从待上传列表移除该文件 -->
                <el-icon class="file-remove" title="移除此文件" @click="removeByUid(file.uid)">
                  <Close />
                </el-icon>
              </div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item v-if="form.uploadType === 'video'" label="封面图">
          <el-upload
            v-model:file-list="coverFileList"
            :auto-upload="false"
            :limit="1"
            accept=".jpg,.jpeg,.png,.webp"
            list-type="picture"
          >
            <el-button>选择封面（可选）</el-button>
            <template #tip>
              <div class="el-upload__tip">展示时优先使用封面；未上传则尝试显示视频第一帧</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item label="背后故事">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="这件藏品的来历与故事（选填）" maxlength="10000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="submitVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">提交投稿</el-button>
      </template>
    </el-dialog>
    <!-- 上传进度对话框：全程旋转提示（后端中转模式转存耗时无法精确计量，不用百分比避免"卡住"假死感） -->
    <el-dialog
      v-model="uploadProgressVisible"
      title="正在上传藏品"
      width="360px"
      :close-on-click-modal="false"
      :close-on-press-escape="false"
      :show-close="false"
    >
      <div class="saving-box">
        <el-icon class="saving-spin"><Loading /></el-icon>
        <p>{{ uploadSaving ? '文件已上传，正在保存到服务器…' : `正在上传` }}</p>
        <p class="saving-tip">大文件可能需要一到几分钟，请勿关闭页面</p>
      </div>
      <template #footer>
        <el-button :disabled="uploadSaving" @click="cancelUpload">取消上传</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadUserFile, type UploadRawFile } from 'element-plus'
import { Calendar, Close, Document, Loading, Microphone, Picture, Upload, VideoCamera, View } from '@element-plus/icons-vue'
import {
  deleteMuseumItem,
  getMuseumItemDetail,
  getMuseumItems,
  submitMuseumItem,
  type MuseumItemVO,
} from '@/api/museum'
import { uploadFile } from '@/api/file'
import { getHouseholds } from '@/api/household'
import type { HouseholdVO } from '@/api/family'
import { useFamilyStore } from '@/stores/family'
import CommentSection from '@/components/CommentSection.vue'

const route = useRoute()
const familyStore = useFamilyStore()
const familyId = computed(() => route.params.familyId as string)

const typeOptions = [
  { value: 'photo', label: '老照片' },
  { value: 'scan', label: '家谱文献' },
  { value: 'letter', label: '家书信件' },
  { value: 'object', label: '老物件' },
  { value: 'certificate', label: '证件文书' },
  { value: 'honor', label: '荣誉纪念' },
  { value: 'audio', label: '口述录音' },
  { value: 'video', label: '影像记录' },
  { value: 'other', label: '其他' },
]

function typeLabel(type: string): string {
  return typeOptions.find((t) => t.value === type)?.label ?? type
}

const loading = ref(false)
const items = ref<MuseumItemVO[]>([])
const households = ref<HouseholdVO[]>([])
const pageNo = ref(1)
const pageSize = 12
const total = ref(0)
const filters = reactive({ type: '' as string, householdId: null as string | null, year: null as number | null })

// 筛选年份输入框的绑定值（字符串），转换为数字后再参与查询
const yearInput = ref('')
function onYearFilterInput(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 4)
  yearInput.value = digits
  filters.year = digits === '' ? null : Number(digits)
}

// 表单年代输入（如 2026），只允许数字
function onFormYearInput(value: string) {
  const digits = value.replace(/\D/g, '').slice(0, 4)
  form.sortYear = digits === '' ? null : Number(digits)
}

// 空状态文案：筛选无结果与真空馆藏区分开
const hasFilter = computed(() => !!(filters.type || filters.householdId || filters.year))
const emptyText = computed(() =>
  hasFilter.value ? '当前筛选条件下没有找到藏品' : '博物馆还是空的，上传第一件家藏吧'
)
function clearFilters() {
  filters.type = ''
  filters.householdId = null
  filters.year = null
  yearInput.value = ''
  pageNo.value = 1
  reload()
}

function firstMedia(item: MuseumItemVO) {
  return item.media[0]
}

/** 视频第一帧加载失败的藏品 id 集合（不再展示视频预览，降级为占位图） */
const videoThumbFailed = reactive<Record<string, boolean>>({})

const detailVisible = ref(false)
const detail = ref<MuseumItemVO | null>(null)
/** 当前选集下标（B 站播放框联动） */
const currentMediaIndex = ref(0)

const currentMedia = computed(() => detail.value?.media?.[currentMediaIndex.value] ?? null)

const currentTitle = computed(() => {
  if (!currentMedia.value) return ''
  return mediaTitle(currentMedia.value, currentMediaIndex.value)
})

/** 选集标题：文件标题优先，否则藏品标题+序号兜底 */
function mediaTitle(m: { title?: string | null }, idx: number): string {
  return m.title || `${detail.value?.title ?? '藏品'}·${idx + 1}`
}

function tagList(tags: string | null): string[] {
  return tags ? tags.split(/[,，]/).map((t) => t.trim()).filter(Boolean) : []
}

const submitVisible = ref(false)
const submitting = ref(false)
// ---------------- 上传进度（大文件如 1GB 视频，可取消） ----------------
const uploadProgressVisible = ref(false)
const uploadFileName = ref('')
/** true = 字节已传完，服务器转存/落库中（旋转提示阶段，不可取消） */
const uploadSaving = ref(false)
let uploadAbort: AbortController | null = null

function cancelUpload() {
  uploadAbort?.abort()
}

const formRef = ref<FormInstance>()
const fileList = ref<UploadUserFile[]>([])
const coverFileList = ref<UploadUserFile[]>([])
/** 每个待上传文件的选集标题（key 为文件 uid） */
const mediaTitles = ref<Record<string, string>>({})
const form = reactive({
  type: 'photo',
  title: '',
  sortYear: null as number | null,
  tags: '',
  householdId: null as string | null,
  description: '',
  /** 上传文件的类别，由用户显式选择，不再自动识别 */
  uploadType: 'image',
})

/** 各类别允许的扩展名（与上传弹窗 accept 一致） */
const acceptMap: Record<string, string> = {
  image: '.jpg,.jpeg,.png,.webp,.gif',
  video: '.mp4',
  audio: '.mp3,.m4a,.wav',
  pdf: '.pdf',
}

const acceptByType = computed(() => acceptMap[form.uploadType] ?? '')

/** 各文件类别的上传大小上限（MB），与后端/存储配置一致 */
const SIZE_LIMIT_MB: Record<string, number> = {
  image: 5,
  video: 1024,
  audio: 100,
  pdf: 50,
}

const uploadTip = computed(() => ({
  image: '支持 jpg/png/webp/gif，单个不超过 5MB，最多 9 张',
  video: '支持 mp4 视频，单个不超过 1GB，最多 9 个',
  audio: '支持 mp3/m4a/wav 音频（口述史录音），单个不超过 100MB',
  pdf: '支持 pdf 文档，单个不超过 50MB',
}[form.uploadType] ?? '任意文件，视频不超过 1GB，图片 5MB，音频 100MB，文档 50MB'))

/** 选择文件时校验：重复文件（同名单同大小）拦截 + 大小限制拦截 */
function handleFileChange(file: { uid: number; name: string; size?: number; status: string }, files: Array<{ uid: number; name: string; size?: number; raw?: File }>) {
  if (file.status !== 'ready') return
  // 重复校验：与列表中其他文件同名单同大小视为重复
  const dup = files.find((f) => f.uid !== file.uid && f.name === file.name && f.size === file.size)
  if (dup) {
    removeByUid(file.uid)
    ElMessage.warning(`文件「${file.name}」已存在，不允许重复上传`)
    return
  }
  // 大小校验
  const limit = SIZE_LIMIT_MB[form.uploadType]
  if (limit && file.size && file.size > limit * 1024 * 1024) {
    removeByUid(file.uid)
    ElMessage.warning(`文件「${file.name}」超过 ${limit}MB 限制`)
  }
}

/** 从已选列表移除指定文件（含其标题记录） */
function removeByUid(uid: number) {
  const idx = fileList.value.findIndex((f) => f.uid === uid)
  if (idx >= 0) {
    fileList.value.splice(idx, 1)
    delete mediaTitles.value[uid]
  }
}

// 切换文件类型时清空已选文件，避免类型与文件不匹配
watch(() => form.uploadType, () => {
  fileList.value = []
})
const rules: FormRules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入藏品名称', trigger: 'blur' }],
}

/** 年份变化自动刷新（输入、删除、清空统一走这里）；防抖避免逐位输入时多次请求 */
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
    const res = await getMuseumItems(familyId.value, {
      type: filters.type || undefined,
      householdId: filters.householdId,
      year: filters.year,
      pageNo: pageNo.value,
      pageSize,
    })
    if (my !== reloadSeq) return // 已发出更新的请求，丢弃本次过期结果
    items.value = res.data.list
    total.value = res.data.total
  } finally {
    if (my === reloadSeq) loading.value = false
  }
}

async function openDetail(item: MuseumItemVO) {
  const res = await getMuseumItemDetail(familyId.value, item.id)
  detail.value = res.data
  currentMediaIndex.value = 0
  detailVisible.value = true
}

function openSubmit() {
  fileList.value = []
  coverFileList.value = []
  mediaTitles.value = {}
  form.uploadType = 'image'
  // resetFields 只覆盖带 prop 的字段，年代/标签/分支/故事描述手动重置
  form.sortYear = null
  form.tags = ''
  form.householdId = null
  form.description = ''
  formRef.value?.resetFields()
  submitVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  const files = fileList.value.map((f) => f.raw).filter((f): f is UploadRawFile => !!f)
  if (files.length === 0) {
    ElMessage.warning('请至少选择一个文件')
    return
  }
  // 校验所选文件与「文件类型」一致（other 类型不限扩展名）
  const allowedExts = acceptMap[form.uploadType]?.split(',') ?? []
  const mismatched = allowedExts.length > 0 && files.some((f) => !allowedExts.some((ext) => f.name.toLowerCase().endsWith(ext)))
  if (mismatched) {
    ElMessage.warning('所选文件与文件类型不符，请重新选择')
    return
  }
  const coverFile = form.uploadType === 'video'
    ? coverFileList.value.map((f) => f.raw).find((f): f is UploadRawFile => !!f)
    : undefined
  submitting.value = true
  try {
    // 先上传文件（带显式类别），再提交藏品表单；每项可带选集标题
    // 大文件（1GB 视频）上传时显示旋转进度提示，可取消
    const media: { storageKey: string; title?: string }[] = []
    const uploadFiles = fileList.value.filter((f) => f.raw)
    uploadProgressVisible.value = true
    uploadAbort = new AbortController()
    let coverKey: string | undefined
    try {
      for (const file of uploadFiles) {
        uploadFileName.value = file.name
        const res = await uploadFile(file.raw!, 'museum', familyId.value, form.uploadType, {
          signal: uploadAbort.signal,
        })
        const title = file.uid != null ? mediaTitles.value[file.uid]?.trim() : undefined
        media.push({ storageKey: res.storageKey, title: title || undefined })
      }
      // 上传视频封面（可选）
      if (coverFile) {
        uploadFileName.value = coverFile.name
        const coverRes = await uploadFile(coverFile, 'museum', familyId.value, 'image', {
          signal: uploadAbort.signal,
        })
        coverKey = coverRes.storageKey
      }
    } catch (e) {
      const aborted = uploadAbort?.signal.aborted ?? false
      uploadProgressVisible.value = false
      uploadAbort = null
      if (aborted) {
        ElMessage.info('已取消上传')
        return
      }
      throw e
    }
    // 字节上传全部完成：切换为"服务器保存中"旋转提示（转存无法精确计量），落库后关闭
    uploadSaving.value = true
    uploadFileName.value = ''
    try {
      await submitMuseumItem(familyId.value, {
        type: form.type,
        title: form.title,
        description: form.description,
        sortYear: form.sortYear,
        tags: form.tags || undefined,
        householdId: form.householdId,
        media,
        coverKey,
      })
    } finally {
      uploadSaving.value = false
      uploadProgressVisible.value = false
      uploadAbort = null
    }
    ElMessage.success('藏品已提交，等待家族管理员审核')
    submitVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(item: MuseumItemVO) {
  const confirmed = await ElMessageBox.confirm(`确定删除藏品「${item.title}」吗？`, '删除藏品', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  await deleteMuseumItem(familyId.value, item.id)
  ElMessage.success('已删除')
  detailVisible.value = false
  reload()
}

// ---------------- 详情弹窗 ----------------
/** 详情弹窗关闭：清空当前详情 */
function onDetailClose() {
  detail.value = null
}

onMounted(async () => {
  // 分支数据加载失败不阻断列表展示：提示后仍执行 reload
  try {
    const res = await getHouseholds(familyId.value)
    households.value = res.data
  } catch {
    ElMessage.error('加载分支数据失败，请刷新重试')
  }
  reload()
})
</script>

<style scoped>
.museum-page {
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

.museum-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 16px;
  min-height: 200px;
}

.item-card {
  cursor: pointer;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.item-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(90, 60, 20, 0.14);
}

.item-card :deep(.el-card__body) {
  padding: 0;
}

.thumb {
  position: relative;
  height: 160px;
  background: #f0e7d8;
  overflow: hidden;
  border-bottom: 1px solid var(--gold-border);
}

.thumb-img {
  width: 100%;
  height: 100%;
}

.thumb-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  pointer-events: none;
  background: #1f1a15;
}

.thumb-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.type-tag {
  position: absolute;
  top: 8px;
  right: 8px;
  background: rgba(43, 29, 16, 0.78);
  color: #ecd39e;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
  border: 1px solid rgba(212, 169, 94, 0.4);
}

.item-body {
  padding: 12px 14px;
}

.item-body h3 {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 15px;
  letter-spacing: 1px;
  margin-bottom: 6px;
}

.item-meta {
  display: flex;
  gap: 10px;
  color: var(--text-muted);
  font-size: 12px;
  flex-wrap: wrap;
}

.item-desc {
  color: var(--text-muted);
  font-size: 13px;
  margin-top: 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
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

/* ===== B 站风格详情弹窗 ===== */
.bili-detail {
  max-height: 86vh;
  overflow-y: auto;
  padding-right: 4px;
}

.player-zone {
  display: flex;
  gap: 12px;
  background: #141414;
  border-radius: 10px;
  overflow: hidden;
  margin-bottom: 14px;
}

.player-main {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 220px;
}

/* 选集栏（B 站右侧列表） */
.playlist {
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background: rgba(255, 255, 255, 0.04);
  border-left: 1px solid rgba(255, 255, 255, 0.08);
}

.playlist-title {
  color: #c9c9c9;
  font-size: 13px;
  padding: 10px 12px 6px;
}

.playlist-items {
  overflow-y: auto;
  max-height: 440px;
  padding: 0 6px 8px;
}

.playlist-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 10px;
  border-radius: 8px;
  cursor: pointer;
  color: #9e9e9e;
  transition: all 0.15s;
}

.playlist-item:hover {
  background: rgba(255, 255, 255, 0.08);
  color: #e0e0e0;
}

.playlist-item.active {
  background: rgba(212, 169, 94, 0.18);
  color: #d4a95e;
}

.playlist-item .ptype {
  flex-shrink: 0;
  font-size: 15px;
}

.playlist-item .ptitle {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.player-block {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 220px;
}

.player-video {
  width: 100%;
  max-height: 480px;
  display: block;
}

.player-img {
  width: 100%;
  max-height: 520px;
}

.player-audio {
  flex-direction: column;
  gap: 14px;
  width: 100%;
  padding: 28px 16px;
  background: radial-gradient(ellipse at top, #2a2419 0%, #141414 70%);
}

.player-audio-title {
  color: #d4a95e;
  font-size: 15px;
  margin: 0;
  max-width: 90%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.player-audio .media-audio {
  width: 90%;
}

.player-doc {
  width: 100%;
  padding: 40px 16px;
  background: radial-gradient(ellipse at top, #2a2419 0%, #141414 70%);
}

.pdf-link {
  display: inline-flex;
  align-items: center;
  color: #d4a95e;
  font-size: 14px;
  text-decoration: none;
  padding: 8px 18px;
  border: 1px solid rgba(212, 169, 94, 0.5);
  border-radius: 18px;
  transition: all 0.2s;
}

.pdf-link:hover {
  background: rgba(212, 169, 94, 0.15);
}

.bili-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.bili-title h2 {
  font-family: var(--font-kai);
  font-size: 20px;
  color: var(--text-title);
  margin: 0 0 6px;
  line-height: 1.4;
  overflow-wrap: anywhere;
}

.bili-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  font-size: 12px;
  color: var(--text-muted);
}

.bili-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.bili-actions {
  flex-shrink: 0;
}

.detail-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}

.bili-desc {
  margin-top: 14px;
  padding: 12px 14px;
  background: rgba(212, 169, 94, 0.06);
  border-radius: 8px;
}

.bili-desc h4 {
  font-family: var(--font-kai);
  color: var(--gold-500);
  font-size: 14px;
  letter-spacing: 2px;
  margin-bottom: 6px;
}

.bili-desc p {
  color: var(--text-body);
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  margin: 0;
}

/* 移动端弹窗全屏化 */
@media (max-width: 768px) {
  .museum-detail-dialog {
    width: 96% !important;
    top: 2vh !important;
  }

  .player-img {
    max-height: 320px;
  }

  /* 移动端选集栏移到播放框下方 */
  .player-zone {
    flex-direction: column;
  }

  .playlist {
    width: 100%;
    border-left: none;
    border-top: 1px solid rgba(255, 255, 255, 0.08);
  }

  .playlist-items {
    max-height: 200px;
  }

  /* 上传藏品弹窗手机全宽化 */
  .museum-submit-dialog {
    width: 94% !important;
  }

  /* 上传文件行窄屏换行：文件名一行、标题输入占满下一行 */
  .upload-file-row {
    flex-wrap: wrap;
  }

  .upload-file-row .title-input {
    width: 100%;
  }
}

/* 上传文件行：文件名 + 标题输入 */
.media-upload :deep(.el-upload-list) {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 8px;
}

/* 上传进度对话框 */
.uploading-name {
  margin: 0 0 10px;
  font-size: 13px;
  color: #7a6a55;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.upload-file-row {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 4px 8px;
  background: var(--bg-soft, #f7f3e8);
  border: 1px solid var(--gold-border);
  border-radius: 8px;
}

.upload-file-row .file-thumb {
  width: 36px;
  height: 36px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid var(--gold-border);
  flex-shrink: 0;
}

.upload-file-row .fname {
  flex: 1;
  min-width: 0;
  font-size: 13px;
  color: var(--text-body);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.upload-file-row .title-input {
  width: 180px;
  flex-shrink: 0;
}

.upload-file-row .file-remove {
  flex-shrink: 0;
  padding: 4px;
  border-radius: 50%;
  color: #b08a5a;
  cursor: pointer;
  transition: all 0.2s;
}

.upload-file-row .file-remove:hover {
  color: #d9534f;
  background: rgba(217, 83, 79, 0.1);
}

/* 服务器保存阶段：旋转提示（转存速度无法精确计量，不用百分比避免假死感） */
.saving-box {
  text-align: center;
  padding: 10px 0 4px;
  color: var(--text-body, #6b5b45);
}

.saving-box .saving-spin {
  font-size: 36px;
  color: #a67c52;
  animation: saving-rotate 1s linear infinite;
}

.saving-box .saving-tip {
  font-size: 12px;
  color: #a89880;
  margin-top: 8px;
}

@keyframes saving-rotate {
  to {
    transform: rotate(360deg);
  }
}
</style>

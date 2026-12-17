<template>
  <div class="generation-page">
    <div class="gen-card">
      <div class="gen-card-head">
        <span class="head-deco" />
        <h3 class="gen-title">辈分字（字辈）设置</h3>
      </div>

      <!-- 基准世代 -->
      <div class="base-row">
        <span class="base-label">第一条字辈对应家族第</span>
        <el-input-number v-model="baseGen" :min="1" :max="200" :controls="false" placeholder="1" class="base-input" />
        <span class="base-label">世</span>
        <span class="base-hint">填 5 则列表第 1 条为「第 5 世」、第 2 条为「第 6 世」，依此类推</span>
      </div>

      <!-- 添加单字 + 批量导入 -->
      <div class="add-row">
        <el-input
          v-model="inputChar"
          class="add-input"
          placeholder="输入辈分单字，回车添加新行"
          maxlength="10"
          @keyup.enter="addChar"
        />
        <el-button @click="importVisible = true">批量导入字辈诗</el-button>
      </div>

      <div class="tip-line">拖动列表条目调整辈分先后顺序；世代序号自动跟随变化。删除仅移除配置，历史已录入的族人不受影响。</div>

      <!-- 可拖拽排序列表 -->
      <div class="list-wrap">
        <TransitionGroup v-if="items.length" name="list" tag="ul" class="char-list">
          <li
            v-for="(c, i) in items"
            :key="c"
            class="char-row"
            :class="{
              'drag-before': isDragging && dropIndex === i,
              'drag-after': isDragging && dropIndex === i + 1,
            }"
            :draggable="dragArmed === i"
            @dragstart="onDragStart($event, i)"
            @dragover="onDragOver($event, i)"
            @drop="onDrop"
            @dragend="resetDrag"
          >
            <span class="drag-handle" title="按住拖动排序" @mousedown="dragArmed = i">⋮⋮</span>
            <span class="gen-badge">第 {{ genNo(i) }} 世</span>
            <span class="char-text">{{ c }}</span>
            <span class="row-actions">
              <el-button link size="small" :disabled="i === 0" @click="move(i, -1)">上移</el-button>
              <el-button link size="small" :disabled="i === items.length - 1" @click="move(i, 1)">下移</el-button>
              <el-button link size="small" type="danger" @click="removeAt(i)">删除</el-button>
            </span>
          </li>
        </TransitionGroup>
        <div v-else class="empty-tip">暂无辈分配置，添加字辈后，新增族人页面可下拉选择辈分。</div>
      </div>

      <!-- 底部操作 -->
      <div class="foot-row">
        <el-button :disabled="!items.length" @click="handleClearAll">清空全部</el-button>
        <el-button type="primary" class="save-btn" :loading="saving" @click="handleSave">保存配置</el-button>
      </div>
    </div>

    <!-- 批量导入字辈诗 -->
    <el-dialog v-model="importVisible" title="批量导入字辈诗" width="440px" append-to-body>
      <div class="import-tip">
        粘贴字辈诗句（如：德明永传昌，忠良继世长），系统自动过滤标点并拆分为单字，追加到列表末尾。
      </div>
      <el-input
        v-model="importText"
        type="textarea"
        :rows="4"
        maxlength="200"
        show-word-limit
        placeholder="德明永传昌，忠良继世长"
      />
      <div v-if="importPreview.length" class="import-preview">
        <span>将追加 {{ importPreview.length }} 个字辈：</span>
        <el-tag v-for="c in importPreview" :key="c" size="small" effect="plain" type="warning">{{ c }}</el-tag>
      </div>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!importPreview.length" @click="doImport">导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { updateGenerationChars } from '@/api/family'
import { useFamilyStore } from '@/stores/family'

const props = defineProps<{ familyId: string }>()
const familyStore = useFamilyStore()

/** 辈分字列表：数组顺序即辈分顺序 */
const items = ref<string[]>([])
/** 基准世代：列表第 1 条对应的世数 */
const baseGen = ref<number | null>(null)
const saving = ref(false)
const inputChar = ref('')

function genNo(i: number): number {
  return (baseGen.value ?? 1) + i
}

/** 是否汉字（过滤标点、字母、数字等） */
function isHan(ch: string): boolean {
  return /\p{Script=Han}/u.test(ch)
}

function initFromStore() {
  const raw = familyStore.detail?.generationChars ?? ''
  items.value = raw ? raw.split(',').map((c) => c.trim()).filter(Boolean) : []
  baseGen.value = familyStore.detail?.generationBase ?? null
}

// ---------- 单字添加 ----------
function addChar() {
  const chars = [...new Set([...inputChar.value].filter(isHan))].filter((c) => !items.value.includes(c))
  if (chars.length) {
    items.value.push(...chars)
  }
  inputChar.value = ''
}

// ---------- 上移/下移兜底（移动端无法拖拽） ----------
function move(i: number, dir: -1 | 1) {
  const j = i + dir
  if (j < 0 || j >= items.value.length) return
  const tmp = items.value[i]
  items.value[i] = items.value[j]
  items.value[j] = tmp
}

function removeAt(i: number) {
  items.value.splice(i, 1)
}

// ---------- 拖拽排序（原生 HTML5，手柄触发） ----------
const dragArmed = ref(-1)
const dragIndex = ref(-1)
/** 插入位置：插入到 dropIndex 之前 */
const dropIndex = ref(-1)
const isDragging = computed(() => dragIndex.value >= 0)

function onDragStart(e: DragEvent, i: number) {
  dragIndex.value = i
  if (e.dataTransfer) {
    e.dataTransfer.effectAllowed = 'move'
    e.dataTransfer.setData('text/plain', String(i))
  }
}

function onDragOver(e: DragEvent, i: number) {
  if (dragIndex.value < 0) return
  e.preventDefault()
  if (e.dataTransfer) e.dataTransfer.dropEffect = 'move'
  const rect = (e.currentTarget as HTMLElement).getBoundingClientRect()
  // 鼠标位于行下半部 → 插入到该行之后
  const after = e.clientY > rect.top + rect.height / 2
  dropIndex.value = after ? i + 1 : i
}

function onDrop(e: DragEvent) {
  e.preventDefault()
  const from = dragIndex.value
  const to = dropIndex.value
  if (from < 0 || to < 0 || from === to) {
    resetDrag()
    return
  }
  const moved = items.value.splice(from, 1)[0]
  const insert = to > from ? to - 1 : to
  items.value.splice(insert, 0, moved)
  resetDrag()
}

function resetDrag() {
  dragArmed.value = -1
  dragIndex.value = -1
  dropIndex.value = -1
}

onMounted(() => window.addEventListener('mouseup', resetDrag))
onBeforeUnmount(() => window.removeEventListener('mouseup', resetDrag))

// ---------- 批量导入 ----------
const importVisible = ref(false)
const importText = ref('')
/** 预览：过滤标点拆单字、去重、排除列表已有的 */
const importPreview = computed(() =>
  [...new Set([...importText.value].filter(isHan))].filter((c) => !items.value.includes(c))
)

function doImport() {
  if (!importPreview.value.length) return
  items.value.push(...importPreview.value)
  ElMessage.success(`已追加 ${importPreview.value.length} 个字辈`)
  importText.value = ''
  importVisible.value = false
}

// ---------- 清空 / 保存 ----------
function handleClearAll() {
  ElMessageBox.confirm(
    '确定清空全部辈分字配置吗？清空后需点击「保存配置」才会生效。',
    '清空全部',
    { type: 'warning', confirmButtonText: '清空', cancelButtonText: '取消' }
  )
    .then(() => {
      items.value = []
    })
    .catch(() => undefined)
}

async function handleSave() {
  saving.value = true
  try {
    await updateGenerationChars(props.familyId, items.value.join(','), baseGen.value)
    // 同步 store（后端已归一化，本地即最终结果）
    if (familyStore.detail) {
      familyStore.detail.generationChars = items.value.length ? items.value.join(',') : null
      familyStore.detail.generationBase = baseGen.value
    }
    initFromStore()
    ElMessage.success('辈分字配置已保存')
  } finally {
    saving.value = false
  }
}

onMounted(initFromStore)
</script>

<style scoped>
/* 国风后台管理风：米黄浅卡其底 + 浅棕细边框 + 柔和阴影，简约干净 */
.generation-page {
  background: #f6f0e2;
  border: 1px solid #e6dcc3;
  border-radius: 12px;
  padding: 20px;
  max-width: 760px;
}

.gen-card {
  background: #fbf7ec;
  border: 1px solid #dccba7;
  border-radius: 10px;
  padding: 18px 20px;
  box-shadow: 0 2px 10px rgba(150, 120, 60, 0.08);
}

.gen-card-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 16px;
}

.head-deco {
  width: 4px;
  height: 18px;
  border-radius: 2px;
  background: linear-gradient(180deg, #c9a24b, #b8860b);
}

.gen-title {
  margin: 0;
  font-family: var(--font-kai, 'KaiTi');
  font-size: 17px;
  color: #5a4a2f;
  letter-spacing: 1px;
}

/* 基准世代 */
.base-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.base-label {
  font-size: 14px;
  color: #5a4a2f;
}

.base-input {
  width: 88px;
}

.base-input :deep(.el-input__inner) {
  text-align: center;
}

.base-hint {
  font-size: 12px;
  color: #a89a7c;
  flex-basis: 100%;
}

/* 添加行 */
.add-row {
  display: flex;
  gap: 10px;
  margin-bottom: 8px;
}

.add-input {
  max-width: 320px;
}

.tip-line {
  font-size: 12px;
  line-height: 1.8;
  color: #a89a7c;
  margin-bottom: 12px;
}

/* 排序列表 */
.list-wrap {
  border: 1px solid #e6dcc3;
  border-radius: 8px;
  min-height: 96px;
  background: #fdfbf4;
  overflow: hidden;
}

.char-list {
  list-style: none;
  margin: 0;
  padding: 0;
}

.char-row {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 14px;
  border-bottom: 1px solid #f0e8d4;
  transition: background 0.15s;
}

.char-row:last-child {
  border-bottom: none;
}

.char-row:hover {
  background: #f5edda;
}

/* 拖拽占位虚线 */
.drag-before::before,
.drag-after::after {
  content: '';
  position: absolute;
  left: 10px;
  right: 10px;
  height: 0;
  border-top: 2px dashed #c9a24b;
  pointer-events: none;
}

.drag-before::before {
  top: 0;
}

.drag-after::after {
  bottom: 0;
}

/* 拖拽手柄 */
.drag-handle {
  cursor: grab;
  color: #cbbb95;
  font-size: 14px;
  letter-spacing: -2px;
  user-select: none;
  line-height: 1;
  padding: 4px 2px;
  transition: color 0.15s;
}

.char-row:hover .drag-handle {
  color: #7a6234;
}

.drag-handle:active {
  cursor: grabbing;
}

/* 世代徽标 */
.gen-badge {
  flex-shrink: 0;
  min-width: 64px;
  text-align: center;
  font-size: 12px;
  color: #8a6d2f;
  background: #f3e9cf;
  border: 1px solid #ddc99a;
  border-radius: 10px;
  padding: 2px 8px;
}

.char-text {
  flex: 1;
  font-family: var(--font-kai, 'KaiTi');
  font-size: 18px;
  color: #4a3b22;
}

.row-actions {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.row-actions .el-button + .el-button {
  margin-left: 4px;
}

/* 空状态 */
.empty-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 96px;
  color: #b0a488;
  font-size: 13px;
}

/* 底部操作 */
.foot-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.save-btn {
  background: #b8860b;
  border-color: #b8860b;
  color: #fff;
}

.save-btn:hover,
.save-btn:focus {
  background: #c9a24b;
  border-color: #c9a24b;
}

/* 批量导入弹窗 */
.import-tip {
  font-size: 13px;
  line-height: 1.7;
  color: #a89a7c;
  margin-bottom: 10px;
}

.import-preview {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
  font-size: 13px;
  color: #5a4a2f;
}

/* 列表重排动画 */
.list-move {
  transition: transform 0.2s ease;
}

@media (max-width: 768px) {
  .generation-page {
    padding: 12px;
  }

  .add-input {
    max-width: none;
    flex: 1;
  }

  .char-row {
    flex-wrap: wrap;
    gap: 8px;
  }

  .row-actions {
    margin-left: auto;
  }
}
</style>

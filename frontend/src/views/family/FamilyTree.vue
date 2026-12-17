<template>
  <div class="tree-page">
    <!-- 工具栏 -->
    <div class="toolbar">
      <el-select
        v-model="selectedHousehold"
        placeholder="全部家族"
        clearable
        style="width: 180px"
        @change="reloadTree"
      >
        <el-option label="全家族" :value="''" />
        <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
      </el-select>
      <div class="toolbar-right">
        <span class="legend"><i class="dot marriage" />婚姻关系</span>
        <span class="legend">拖拽平移 · Ctrl+滚轮缩放 · 点击节点看详情</span>
        <el-button :loading="exporting" @click="handleExportPng">导出长图</el-button>
        <el-button v-if="familyStore.canEditGenealogy" @click="openRecycleBin">回收站</el-button>
        <el-button v-if="familyStore.canEditGenealogy" type="primary" @click="openAddPerson">
          <el-icon><Plus /></el-icon>&nbsp;添加族人
        </el-button>
      </div>
    </div>

    <!-- 树画布 -->
    <div ref="containerRef" class="tree-container" />
    <!-- 关系称谓浮层（X6 原生节点事件驱动） -->
    <div v-if="relationTip" class="relation-tip" :style="{ left: `${relationTip.x}px`, top: `${relationTip.y}px` }">
      {{ relationTip.text }}
    </div>

    <!-- 单元详情抽屉（夫妻节点显示两人档案）。
         append-to-body：脱离 X6 画布的 DOM/合成层上下文，避免安卓内核合成怪癖；
         destroy-on-close 每次重新挂载内容。
         注意：安卓上打开抽屉的 touchend 会 preventDefault 阻止合成 click，
         否则该 click 落在遮罩上会立即触发「点击遮罩关闭」，抽屉闪现即消失 -->
    <el-drawer
      v-model="drawerVisible"
      :title="drawerTitle"
      :size="isMobile ? '92%' : '400px'"
      :close-on-click-modal="false"
      append-to-body
      destroy-on-close
    >
      <template v-if="selectedUnit">
        <!-- 每位成员一张档案卡 -->
        <div v-for="m in selectedMembers" :key="m.id" class="member-card antique-frame">
          <div class="member-head">
            <el-avatar :size="56" :src="personAvatar(m)">
              {{ m.name.charAt(0) }}
            </el-avatar>
            <div>
              <h4>{{ m.name }}</h4>
              <span v-if="m.boundNickname" class="bound-tip">已绑定账号：{{ m.boundNickname }}</span>
            </div>
          </div>
          <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="性别">{{ genderLabel(m.gender) }}</el-descriptions-item>
              <el-descriptions-item v-if="relationTextOf(m)" label="与我的关系">
                {{ relationTextOf(m) }}
              </el-descriptions-item>
              <el-descriptions-item v-if="m.generation" label="世数">
                第 {{ m.generation }} 世
              </el-descriptions-item>
            <el-descriptions-item v-if="m.generationName" label="字辈">
              {{ m.generationName }}字辈
            </el-descriptions-item>
            <el-descriptions-item v-if="m.birthDate || m.deathDate" label="生卒">
              {{ (m.birthDate || '?').slice(0, 10) }} ~
              {{ m.deathDate ? m.deathDate.slice(0, 10) : m.isLiving ? '在世' : '?' }}
            </el-descriptions-item>
            <el-descriptions-item v-if="m.originPlace" label="籍贯">
              {{ m.originPlace }}
            </el-descriptions-item>
          </el-descriptions>
          <div v-if="m.biography" class="biography">
            <h5 class="bio-head">
              <span>生平简介</span>
              <el-button
                v-if="familyStore.canEditGenealogy"
                link
                type="primary"
                size="small"
                :loading="bioLoadingId === m.id"
                @click="handleGenBio(m)"
              >
                AI 重新生成
              </el-button>
            </h5>
            <p>{{ m.biography }}</p>
          </div>
          <div v-if="spouseTextOf(m)" class="relation-block">
            <h5>配偶</h5>
            <p>{{ spouseTextOf(m) }}</p>
          </div>
          <div v-if="childrenTextOf(m)" class="relation-block">
            <h5>子女</h5>
            <p>{{ childrenTextOf(m) }}</p>
          </div>
          <div class="member-actions">
            <el-button v-if="canEditMember(m)" type="primary" size="small" @click="openEditPerson(m)">
              编辑
            </el-button>
            <el-button
              v-if="familyStore.canEditGenealogy && !m.biography"
              size="small"
              :loading="bioLoadingId === m.id"
              @click="handleGenBio(m)"
            >
              AI 生成小传
            </el-button>
            <template v-if="familyStore.canEditGenealogy">
              <el-button size="small" @click="openAddMarriage(m)">添加配偶关系</el-button>
              <el-button size="small" @click="openMerge(m)">合并</el-button>
              <el-button size="small" type="danger" @click="handleDeletePerson(m)">删除</el-button>
            </template>
          </div>
        </div>

        <!-- 婚姻信息块（仅夫妻单元） -->
        <div v-if="selectedUnit.marriage" class="relation-block marriage-block">
          <h4>婚姻</h4>
          <p>
            {{ marriageTypeLabel(selectedUnit.marriage.marriageType) }}
            <template v-if="selectedUnit.marriage.marriageDateDesc">
              · 成婚于 {{ selectedUnit.marriage.marriageDateDesc }}
            </template>
          </p>
          <p v-if="selectedUnit.marriage.note" class="marriage-note">
            备注：{{ selectedUnit.marriage.note }}
          </p>
        </div>
      </template>
      <div v-if="canDivorce" class="drawer-actions">
        <el-button type="danger" @click="openDivorceDialog">离婚</el-button>
      </div>
    </el-drawer>

    <!-- 人物表单 -->
    <PersonFormDialog
      v-model="personFormVisible"
      :family-id="familyId"
      :person="editingPerson"
      :persons="treeData.persons"
      :marriages="treeData.marriages"
      :households="households"
      :member-self-edit="memberSelfEdit"
      @saved="reloadTree"
    />

    <!-- 婚姻表单 -->
    <el-dialog v-model="marriageFormVisible" title="添加配偶关系" width="440px">
      <el-form ref="marriageFormRef" :model="marriageForm" :rules="marriageRules" label-width="80px">
        <el-form-item label="夫" prop="husbandId">
          <el-select v-model="marriageForm.husbandId" filterable placeholder="选择丈夫" style="width: 100%">
            <el-option v-for="p in malePersons" :key="p.id" :label="personLabel(p)" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="妻" prop="wifeId">
          <el-select v-model="marriageForm.wifeId" filterable placeholder="选择妻子" style="width: 100%">
            <el-option v-for="p in femalePersons" :key="p.id" :label="personLabel(p)" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="marriageForm.marriageType" style="width: 100%">
            <el-option label="正室" :value="1" />
            <el-option label="续弦" :value="2" />
            <el-option label="侧室" :value="3" />
            <el-option label="入赘" :value="4" />
            <el-option label="其他" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="成婚时间">
          <el-date-picker
            v-model="marriageForm.marriageDateDesc"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            placeholder="选择成婚时间（选填）"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="marriageForm.note" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="marriageFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingMarriage" @click="handleSaveMarriage">保存</el-button>
      </template>
    </el-dialog>

    <!-- 回收站弹窗 -->
    <el-dialog v-model="recycleVisible" title="人物回收站" width="520px">
      <el-alert
        type="info"
        :closable="false"
        title="被删除或合并的人物在此留存；恢复后与其父母/子女的失效关联会被自动清空。"
        style="margin-bottom: 10px"
      />
      <el-empty v-if="recycleList.length === 0" description="回收站为空" />
      <div v-else class="recycle-list">
        <div v-for="p in recycleList" :key="p.id" class="recycle-item">
          <span class="rname">
            {{ p.name }}<span v-if="p.generation">（第{{ p.generation }}世）</span>
          </span>
          <el-button size="small" type="primary" :loading="restoringId === p.id" @click="handleRestore(p)">
            恢复
          </el-button>
        </div>
      </div>
    </el-dialog>

    <!-- 人物合并弹窗 -->
    <el-dialog v-model="mergeVisible" title="合并重复档案" width="480px">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="将「{{ mergeSource?.name }}」并入所选人物"
        description="其子女、配偶、账号绑定将迁移到目标人物；目标缺失的档案信息自动补齐；被并入的档案进入回收站。仅可合并性别相同的两人。"
        style="margin-bottom: 12px"
      />
      <el-select v-model="mergeTargetId" filterable placeholder="选择要并入的人物" style="width: 100%">
        <el-option v-for="p in mergeCandidates" :key="p.id" :label="personLabel(p)" :value="p.id" />
      </el-select>
      <template #footer>
        <el-button @click="mergeVisible = false">取消</el-button>
        <el-button type="primary" :loading="merging" :disabled="!mergeTargetId" @click="handleMerge">
          确认合并
        </el-button>
      </template>
    </el-dialog>

    <!-- 离婚弹窗 -->
    <el-dialog v-model="divorceVisible" title="离婚处理" width="460px">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        title="将移除的一方会被从族谱中删除（其与子女的血缘引用将被清除，婚姻记录删除），留存一方成为独立节点。此操作不可恢复。"
        class="divorce-tip"
      />
      <el-radio-group v-model="divorceRemoveId" class="divorce-options">
        <el-radio v-for="m in selectedMembers" :key="m.id" :value="m.id">
          {{ m.name }}（{{ genderLabel(m.gender) }}{{ m.generation ? `，第${m.generation}世` : '' }}）
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button @click="divorceVisible = false">取消</el-button>
        <el-button type="danger" :loading="divorcing" @click="handleDivorce">确认离婚并移除</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElLoading, ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Export, Graph } from '@antv/x6'
import { register } from '@antv/x6-vue-shape'
import { Plus } from '@element-plus/icons-vue'
import {
  addMarriage,
  deletePerson,
  divorceMarriage,
  getGenealogyTree,
  getRecycleBin,
  mergePerson,
  restorePerson,
  type GenealogyVO,
  type MarriageVO,
  type PersonVO,
} from '@/api/genealogy'
import { generateBiography } from '@/api/ai'
import { getHouseholds } from '@/api/household'
import type { HouseholdVO } from '@/api/family'
import { useAuthStore } from '@/stores/auth'
import { useFamilyStore } from '@/stores/family'
import { marriageTypeLabel } from '@/utils/role'
import { buildX6GraphData, transformTree, type TreeDataNode } from '@/utils/genealogyLayout'
import { buildRelationMap, type RelationInfo } from '@/utils/relation'
import SingleNode from './components/tree/SingleNode.vue'
import CoupleNode from './components/tree/CoupleNode.vue'
import PersonFormDialog from './components/PersonFormDialog.vue'

// 注册自定义 Vue 节点（一次性）：固定 size 供布局引擎精确排版
register({ shape: 'single-person', component: SingleNode })
register({ shape: 'couple-person', component: CoupleNode })

const route = useRoute()
const authStore = useAuthStore()
const familyStore = useFamilyStore()

const familyId = computed(() => route.params.familyId as string)

const containerRef = ref<HTMLDivElement>()
const households = ref<HouseholdVO[]>([])
const selectedHousehold = ref<string | null>(null)
const treeData = ref<GenealogyVO>({ persons: [], marriages: [] })

/** 移动端判定：详情抽屉改为近全宽展示（随窗口尺寸实时更新） */
const isMobile = ref(window.innerWidth <= 768)

let graph: Graph | null = null
let nodeMap = new Map<string, TreeDataNode>()

// ---------------- 详情抽屉（节点级：couple 显示两人档案） ----------------
const drawerVisible = ref(false)
const selectedUnit = ref<TreeDataNode | null>(null)

const selectedMembers = computed(() => {
  const unit = selectedUnit.value
  if (!unit) return []
  return unit.type === 'couple' ? [unit.man!, unit.woman!] : [unit.person!]
})

const drawerTitle = computed(() => {
  const unit = selectedUnit.value
  if (!unit) return ''
  return selectedMembers.value.map((m) => m.name).join('、') + ' 的档案'
})

// ---------------- 人物表单 ----------------
const personFormVisible = ref(false)
const editingPerson = ref<PersonVO | null>(null)

/** 成员模式：非管理员编辑自己绑定的节点 */
const memberSelfEdit = computed(() => {
  const p = editingPerson.value
  return (
    !!p &&
    !familyStore.canEditGenealogy &&
    p.boundUserId != null &&
    p.boundUserId === authStore.user?.id
  )
})

// ---------------- 婚姻表单 ----------------
const marriageFormVisible = ref(false)
const marriageFormRef = ref<FormInstance>()
const savingMarriage = ref(false)
const marriageForm = reactive({
  husbandId: null as string | null,
  wifeId: null as string | null,
  marriageType: 1,
  marriageDateDesc: '',
  note: '',
})
const marriageRules: FormRules = {
  husbandId: [{ required: true, message: '请选择丈夫', trigger: 'change' }],
  wifeId: [{ required: true, message: '请选择妻子', trigger: 'change' }],
}

// ---------------- 离婚 ----------------
const divorceVisible = ref(false)
const divorceRemoveId = ref<string | null>(null)
const divorcing = ref(false)

const canDivorce = computed(
  () =>
    familyStore.canEditGenealogy &&
    selectedUnit.value?.type === 'couple' &&
    !!selectedUnit.value.marriage?.id
)

const malePersons = computed(() => treeData.value.persons.filter((p) => p.gender === 1))
const femalePersons = computed(() => treeData.value.persons.filter((p) => p.gender === 2))

function canEditMember(m: PersonVO): boolean {
  return (
    familyStore.canEditGenealogy ||
    (m.boundUserId != null && m.boundUserId === authStore.user?.id)
  )
}

function spouseTextOf(person: PersonVO): string {
  const marriages = treeData.value.marriages.filter(
    (m) => m.husbandId === person.id || m.wifeId === person.id
  )
  if (marriages.length === 0) return ''
  return marriages
    .map((m) => {
      const spouseId = m.husbandId === person.id ? m.wifeId : m.husbandId
      const spouse = treeData.value.persons.find((p) => p.id === spouseId)
      return `${spouse?.name ?? '未知'}（${marriageTypeLabel(m.marriageType)}${m.marriageDateDesc ? '，' + m.marriageDateDesc : ''}）`
    })
    .join('；')
}

function childrenTextOf(person: PersonVO): string {
  const children = treeData.value.persons.filter(
    (p) => p.fatherId === person.id || p.motherId === person.id
  )
  return children.map((c) => `${c.name}${c.generation ? `（第${c.generation}世）` : ''}`).join('、')
}

// ---------------- AI 生成小传 ----------------
const bioLoadingId = ref<string | null>(null)

async function handleGenBio(m: PersonVO) {
  if (m.biography) {
    const confirmed = await ElMessageBox.confirm(
      '该成员已有小传，重新生成将覆盖现有内容，确定吗？',
      'AI 生成小传',
      { type: 'warning' }
    ).catch(() => false)
    if (!confirmed) return
  }
  bioLoadingId.value = m.id
  try {
    const res = await generateBiography(m.id)
    m.biography = res.data
    const p = treeData.value.persons.find((x) => x.id === m.id)
    if (p) p.biography = res.data
    ElMessage.success('小传已生成')
  } finally {
    bioLoadingId.value = null
  }
}

// ---------------- 数据加载 ----------------
async function loadHouseholds() {
  const res = await getHouseholds(familyId.value)
  households.value = res.data
}

/** 请求序号：快速切换分支筛选时丢弃过期响应，防止旧树覆盖新树 */
let treeSeq = 0

async function reloadTree() {
  const my = ++treeSeq
  // 空（未选/「全家族」选项）表示全家族
  const householdId = selectedHousehold.value ? selectedHousehold.value : null
  const res = await getGenealogyTree(familyId.value, householdId)
  if (my !== treeSeq) return // 已发出更新的请求，丢弃本次过期结果
  treeData.value = res.data
  await renderTree()
}

// ---------------- X6 渲染（宝塔布局 + 直角折线 + 数据驱动） ----------------
function personAvatar(p: PersonVO): string | undefined {
  return p.avatarUrl || p.photoUrl || undefined
}

/** 抽屉兜底：成员与「我」的关系称谓（配合 PC 悬浮、手机长按浮层） */
function relationTextOf(m: PersonVO): string {
  const u = selectedUnit.value
  if (!u) return ''
  if (u.person?.id === m.id) return u.relation?.title ?? ''
  if (u.man?.id === m.id) return u.manRelation?.title ?? ''
  if (u.woman?.id === m.id) return u.womanRelation?.title ?? ''
  return ''
}

/**
 * 渲染流程（按规范）：clear 清空画布 → addNodes/addEdges → zoomToFit 自适应。
 * 布局说明：X6 3.x 无内置 tree 布局（layoutTree 为 X6 1.x API），
 * 使用 X6 官方生态布局包 @antv/layout 的 dagre 实现等效 TB 宝塔布局：
 * 同辈严格同一水平线居中均分、夫妻组合为单一节点、坐标由布局引擎计算（禁止手写坐标）。
 */
// ---------------- 关系称谓浮层 ----------------
const relationTip = ref<{ x: number; y: number; text: string } | null>(null)

type TipNode = { getData: () => TreeDataNode | undefined }
type TipEvent = { clientX: number; clientY: number }

function buildRelationTipText(d: TreeDataNode): string | null {
  const lines: string[] = []
  const fmt = (name: string | undefined, r: RelationInfo | undefined) => {
    if (!r?.path || !name) return null
    // 父母称谓或单跳关系自明，不显示括号路径（避免「妈妈（姐姐的妈妈）」这类冗余/怪异路径）
    if (r.title === '爸爸' || r.title === '妈妈' || !r.path.includes('的')) {
      return `${name}：${r.title}`
    }
    return `${name}：${r.title}（${r.path}）`
  }
  for (const line of [
    fmt(d.person?.name, d.relation),
    fmt(d.man?.name, d.manRelation),
    fmt(d.woman?.name, d.womanRelation),
  ]) {
    if (line) lines.push(line)
  }
  return lines.length ? lines.join('\n') : null
}

function showRelationTip(node: TipNode, e: TipEvent) {
  const d = node.getData()
  if (!d) {
    relationTip.value = null
    return
  }
  const text = buildRelationTipText(d)
  relationTip.value = text ? { x: e.clientX, y: e.clientY, text } : null
}

function hideRelationTip() {
  relationTip.value = null
}

// ---------------- 称谓交互（原生 pointer 判定，双端一致） ----------------
// 说明：不使用 X6 的 node:click/node:mousedown 做单击与长按判定——
// iOS 触摸松手后浏览器补发合成 mouse 序列、X6 click 派发时序不可控，
// 曾导致 iPhone 长按误开档案、安卓单击不流畅。
// 现改为原生 pointerdown/move/up 自行判定：干净单击 → 打开档案；长按 500ms → 称谓浮层。
let pressTimer: number | null = null
let pressNodeId: string | null = null
let pressPoint = { x: 0, y: 0 }
let pressMoved = false
let longPressShown = false
let tipAutoHideTimer: number | null = null
/** 拖画布（滑动）期间抑制 hover 浮层重现，直到重新按下/进入节点 */
let tipSuppressed = false

function clearPressTimer() {
  if (pressTimer) {
    clearTimeout(pressTimer)
    pressTimer = null
  }
}

function clearTipAutoHide() {
  if (tipAutoHideTimer) {
    clearTimeout(tipAutoHideTimer)
    tipAutoHideTimer = null
  }
}

/** 长按浮层 3 秒后自动消失 */
function scheduleTipAutoHide() {
  clearTipAutoHide()
  tipAutoHideTimer = window.setTimeout(() => {
    tipAutoHideTimer = null
    relationTip.value = null
  }, 3000)
}

function findNodeIdFromTarget(target: EventTarget | null): string | null {
  const el = target as Element | null
  if (!el) return null
  const nodeEl = el.closest?.('.x6-node')
  const id = nodeEl?.getAttribute('data-cell-id') ?? null
  if (id) return id
  // 兜底：X6 视图查找
  const view = (graph as unknown as { view?: { findViewByElem?: (e: Element) => { cell?: { id?: string; isNode?: () => boolean } } | null } })
    .view?.findViewByElem?.(el)
  const cell = view?.cell
  return cell?.isNode?.() ? cell.id ?? null : null
}

function onCanvasPointerDown(e: PointerEvent) {
  // 触摸/手写笔交给 touch 事件链判定（安卓 Chrome 的 pointer 流会被手势机制打断，
  // 导致单击时好时坏）；此处只处理鼠标
  if (e.pointerType !== 'mouse') return
  if (e.button !== 0) return
  const nodeId = findNodeIdFromTarget(e.target)
  if (!nodeId) return
  pressNodeId = nodeId
  pressPoint = { x: e.clientX, y: e.clientY }
  pressMoved = false
  longPressShown = false
  tipSuppressed = false
  clearPressTimer()
  pressTimer = window.setTimeout(() => {
    pressTimer = null
    if (pressMoved || !pressNodeId) return
    const unit = nodeMap.get(pressNodeId)
    if (!unit) return
    longPressShown = true
    const text = buildRelationTipText(unit)
    relationTip.value = text ? { x: pressPoint.x, y: pressPoint.y, text } : null
    scheduleTipAutoHide()
  }, 500)
}

function onCanvasPointerMove(e: PointerEvent) {
  if (e.pointerType !== 'mouse') return
  if (!pressNodeId) return
  // 移动超阈值 = 拖画布：取消长按与浮层，并抑制 hover 浮层重现
  if (Math.hypot(e.clientX - pressPoint.x, e.clientY - pressPoint.y) > 14) {
    pressMoved = true
    clearPressTimer()
    if (longPressShown) {
      longPressShown = false
      hideRelationTip()
      clearTipAutoHide()
    }
    tipSuppressed = true
  }
}

/** 打开抽屉后短暂吞掉浏览器补发的合成 click（部分安卓内核无视 touchend preventDefault 仍会派发，
 *  该 click 落在刚打开的遮罩上会立即关闭抽屉）。450ms 窗口覆盖双击等待等最长合成延迟 */
function suppressSyntheticClick() {
  const swallow = (e: MouseEvent) => {
    e.stopPropagation()
    e.preventDefault()
  }
  document.addEventListener('click', swallow, true)
  window.setTimeout(() => document.removeEventListener('click', swallow, true), 450)
}

/** 结束一次按下的统一判定：干净单击 → 打开档案（返回 true）；滑动/长按 → 不打开（返回 false） */
function finishPress(): boolean {
  clearPressTimer()
  const nodeId = pressNodeId
  const moved = pressMoved
  const wasLongPress = longPressShown
  longPressShown = false
  pressNodeId = null
  // 滑动（拖画布）或长按：不打开档案；长按浮层继续由 3 秒自动隐藏
  if (!nodeId || moved || wasLongPress) return false
  // 干净单击 → 打开档案抽屉
  const unit = nodeMap.get(nodeId)
  if (!unit) return false
  selectedUnit.value = unit
  drawerVisible.value = true
  suppressSyntheticClick()
  return true
}

function onCanvasPointerUp() {
  if (!pressNodeId) return
  finishPress()
}

function cancelPress() {
  clearPressTimer()
  pressNodeId = null
  longPressShown = false
}

// ---------------- 触摸设备的单击/长按判定（touch 事件链，安卓/iOS 一致可靠） ----------------

function onTreeTouchStart(e: TouchEvent) {
  // 非单指（第二根手指按下，进入双指缩放）→ 取消判定
  if (e.touches.length !== 1) {
    cancelPress()
    return
  }
  const t = e.touches[0]
  const nodeId = findNodeIdFromTarget(e.target)
  if (!nodeId) return
  pressNodeId = nodeId
  pressPoint = { x: t.clientX, y: t.clientY }
  pressMoved = false
  longPressShown = false
  tipSuppressed = false
  clearPressTimer()
  pressTimer = window.setTimeout(() => {
    pressTimer = null
    if (pressMoved || !pressNodeId) return
    const unit = nodeMap.get(pressNodeId)
    if (!unit) return
    longPressShown = true
    const text = buildRelationTipText(unit)
    relationTip.value = text ? { x: pressPoint.x, y: pressPoint.y, text } : null
    scheduleTipAutoHide()
  }, 500)
}

function onTreeTouchMove(e: TouchEvent) {
  if (!pressNodeId || e.touches.length !== 1) return
  const t = e.touches[0]
  if (Math.hypot(t.clientX - pressPoint.x, t.clientY - pressPoint.y) > 14) {
    pressMoved = true
    clearPressTimer()
    if (longPressShown) {
      longPressShown = false
      hideRelationTip()
      clearTipAutoHide()
    }
    tipSuppressed = true
  }
}

function onTreeTouchEnd(e: TouchEvent) {
  // 还有手指按着（多指缩放中抬起一根）→ 取消判定
  if (e.touches.length > 0) {
    cancelPress()
    return
  }
  // 单击打开抽屉后必须 preventDefault：阻止浏览器补发合成 click——
  // 该 click 会落在刚打开的抽屉遮罩上触发「点击遮罩关闭」，抽屉闪现即消失。
  // 只在确实打开抽屉时调用，遮罩/画布其他触摸不受影响
  const opened = finishPress()
  if (opened) e.preventDefault()
}

function onCanvasPointerCancel() {
  cancelPress()
}

async function renderTree() {
  const container = containerRef.value
  if (!container) return

  // 数据驱动：persons+marriages → 树形 JSON（single/couple）→ dagre 宝塔布局坐标
  const { roots, sideLinks, nodeMap: treeNodeMap } = transformTree(
    treeData.value.persons,
    treeData.value.marriages
  )
  nodeMap = treeNodeMap
  const { nodes, edges } = await buildX6GraphData(roots, sideLinks)

  // 关系称谓：以「我」（当前用户绑定的人物）为视角计算全树称谓，注入节点数据
  const mePerson = treeData.value.persons.find((p) => p.boundUserId === authStore.user?.id)
  const relationMap = buildRelationMap(
    treeData.value.persons,
    treeData.value.marriages,
    mePerson?.id ?? null,
    mePerson?.gender ?? null
  )
  const decoratedNodes = nodes.map((n: { data?: TreeDataNode } & Record<string, unknown>) => {
    const d = n.data
    if (!d) return n
    const patch: Partial<TreeDataNode> = {}
    if (d.person) patch.relation = relationMap.get(d.person.id)
    if (d.man) patch.manRelation = relationMap.get(d.man.id)
    if (d.woman) patch.womanRelation = relationMap.get(d.woman.id)
    // 称谓同步进 nodeMap：抽屉 selectedUnit 取自 nodeMap，不同步则抽屉读不到称谓
    const stored = nodeMap.get(d.id)
    if (stored) Object.assign(stored, patch)
    return { ...n, data: { ...d, ...patch } }
  })

  // graph 重建而非复用：复用实例 clearCells 重绘在增删改后会出现渲染异常
  // （节点/连线状态残留），重建实例等同「重新进入页面」的干净状态
  if (graph) {
    stopRepaintLoop()
    graph.dispose()
    graph = null
  }
  graph = new Graph({
    container,
    autoResize: true,
    background: { color: '#f8f2e2' },
    // 拖拽平移画布；Ctrl/Cmd + 滚轮缩放
    panning: true,
    mousewheel: { enabled: true, modifiers: ['ctrl', 'meta'] },
    // 锁定节点不可拖动，排版永久整齐
    interacting: { nodeMovable: false },
    // 连接线统一直角折线（禁用斜线）
    connecting: { router: 'orth' },
  })
  // 注册导出插件（X6 3.x 起 toPNG/toJPEG 由 Export 插件提供，未注册时静默无效果）
  graph.use(new Export())
  // 悬停显示与「我」的关系称谓（PC hover）。
  // 单击/长按判定改由原生 pointer 事件处理（见 onCanvasPointerDown 等），不走 X6 click
  graph.on('node:mouseenter', ({ node, e }) => {
    tipSuppressed = false
    showRelationTip(node, e)
  })
  graph.on('node:mousemove', ({ node, e }) => {
    if (!tipSuppressed) showRelationTip(node, e)
  })
  graph.on('node:mouseleave', () => {
    hideRelationTip()
  })
  // 平移过程中逐帧强制丢弃光栅缓存完整重绘，清除移动端浏览器 foreignObject 重绘不完整留下的残影
  graph.on('pan', ensureRepaintLoop)
  graph.on('pan:end', stopRepaintAndFinalNudge)

  // 添加节点与连线（坐标已由布局引擎计算，节点数据含关系称谓）
  graph.addNodes(decoratedNodes)
  graph.addEdges(edges)
  // 自动缩放适配完整族谱
  graph.zoomToFit({ padding: 40, maxScale: 1.5 })

  // 抽屉打开时同步新数据引用（编辑/删除保存后立即显示最新数据，无需重新点开）
  if (selectedUnit.value) {
    selectedUnit.value = nodeMap.get(selectedUnit.value.id) ?? null
    if (!selectedUnit.value) drawerVisible.value = false
  }
}

// ---------------- 操作 ----------------
function openAddPerson() {
  editingPerson.value = null
  personFormVisible.value = true
}

function openEditPerson(m: PersonVO) {
  editingPerson.value = m
  personFormVisible.value = true
}

function openAddMarriage(m: PersonVO) {
  marriageForm.husbandId = m.gender === 1 ? m.id : null
  marriageForm.wifeId = m.gender === 2 ? m.id : null
  marriageFormVisible.value = true
}

async function handleSaveMarriage() {
  const valid = await marriageFormRef.value?.validate().catch(() => false)
  if (!valid) return
  savingMarriage.value = true
  try {
    await addMarriage(familyId.value, {
      ...marriageForm,
      husbandId: marriageForm.husbandId!,
      wifeId: marriageForm.wifeId!,
    })
    ElMessage.success('配偶关系已添加')
    marriageFormVisible.value = false
    drawerVisible.value = false
    reloadTree()
  } finally {
    savingMarriage.value = false
  }
}

// ---------------- 导出长图 ----------------
const exporting = ref(false)

/**
 * 导出前把画布内 background-image 头像替换为 dataURL。
 * X6 导出把 SVG 序列化为 data URL 再绘制，SVG 以 image 模式加载时不允许引用外部资源，
 * 因此外链头像（COS 签名 URL）在长图中会消失，必须内联为 dataURL。
 * 取图走后端同源代理 /v1/files/raw/{key}（COS 桶未配置 CORS 也可用）。
 * 返回还原函数，导出结束后恢复原 URL（避免大 dataURL 常驻内存）。
 */
async function inlineAvatars(): Promise<() => void> {
  if (!graph) return () => {}
  const els = Array.from(graph.container.querySelectorAll<HTMLElement>('.avatar'))
  const restore: Array<() => void> = []
  const token = localStorage.getItem('fh_token') ?? ''
  await Promise.all(
    els.map(async (el) => {
      const bg = el.style.backgroundImage
      const m = bg?.match(/url\("?'?([^")']+)"?'?\)/)
      if (!m) return
      const url = m[1]
      if (url.startsWith('data:')) return
      try {
        // 跨域对象存储 URL → 提取对象键改走同源代理；同源地址直接取
        let fetchUrl = url
        if (/^https?:\/\//.test(url) && !url.startsWith(window.location.origin)) {
          const key = decodeURIComponent(new URL(url).pathname.replace(/^\/+/, ''))
          fetchUrl = `/api/v1/files/raw/${key}`
        }
        const resp = await fetch(fetchUrl, {
          headers: token ? { Authorization: `Bearer ${token}` } : {},
        })
        if (!resp.ok) {
          console.warn('[导出] 头像代理请求失败:', fetchUrl, resp.status)
          return
        }
        const blob = await resp.blob()
        const dataUrl = await new Promise<string>((resolve, reject) => {
          const reader = new FileReader()
          reader.onload = () => resolve(reader.result as string)
          reader.onerror = reject
          reader.readAsDataURL(blob)
        })
        el.style.backgroundImage = `url(${dataUrl})`
        restore.push(() => {
          el.style.backgroundImage = bg
        })
      } catch {
        // 取图失败（代理异常等）：跳过该头像，保持原样
        console.warn('[导出] 头像内联失败:', url)
      }
    })
  )
  return () => restore.forEach((fn) => fn())
}

async function handleExportPng() {
  if (!graph) return
  exporting.value = true
  // 明确的"正在生成"全屏提示：大族谱导出耗时会随人数增长
  const loading = ElLoading.service({
    lock: true,
    text: '正在生成族谱长图，族人越多耗时越久，请耐心等待…',
    background: 'rgba(250, 246, 236, 0.75)',
  })
  // 导出插件内部会吞掉异常（如画布尺寸超限），用超时兜底收尾。
  // 注意：不要设小——百人级头像逐个转 dataURL 加大画布渲染可能耗时数分钟级增长，
  // 此超时仅防"永不回调"的死等，不限制正常导出
  let restore: (() => void) | null = null
  /** 导出是否已结束：超时后置 true，防止迟到的 toPNG 回调再次触发下载 */
  let exportFinished = false
  const timeout = window.setTimeout(() => {
    exportFinished = true
    restore?.() // 超时同样还原头像 URL，避免内联的大 dataURL 常驻内存
    loading.close()
    exporting.value = false
    ElMessage.error('导出耗时过长已中止，族谱过大请稍后重试')
  }, 120000)
  try {
    restore = await inlineAvatars()
    graph.toPNG(
      (dataUrl: string) => {
        if (exportFinished) return // 已按超时收尾，忽略迟到的回调
        window.clearTimeout(timeout)
        exportFinished = true
        restore?.()
        loading.close()
        exporting.value = false
        if (!dataUrl) {
          ElMessage.error('导出失败，请重试')
          return
        }
        const link = document.createElement('a')
        link.download = `族谱-${new Date().toISOString().slice(0, 10)}.png`
        link.href = dataUrl
        link.click()
        ElMessage.success('长图已导出')
      },
      // ratio 为导出倍率（3.x 用 ratio 而非 scale）
      {
        padding: 40,
        backgroundColor: '#faf6ec',
        quality: 0.95,
        ratio: 2,
      }
    )
  } catch {
    window.clearTimeout(timeout)
    exportFinished = true
    restore?.()
    loading.close()
    exporting.value = false
    ElMessage.error('导出失败，请重试')
  }
}

// ---------------- 回收站 ----------------
const recycleVisible = ref(false)
const recycleList = ref<PersonVO[]>([])
const restoringId = ref<string | null>(null)

async function openRecycleBin() {
  recycleVisible.value = true
  try {
    const res = await getRecycleBin(familyId.value)
    recycleList.value = res.data
  } catch {
    recycleList.value = []
  }
}

async function handleRestore(p: PersonVO) {
  restoringId.value = p.id
  try {
    await restorePerson(familyId.value, p.id)
    ElMessage.success(`已恢复「${p.name}」`)
    recycleList.value = recycleList.value.filter((x) => x.id !== p.id)
    reloadTree()
  } finally {
    restoringId.value = null
  }
}

// ---------------- 人物合并 ----------------
const mergeVisible = ref(false)
const merging = ref(false)
const mergeSource = ref<PersonVO | null>(null)
const mergeTargetId = ref<string | null>(null)

const mergeCandidates = computed(() => {
  const source = mergeSource.value
  if (!source) return []
  return treeData.value.persons.filter(
    (p) => p.id !== source.id && (source.gender === 0 || p.gender === source.gender)
  )
})

function openMerge(m: PersonVO) {
  mergeSource.value = m
  mergeTargetId.value = null
  mergeVisible.value = true
}

async function handleMerge() {
  if (!mergeSource.value || !mergeTargetId.value) return
  merging.value = true
  try {
    await mergePerson(familyId.value, mergeSource.value.id, mergeTargetId.value)
    ElMessage.success('合并完成')
    mergeVisible.value = false
    drawerVisible.value = false
    reloadTree()
  } finally {
    merging.value = false
  }
}

async function handleDeletePerson(m: PersonVO) {
  const confirmed = await ElMessageBox.confirm(
    `确定删除「${m.name}」吗？删除后将进入回收站，管理员可随时恢复。`,
    '删除族人',
    { type: 'warning' }
  ).catch(() => false)
  if (!confirmed) return
  try {
    await deletePerson(familyId.value, m.id)
    ElMessage.success('已删除')
    drawerVisible.value = false
    reloadTree()
  } catch {
    // 错误提示已由拦截器统一处理（如有后代会提示不能删除）
  }
}

function openDivorceDialog() {
  divorceRemoveId.value = null
  divorceVisible.value = true
}

async function handleDivorce() {
  const marriageId = selectedUnit.value?.marriage?.id
  if (!marriageId || !divorceRemoveId.value) {
    ElMessage.warning('请选择要移除的一方')
    return
  }
  divorcing.value = true
  try {
    await divorceMarriage(familyId.value, marriageId, { removePersonId: divorceRemoveId.value })
    ElMessage.success('离婚处理完成')
    divorceVisible.value = false
    drawerVisible.value = false
    reloadTree()
  } finally {
    divorcing.value = false
  }
}

function personLabel(p: PersonVO): string {
  const parts = [p.name]
  if (p.generation) parts.push(`第${p.generation}世`)
  if (p.generationName) parts.push(`${p.generationName}字辈`)
  return parts.join(' · ')
}

function genderLabel(gender: number): string {
  if (gender === 1) return '男'
  if (gender === 2) return '女'
  return '未知'
}

function handleResize() {
  // 同步移动端判定，抽屉宽度随之切换
  isMobile.value = window.innerWidth <= 768
  graph?.resize()
}

// ---------------- 触摸缩放（移动端/平板双手指捏合） ----------------
let pinch: { distance: number; scale: number } | null = null

/**
 * 清除移动端浏览器残影：X6 用 SVG + foreignObject 渲染节点，
 * iOS 等移动浏览器平移/缩放画布时对 foreignObject 区域重绘不完整，会留下旧位置的痕迹。
 * 调透明度只触发"重新合成"（缓存的旧像素还在），不足以清除；
 * 这里同步地隐藏再恢复容器（同一帧内完成，无可见闪烁），
 * 迫使浏览器丢弃画布的光栅缓存并完整重绘。
 */
function nudgeRepaint() {
  const el = containerRef.value
  if (!el || el.style.display === 'none') return
  el.style.display = 'none'
  void el.offsetHeight
  el.style.display = ''
}

let repaintRafId = 0
let lastPanAt = 0

/**
 * 仅 WebKit（iOS/iPadOS Safari、Mac Safari）存在 foreignObject 光栅缓存残影，
 * 需要逐帧强制重绘；Chromium（安卓/PC）重绘正常，逐帧 reflow 只会造成
 * 性能灾难（安卓 Chrome 手势打断 pointer 流 → pan:end 丢失 → 循环无法停止 → 整页卡死）。
 * iPadOS 13+ Safari 请求桌面网站时 UA 是 Macintosh，需用触摸点数辅助识别。
 */
const NEEDS_REPAINT_WORKAROUND =
  typeof navigator !== 'undefined' &&
  (/iP(hone|od|ad)/.test(navigator.userAgent) ||
    (/Safari/.test(navigator.userAgent) && !/Chrome|Chromium|Edg|OPR/.test(navigator.userAgent)) ||
    (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1))

/** 平移/捏合进行中：逐帧强制重绘，边拖边清残影（仅 WebKit 启用） */
function ensureRepaintLoop() {
  if (!NEEDS_REPAINT_WORKAROUND) return
  lastPanAt = performance.now()
  if (repaintRafId) return
  const loop = () => {
    nudgeRepaint()
    // 兜底：pan:end 因浏览器手势取消/事件流中断而丢失时，
    // pan 事件停止 250ms 后自动结束循环，避免逐帧 reflow 死循环拖垮页面
    if (performance.now() - lastPanAt > 250) {
      repaintRafId = 0
      nudgeRepaint()
      return
    }
    repaintRafId = requestAnimationFrame(loop)
  }
  repaintRafId = requestAnimationFrame(loop)
}

function stopRepaintLoop() {
  if (repaintRafId) {
    cancelAnimationFrame(repaintRafId)
    repaintRafId = 0
  }
}

/** 手势结束：停止逐帧清理并做最后一次完整重绘 */
function stopRepaintAndFinalNudge() {
  stopRepaintLoop()
  nudgeRepaint()
}

function touchDistance(touches: TouchList): number {
  const a = touches[0]
  const b = touches[1]
  return Math.hypot(a.clientX - b.clientX, a.clientY - b.clientY)
}

function handleTouchStart(e: TouchEvent) {
  if (e.touches.length === 2 && graph) {
    pinch = { distance: touchDistance(e.touches), scale: graph.zoom() }
  }
}

function handleTouchMove(e: TouchEvent) {
  const el = containerRef.value
  if (e.touches.length !== 2 || !pinch || !graph || !el) return
  const distance = touchDistance(e.touches)
  const scale = Math.min(3, Math.max(0.2, pinch.scale * (distance / pinch.distance)))
  const rect = el.getBoundingClientRect()
  const cx = (e.touches[0].clientX + e.touches[1].clientX) / 2 - rect.left
  const cy = (e.touches[0].clientY + e.touches[1].clientY) / 2 - rect.top
  graph.zoom(scale, { absolute: true, center: { x: cx, y: cy }, minScale: 0.2, maxScale: 3 })
  // 捏合缩放不触发 X6 的 pan 事件，这里主动启动逐帧清残影
  ensureRepaintLoop()
  // 阻止页面滚动，同时阻止冒泡到 document.body 上的 X6 平移处理器，避免捏合时画布漂移
  e.preventDefault()
  e.stopPropagation()
}

function handleTouchEnd(e: TouchEvent) {
  if (e.touches.length < 2) {
    if (pinch) stopRepaintAndFinalNudge()
    pinch = null
  }
}

onMounted(async () => {
  await loadHouseholds()
  await reloadTree()
  window.addEventListener('resize', handleResize)
  const el = containerRef.value
  if (el) {
    el.addEventListener('touchstart', handleTouchStart, { passive: false })
    el.addEventListener('touchmove', handleTouchMove, { passive: false })
    el.addEventListener('touchend', handleTouchEnd)
    el.addEventListener('touchcancel', handleTouchEnd)
    // 触摸设备的单击/长按判定（touch 事件链，不被安卓手势机制打断）
    el.addEventListener('touchstart', onTreeTouchStart)
    el.addEventListener('touchmove', onTreeTouchMove)
    el.addEventListener('touchend', onTreeTouchEnd, { passive: false })
    el.addEventListener('touchcancel', cancelPress)
    // 鼠标的单击/长按判定（window 捕获阶段，不被 X6 拖动处理拦截）
    window.addEventListener('pointerdown', onCanvasPointerDown, true)
    window.addEventListener('pointermove', onCanvasPointerMove, true)
    window.addEventListener('pointerup', onCanvasPointerUp, true)
    window.addEventListener('pointercancel', onCanvasPointerCancel, true)
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  const el = containerRef.value
  if (el) {
    el.removeEventListener('touchstart', handleTouchStart)
    el.removeEventListener('touchmove', handleTouchMove)
    el.removeEventListener('touchend', handleTouchEnd)
    el.removeEventListener('touchcancel', handleTouchEnd)
    el.removeEventListener('touchstart', onTreeTouchStart)
    el.removeEventListener('touchmove', onTreeTouchMove)
    el.removeEventListener('touchend', onTreeTouchEnd)
    el.removeEventListener('touchcancel', cancelPress)
  }
  window.removeEventListener('pointerdown', onCanvasPointerDown, true)
  window.removeEventListener('pointermove', onCanvasPointerMove, true)
  window.removeEventListener('pointerup', onCanvasPointerUp, true)
  window.removeEventListener('pointercancel', onCanvasPointerCancel, true)
  // 停止逐帧重绘循环，销毁实例释放内存
  stopRepaintLoop()
  clearPressTimer()
  clearTipAutoHide()
  graph?.dispose()
  graph = null
})
</script>

<style scoped>
.tree-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: calc(100vh - 130px);
}

.toolbar {
  display: flex;
  align-items: center;
  /* 搜索框、图例、按钮按顺序靠左排列（不推到右侧） */
  justify-content: flex-start;
  flex-wrap: wrap;
  gap: 8px;
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.legend {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--text-muted);
}

.dot {
  display: inline-block;
  width: 18px;
  height: 2px;
  background: #c88bb5;
  border-radius: 2px;
}

.tree-container {
  flex: 1;
  width: 100%;
  min-height: 420px;
  background: #f8f2e2;
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  overflow: hidden;
  box-shadow: var(--shadow-card);
  /* 防止手机端长按节点触发系统文本选择/放大镜菜单 */
  -webkit-touch-callout: none;
  -webkit-user-select: none;
  user-select: none;
}

/* 关系称谓浮层 */
.relation-tip {
  position: fixed;
  z-index: 3000;
  background: rgba(31, 20, 8, 0.94);
  color: #f0dfb8;
  font-size: 12px;
  line-height: 1.7;
  padding: 6px 12px;
  border-radius: 6px;
  border: 1px solid rgba(212, 169, 94, 0.45);
  pointer-events: none;
  white-space: pre-line;
  transform: translate(-50%, calc(-100% - 14px));
  max-width: 360px;
}

/* 抽屉档案卡 */
.member-card {
  border: 1px solid var(--gold-border);
  border-radius: 10px;
  padding: 14px;
  margin-bottom: 14px;
}

.member-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.member-head h4 {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 16px;
  letter-spacing: 1px;
}

.bound-tip {
  color: var(--gold-500);
  font-size: 12px;
}

.biography,
.relation-block {
  margin-top: 10px;
}

.biography h5,
.relation-block h5 {
  font-family: var(--font-kai);
  color: var(--gold-500);
  font-size: 13px;
  letter-spacing: 1px;
  margin-bottom: 4px;
}

.bio-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.relation-block h4 {
  font-family: var(--font-kai);
  color: var(--gold-500);
  font-size: 14px;
  letter-spacing: 1px;
  margin-bottom: 6px;
}

.biography p,
.relation-block p {
  color: var(--text-body);
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.member-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  flex-wrap: wrap;
}

.marriage-block {
  background: #faf3e0;
  border: 1px solid var(--gold-border);
  border-radius: 10px;
  padding: 12px 14px;
}

.marriage-note {
  color: var(--text-muted);
  font-size: 12px;
}

.drawer-actions {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 20px;
  background: var(--card);
  border-top: 1px solid var(--gold-border);
  display: flex;
  gap: 8px;
}

.divorce-tip {
  margin-bottom: 12px;
}

.recycle-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 360px;
  overflow-y: auto;
}

.recycle-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  border: 1px solid var(--gold-border);
  border-radius: 8px;
}

.recycle-item .rname {
  font-family: var(--font-kai);
  color: var(--text-title);
}

.divorce-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

@media (max-width: 768px) {
  .tree-page {
    height: calc(100vh - 240px);
  }

  .legend {
    display: none;
  }
}
</style>

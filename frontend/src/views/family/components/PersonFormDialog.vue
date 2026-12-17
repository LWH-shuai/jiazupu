<template>
  <!-- 长表单：禁用遮罩点击/ESC 关闭，防止误触丢失内容 -->
  <el-dialog
    v-model="visible"
    :title="person ? `编辑 ${person.name}` : '添加族人'"
    width="560px"
    class="person-form-dialog"
    :close-on-click-modal="false"
    :close-on-press-escape="false"
    @closed="resetForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="姓名" prop="name">
        <el-input v-model="form.name" placeholder="族人姓名" maxlength="50" />
      </el-form-item>
      <el-row :gutter="12">
        <el-col :span="12">
          <el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
              <el-radio :value="0">未知</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="是否在世">
            <el-radio-group v-model="isLiving" @change="handleLivingChange">
              <el-radio :value="1">在世</el-radio>
              <el-radio :value="0">离世</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 出生/去世时间各占一行，避免手机端时间显示不全；
           :editable="false" 禁止键盘输入只能面板选择（readonly 会连面板一起禁用），
           @keydown.prevent + DOM readonly 兜底拦截手机端软键盘弹出 -->
      <el-form-item label="出生时间">
        <el-date-picker
          ref="birthPickerRef"
          v-model="form.birthDate"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="点击选择出生时间"
          :editable="false"
          style="width: 100%"
          @keydown.prevent
        />
      </el-form-item>
      <el-form-item v-if="isLiving === 0" label="去世时间">
        <el-date-picker
          ref="deathPickerRef"
          v-model="form.deathDate"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          placeholder="点击选择去世时间"
          :editable="false"
          style="width: 100%"
          @keydown.prevent
        />
      </el-form-item>
      <!-- 离世时可上传遗照（person.photo_url，走 COS 通用上传） -->
      <el-form-item v-if="isLiving === 0" label="遗照">
        <div class="photo-field">
          <el-upload
            :show-file-list="false"
            accept="image/*"
            :auto-upload="false"
            :on-change="handlePhotoChange"
          >
            <div v-if="form.photoKey" class="photo-preview">
              <img :src="photoPreview" alt="遗照" />
            </div>
            <div v-else v-loading="photoUploading" class="photo-empty">
              <el-icon><Plus /></el-icon>
              <span>上传照片</span>
            </div>
          </el-upload>
          <div v-if="form.photoKey" class="photo-actions">
            <el-button size="small" text type="danger" @click="form.photoKey = ''; photoPreview = ''">移除照片</el-button>
          </div>
        </div>
      </el-form-item>
      <el-row :gutter="12">
        <el-col :xs="24" :span="12">
          <el-form-item label="世数">
            <el-input-number
              v-if="!memberSelfEdit"
              v-model="form.generation"
              :min="1"
              :max="100"
              placeholder="第几世"
              controls-position="right"
              style="width: 100%"
            />
            <span v-else class="readonly-text">第 {{ form.generation }} 世</span>
          </el-form-item>
        </el-col>
        <el-col :xs="24" :span="12">
          <el-form-item label="字辈">
            <!-- 字辈只能从家族配置的辈分字中选择，不允许手动输入 -->
            <el-select
              v-if="!memberSelfEdit"
              v-model="form.generationName"
              :disabled="generationOptions.length === 0"
              filterable
              clearable
              placeholder="选择字辈"
              style="width: 100%"
            >
              <el-option
                v-for="c in generationOptions"
                :key="c"
                :label="generationMeta[c] ? `${c}字辈 · 第${generationMeta[c]}世` : `${c}字辈`"
                :value="c"
              />
            </el-select>
            <span v-else class="readonly-text">{{ form.generationName ? `${form.generationName}字辈` : '-' }}</span>
            <div v-if="!memberSelfEdit && generationOptions.length === 0" class="readonly-tip">
              本家族尚未配置辈分字，请先在「家族管理 → 字辈设置」中配置
            </div>
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="所属分支" v-if="!person && !memberSelfEdit">
        <el-select v-model="form.householdId" clearable placeholder="选择家庭分支（可选）" style="width: 100%">
          <el-option v-for="h in households" :key="h.id" :label="h.name" :value="h.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="父亲">
        <!-- 父亲关联决定树的挂载结构，仅家族/分支管理员可修改，防止误绑毁树 -->
        <el-select
          v-if="!memberSelfEdit && familyStore.canEditGenealogy"
          v-model="form.fatherId"
          filterable
          clearable
          placeholder="选择父亲（可选）"
          style="width: 100%"
        >
          <el-option v-for="p in fatherOptions" :key="p.id" :value="p.id" :label="personLabel(p)">
            <span>{{ personLabel(p) }}</span>
            <el-tag v-if="fatherRelationTag(p)" size="small" type="success" style="margin-left: 8px">
              {{ fatherRelationTag(p) }}
            </el-tag>
          </el-option>
        </el-select>
        <span v-else class="readonly-text">
          {{ fatherName }}
          <span v-if="!memberSelfEdit" class="readonly-tip">（父亲关联仅家族/分支管理员可修改）</span>
        </span>
      </el-form-item>
      <el-form-item label="母亲">
        <el-select
          v-if="!memberSelfEdit"
          v-model="form.motherId"
          filterable
          clearable
          :placeholder="motherPlaceholder"
          style="width: 100%"
        >
          <el-option v-for="p in motherOptions" :key="p.id" :value="p.id" :label="personLabel(p)">
            <span>{{ personLabel(p) }}</span>
            <el-tag v-if="motherRelationTag(p)" size="small" type="success" style="margin-left: 8px">
              {{ motherRelationTag(p) }}
            </el-tag>
          </el-option>
        </el-select>
        <span v-else class="readonly-text">{{ motherName }}</span>
      </el-form-item>
      <el-form-item label="籍贯">
        <el-input v-model="form.originPlace" placeholder="选填" maxlength="200" />
      </el-form-item>
      <el-form-item label="生平简介">
        <el-input v-model="form.biography" type="textarea" :rows="3" placeholder="生平事迹、经历（选填）" maxlength="10000" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { addPerson, updatePerson, type MarriageVO, type PersonVO } from '@/api/genealogy'
import type { HouseholdVO } from '@/api/family'
import { uploadFile } from '@/api/file'
import { useFamilyStore } from '@/stores/family'

const props = defineProps<{
  modelValue: boolean
  familyId: string
  person: PersonVO | null
  persons: PersonVO[]
  households: HouseholdVO[]
  /** 婚姻关系，用于母亲选项随父亲的夫妻关系联动 */
  marriages?: MarriageVO[]
  /** 成员模式：仅可修改自己的基础信息（结构字段只读展示） */
  memberSelfEdit?: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
  (e: 'saved'): void
}>()

const familyStore = useFamilyStore()
const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const formRef = ref<FormInstance>()
const saving = ref(false)
const isLiving = ref(1)

const birthPickerRef = ref()
const deathPickerRef = ref()

/** 给日期选择器内部原生 input 加 readonly：手机端聚焦不弹软键盘，且不影响面板打开
 * （Element Plus 组件 prop readonly 才会连面板一起禁用） */
function lockPickerInput(pickerEl: HTMLElement | undefined) {
  pickerEl?.querySelectorAll<HTMLInputElement>('input').forEach((input) => {
    input.setAttribute('readonly', 'readonly')
  })
}

const form = reactive({
  householdId: null as string | null,
  name: '',
  gender: 0,
  fatherId: null as string | null,
  motherId: null as string | null,
  generation: null as number | null,
  generationName: '',
  birthDate: '',
  deathDate: '',
  sortYear: null as number | null,
  isLiving: 1,
  originPlace: '',
  biography: '',
  /** 照片 storageKey（保存用；预览地址单独存 photoPreview） */
  photoKey: '',
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
}

/** 家族配置的辈分字列表（顺序即辈分顺序，与字辈设置页一致） */
const configuredChars = computed(() =>
  (familyStore.detail?.generationChars ?? '')
    .split(',')
    .map((c) => c.trim())
    .filter(Boolean)
)

/** 字辈下拉选项：来源为家族配置的辈分字；编辑旧数据时把已有字辈合并进选项，避免回显异常 */
const generationOptions = computed(() => {
  const current = form.generationName?.trim()
  if (current && !configuredChars.value.includes(current)) {
    return [...configuredChars.value, current]
  }
  return configuredChars.value
})

/** 父/母候选公共过滤：世数限制（父辈世数编号须小于本人，第一世为祖宗）+ 分支限制（选了分支则同分支） */
function filterParentPool(pool: PersonVO[]): PersonVO[] {
  const selfGen = form.generation
  if (selfGen != null) {
    pool = pool.filter((p) => p.generation == null || p.generation < selfGen)
  }
  if (form.householdId) {
    pool = pool.filter((p) => p.householdId === form.householdId)
  }
  return pool
}

/** 当前已选值若被过滤条件排除仍保留在选项首位（避免编辑回显异常），由保存时校验兜底 */
function keepSelected(pool: PersonVO[], selectedId: string | null): PersonVO[] {
  if (!selectedId || pool.some((p) => p.id === selectedId)) return pool
  const cur = props.persons.find((p) => p.id === selectedId)
  return cur ? [cur, ...pool] : pool
}

const fatherOptions = computed(() => {
  let pool = props.persons.filter((p) => p.gender === 1 && p.id !== props.person?.id)
  pool = filterParentPool(pool)
  // 选了母亲时：母亲的配偶置顶展示，便于点击即完成父亲关联
  if (form.motherId && motherSpouseMap.value.size > 0) {
    const spouses = pool.filter((p) => motherSpouseMap.value.has(p.id))
    const rest = pool.filter((p) => !motherSpouseMap.value.has(p.id))
    pool = [...spouses, ...rest]
  }
  return keepSelected(pool, form.fatherId)
})

// 所选父亲通过婚姻关系关联的配偶（含已离异，标注区分）
const fatherSpouseMap = computed(() => {
  const map = new Map<string, boolean>()
  if (!form.fatherId) return map
  for (const m of props.marriages ?? []) {
    if (m.husbandId === form.fatherId) map.set(m.wifeId, !m.divorceDateDesc)
  }
  return map
})

// 所选母亲通过婚姻关系关联的丈夫（含已离异，标注区分）
const motherSpouseMap = computed(() => {
  const map = new Map<string, boolean>()
  if (!form.motherId) return map
  for (const m of props.marriages ?? []) {
    if (m.wifeId === form.motherId) map.set(m.husbandId, !m.divorceDateDesc)
  }
  return map
})

const motherOptions = computed(() => {
  let pool = props.persons.filter((p) => p.gender === 2 && p.id !== props.person?.id)
  pool = filterParentPool(pool)
  // 选了父亲：母亲只能是该父亲的配偶（无配偶记录则无可选项）；未离异在前，已离异在后
  if (form.fatherId) {
    pool = pool.filter((p) => fatherSpouseMap.value.has(p.id))
    const married = pool.filter((p) => fatherSpouseMap.value.get(p.id) === true)
    const divorced = pool.filter((p) => fatherSpouseMap.value.get(p.id) === false)
    pool = [...married, ...divorced]
  }
  return keepSelected(pool, form.motherId)
})

/** 母亲下拉提示：未选父亲 / 选了有配偶的父亲 / 选了无配偶的父亲 */
const motherPlaceholder = computed(() => {
  if (!form.fatherId) return '选择母亲（可选）'
  return fatherSpouseMap.value.size > 0 ? '选择母亲（仅限所选父亲的配偶）' : '所选父亲暂无配偶记录'
})

/** 母亲是否为所选父亲的配偶，返回标注文案（null 表示非配偶） */
function motherRelationTag(p: PersonVO): string | null {
  const current = fatherSpouseMap.value.get(p.id)
  if (current === undefined) return null
  return current ? '配偶' : '已离异'
}

/** 父亲是否为所选母亲的配偶，返回标注文案（null 表示非配偶） */
function fatherRelationTag(p: PersonVO): string | null {
  const current = motherSpouseMap.value.get(p.id)
  if (current === undefined) return null
  return current ? '配偶' : '已离异'
}

const fatherName = computed(() => {
  const f = props.persons.find((p) => p.id === props.person?.fatherId)
  return f ? f.name : '-'
})
const motherName = computed(() => {
  const m = props.persons.find((p) => p.id === props.person?.motherId)
  return m ? m.name : '-'
})

function personLabel(p: PersonVO): string {
  const parts = [p.name]
  if (p.generation) parts.push(`第${p.generation}世`)
  if (p.generationName) parts.push(`${p.generationName}字辈`)
  return parts.join(' · ')
}

// 打开时回填数据（回填期间不触发母亲自动带出）
watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    // 锁定时间选择器内部 input（原生 readonly）：软键盘不弹出，点击面板仍正常
    nextTick(() => {
      lockPickerInput(birthPickerRef.value?.$el)
      lockPickerInput(deathPickerRef.value?.$el)
    })
    suppressAutoFill.value = true
    const p = props.person
    form.name = p?.name ?? ''
    form.gender = p?.gender ?? 0
    form.householdId = p?.householdId ?? null
    form.fatherId = p?.fatherId ?? null
    form.motherId = p?.motherId ?? null
    form.generation = p?.generation ?? null
    form.generationName = p?.generationName ?? ''
    form.birthDate = p?.birthDate ?? ''
    form.deathDate = p?.deathDate ?? ''
    form.sortYear = p?.sortYear ?? null
    form.originPlace = p?.originPlace ?? ''
    form.biography = p?.biography ?? ''
    form.photoKey = p?.photoKey ?? ''
    photoPreview.value = p?.photoUrl ?? ''
    isLiving.value = p ? (p.isLiving === 1 ? 1 : 0) : 1
    nextTick(() => {
      suppressAutoFill.value = false
    })
  }
)

const suppressAutoFill = ref(false)

// 选择父亲后：若其通过婚姻关系只有一位在配（未离异）配偶，自动带出为母亲；
// 所选父亲没有任何配偶记录时，清空已选母亲（母亲只能来自父亲的配偶）
watch(
  () => form.fatherId,
  (fid) => {
    if (suppressAutoFill.value) return
    const spouses = (props.marriages ?? []).filter(
      (m) => m.husbandId === fid && !m.divorceDateDesc
    )
    if (spouses.length === 1) {
      const wifeId = spouses[0].wifeId
      if (form.motherId !== wifeId) form.motherId = wifeId
    } else if (fid && fatherSpouseMap.value.size === 0 && form.motherId) {
      form.motherId = null
      ElMessage.info('所选父亲暂无配偶记录，已清空母亲')
    }
  }
)

// 选择母亲后：若其通过婚姻关系只有一位在配（未离异）丈夫，自动带出为父亲（双向联动）
watch(
  () => form.motherId,
  () => {
    if (suppressAutoFill.value) return
    const husbands = (props.marriages ?? []).filter(
      (m) => m.wifeId === form.motherId && !m.divorceDateDesc
    )
    if (husbands.length !== 1) return
    const husbandId = husbands[0].husbandId
    if (form.fatherId !== husbandId) form.fatherId = husbandId
  }
)

/** 字辈 → 世数映射：配置顺序 + 基准世代（如基准 5，第 1 个字辈 = 第 5 世）；不在配置中的字辈无映射 */
const generationMeta = computed(() => {
  const map: Record<string, number> = {}
  const base = familyStore.detail?.generationBase ?? 1
  configuredChars.value.forEach((c, i) => {
    map[c] = base + i
  })
  return map
})

// 选择字辈后：世数自动根据辈分字配置回显（编辑回填期间不覆盖原值；不在配置中的字辈不动）
watch(
  () => form.generationName,
  (val) => {
    if (suppressAutoFill.value) return
    if (!val) return
    const gen = generationMeta.value[val]
    if (gen != null) form.generation = gen
  }
)

// 修改世数后：字辈自动跟随（世数与辈分字一一对应）；世数超出辈分字配置范围时清空字辈
watch(
  () => form.generation,
  (val) => {
    if (suppressAutoFill.value) return
    if (val == null) return
    const idx = val - (familyStore.detail?.generationBase ?? 1)
    const target = idx >= 0 && idx < configuredChars.value.length ? configuredChars.value[idx] : ''
    if (form.generationName !== target) form.generationName = target
  }
)

/** 父母世数校验：父辈世数必须小于本人世数（第一世为祖宗）；返回违反描述列表 */
function parentGenerationIssues(): string[] {
  const issues: string[] = []
  const gen = form.generation
  if (gen == null) return issues
  const father = props.persons.find((p) => p.id === form.fatherId)
  if (father?.generation != null && father.generation >= gen) {
    issues.push(`「${father.name}」是第${father.generation}世，不能作为第${gen}世族人的父亲`)
  }
  const mother = props.persons.find((p) => p.id === form.motherId)
  if (mother?.generation != null && mother.generation >= gen) {
    issues.push(`「${mother.name}」是第${mother.generation}世，不能作为第${gen}世族人的母亲`)
  }
  return issues
}

// 选父母 / 改世数时实时提醒世数关系错误（同一操作批量触发的变更会合并为一次提示）
watch(
  () => [form.fatherId, form.motherId, form.generation],
  () => {
    if (suppressAutoFill.value) return
    const issues = parentGenerationIssues()
    if (issues.length) {
      ElMessage.warning(`世数关系有误：${issues.join('；')}`)
    }
  }
)

// 切回在世时清空离世时间
function handleLivingChange(val: number) {
  if (val === 1) form.deathDate = ''
  // 切换到「离世」时去世时间选择器（v-if）新渲染，需要重新锁定 input
  if (val === 0 && visible.value) {
    nextTick(() => lockPickerInput(deathPickerRef.value?.$el))
  }
}

const photoUploading = ref(false)
/** 照片预览地址（签名 URL，仅展示用；保存只传 storageKey） */
const photoPreview = ref('')

/** 遗照上传：走 COS 通用上传（bizType=person/image），仅允许图片，前端限 10MB。
 * 库中 photo_url 存 storageKey（短、稳定），预览用返回的签名 accessUrl */
async function handlePhotoChange(file: UploadFile) {
  const raw = file.raw
  if (!raw) return
  if (!raw.type.startsWith('image/')) {
    ElMessage.warning('请选择图片文件')
    return
  }
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return
  }
  photoUploading.value = true
  try {
    const res = await uploadFile(raw, 'person', props.familyId, 'image')
    form.photoKey = res.storageKey
    photoPreview.value = res.accessUrl
    ElMessage.success('照片上传成功')
  } finally {
    photoUploading.value = false
  }
}

function resetForm() {
  formRef.value?.resetFields()
}

async function handleSave() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  // 父母世数校验：父辈世数应小于本人世数，违反时弹确认强提醒（允许管理员知情后继续）
  const issues = parentGenerationIssues()
  if (issues.length) {
    const confirmed = await ElMessageBox.confirm(
      `${issues.join('；')}。父辈世数应小于本人世数（第一世为祖宗），确认仍要保存吗？`,
      '世数关系提醒',
      { type: 'warning', confirmButtonText: '仍要保存', cancelButtonText: '返回修改' }
    ).catch(() => false)
    if (!confirmed) return
  }
  saving.value = true
  try {
    const payload = {
      ...form,
      isLiving: isLiving.value,
      birthDate: form.birthDate || '',
      deathDate: isLiving.value === 1 ? '' : form.deathDate || '',
      householdId: form.householdId || undefined,
      fatherId: form.fatherId || undefined,
      motherId: form.motherId || undefined,
      // 库中 photo_url 存 storageKey（photoKey），不能把预览用的签名 URL 存库
      photoUrl: form.photoKey || '',
    }
    if (props.person) {
      await updatePerson(props.familyId, props.person.id, payload)
    } else {
      await addPerson(props.familyId, payload)
    }
    ElMessage.success('保存成功')
    visible.value = false
    emit('saved')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.readonly-text {
  color: var(--text-muted);
  font-size: 14px;
  line-height: 32px;
}

.readonly-tip {
  font-size: 12px;
  color: var(--text-muted);
}

/* 遗照上传 */
.photo-field {
  display: flex;
  align-items: flex-end;
  gap: 12px;
}

.photo-empty {
  width: 80px;
  height: 100px;
  border: 1px dashed var(--gold-border, #d4a95e);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: var(--text-muted, #999);
  font-size: 12px;
  cursor: pointer;
  background: var(--card, #fff);
}

.photo-empty .el-icon {
  font-size: 22px;
}

.photo-preview {
  width: 80px;
  height: 100px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid var(--gold-border, #d4a95e);
}

.photo-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.photo-actions {
  display: flex;
  flex-direction: column;
}

/* 移动端：弹窗全宽化，表单项纵向堆叠 */
@media (max-width: 768px) {
  .person-form-dialog {
    width: 94% !important;
  }

  .person-form-dialog :deep(.el-row) {
    display: block;
  }

  .person-form-dialog :deep(.el-col) {
    max-width: 100%;
    flex: 0 0 100%;
  }
}
</style>

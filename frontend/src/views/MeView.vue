<template>
  <div class="page-container me-page">
    <!-- 用户信息卡 -->
    <el-card shadow="never" class="user-card">
      <div class="user-info">
        <el-avatar :size="60" :src="authStore.user?.avatarUrl || undefined">
          {{ authStore.user?.nickname?.charAt(0) }}
        </el-avatar>
        <div>
          <h2>{{ authStore.user?.nickname }}</h2>
          <p class="phone">{{ authStore.user?.phone }}</p>
        </div>
      </div>
      <div class="user-actions">
        <el-button type="primary" plain @click="openEdit">编辑资料</el-button>
        <el-button type="warning" plain @click="pwdDialogVisible = true">修改密码</el-button>
        <el-button type="danger" plain @click="cancelDialogVisible = true">注销账号</el-button>
        <el-button @click="handleLogout">退出登录</el-button>
      </div>
    </el-card>

    <!-- 编辑资料对话框 -->
    <el-dialog title="编辑资料" v-model="editDialogVisible" width="480px" destroy-on-close>
      <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="80px" status-icon>
        <el-form-item label="姓名" prop="nickname">
          <el-input v-model="editForm.nickname" placeholder="请输入姓名" maxlength="20" show-word-limit />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="editForm.phone" placeholder="请输入手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="editForm.gender">
            <el-radio :label="0">男</el-radio>
            <el-radio :label="1">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="头像" prop="avatarUrl">
          <el-upload
            class="avatar-uploader"
            :show-file-list="false"
            :before-upload="beforeAvatarUpload"
            :http-request="customUploadRequest"
          >
            <img v-if="editForm.avatarUrl" :src="editForm.avatarUrl" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitEdit" :loading="editLoading">保存</el-button>
      </template>
    </el-dialog>

    <!-- 修改密码对话框 -->
    <el-dialog title="修改密码" v-model="pwdDialogVisible" width="440px" destroy-on-close>
      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-width="100px" status-icon>
        <el-form-item label="当前密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" placeholder="请输入当前密码" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" placeholder="请输入新密码（至少6位）" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="pwdForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPwd" :loading="pwdLoading">确认修改</el-button>
      </template>
    </el-dialog>

    <!-- 注销账号对话框 -->
    <el-dialog title="注销账号" v-model="cancelDialogVisible" width="460px" destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon
        title="注销后账号无法恢复"
        description="将解绑你在所有家族的成员关系并清除个人资料；已投稿的家族内容会保留。现任家族管理员需先转让管理员或解散家族。"
        style="margin-bottom: 14px" />
      <el-form label-width="100px">
        <el-form-item label="登录密码">
          <el-input v-model="cancelPassword" type="password" placeholder="请输入登录密码以确认注销" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="cancelDialogVisible = false">再想想</el-button>
        <el-button type="danger" @click="submitCancel" :loading="cancelLoading" :disabled="!cancelPassword">
          确认注销
        </el-button>
      </template>
    </el-dialog>

    <el-tabs v-model="activeTab" class="me-tabs">
      <!-- 我的家族 -->
      <el-tab-pane label="我的家族" name="families">
        <el-empty v-if="myFamilies.length === 0" description="还没有加入任何家族">
          <el-button type="primary" @click="router.push('/families')">去创建/加入家族</el-button>
        </el-empty>
        <div v-else class="family-list">
          <el-card v-for="f in myFamilies" :key="f.id" shadow="hover" class="family-item" @click="router.push(`/family/${f.id}`)">
            <div class="family-item-head">
              <span class="fname">{{ f.name }}</span>
              <el-tag size="small">{{ roleLabel(f.myRole) }}</el-tag>
            </div>
            <div class="fmeta">
              {{ f.memberCount ?? 0 }} 位成员 · {{ f.personCount ?? 0 }} 名族人 · {{ f.householdCount ?? 0 }} 个分支
              <span v-if="f.householdName"> · {{ f.householdName }}</span>
            </div>
          </el-card>
        </div>
      </el-tab-pane>

      <!-- 家族成员绑定 -->
      <el-tab-pane label="家族成员绑定" name="bindings">
        <el-empty v-if="myFamilies.length === 0" description="加入家族后可绑定谱系人物" />
        <div v-else class="binding-list">
          <div v-for="b in bindings" :key="b.familyId" class="binding-item antique-frame">
            <div class="binding-info">
              <span class="bfamily">{{ b.familyName }}</span>
              <span v-if="b.personName" class="bperson">
                已绑定：<el-tag size="small" type="success">{{ b.personName }}</el-tag>
                <span v-if="b.generation" class="bgen">第 {{ b.generation }} 世</span>
              </span>
              <span v-else class="bnone">未绑定谱系人物</span>
            </div>
            <div class="binding-actions">
              <el-button type="primary" size="small" @click="openBindDialog(b)">
                {{ b.personName ? '更换绑定' : '绑定家族成员' }}
              </el-button>
              <el-button v-if="b.personName" size="small" @click="handleUnbind(b)">解除绑定</el-button>
            </div>
          </div>
        </div>
        <p class="bind-note">绑定后，族谱树中该人物将显示你的头像；每个人物只能绑定一个账号。</p>

        <el-dialog v-model="bindDialogVisible" title="绑定家族成员" width="440px">
          <el-form label-width="80px">
            <el-form-item label="家族">
              <span>{{ currentBinding?.familyName }}</span>
            </el-form-item>
            <el-form-item label="谱系人物">
              <el-select
                v-model="selectedPersonId"
                placeholder="选择要绑定的人物"
                style="width: 100%"
                :loading="personsLoading"
              >
                <el-option v-for="p in unboundPersons" :key="p.id" :value="p.id" :label="personLabel(p)" />
              </el-select>
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="bindDialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="binding" :disabled="!selectedPersonId" @click="confirmBind">
              确认绑定
            </el-button>
          </template>
        </el-dialog>
      </el-tab-pane>

      <!-- 我的投稿 -->
      <el-tab-pane label="我的投稿" name="submissions">
        <el-empty v-if="timelineSubmissions.length === 0 && museumSubmissions.length === 0" description="还没有投稿记录" />
        <template v-else>
          <h3 class="group-title">时间轴投稿</h3>
          <el-table :data="timelineSubmissions" border stripe size="small">
            <el-table-column prop="title" label="标题" min-width="140" />
            <el-table-column label="状态" width="70">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="投稿时间" width="160">
              <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <h3 class="group-title">博物馆投稿</h3>
          <el-table :data="museumSubmissions" border stripe size="small">
            <el-table-column prop="title" label="藏品名称" min-width="140" />
            <el-table-column label="状态" width="70">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="投稿时间" width="160">
              <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </template>
      </el-tab-pane>

      <!-- 我的申请 -->
      <el-tab-pane label="我的入族申请" name="join-requests">
        <el-empty v-if="joinRequests.length === 0" description="还没有入族申请记录" />
        <el-table v-else :data="joinRequests" border stripe size="small">
          <el-table-column prop="familyName" label="申请家族" min-width="120" />
          <el-table-column prop="householdName" label="分支" min-width="100">
            <template #default="{ row }">{{ row.householdName || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="reviewComment" label="审核意见" min-width="140">
            <template #default="{ row }">{{ row.reviewComment || '-' }}</template>
          </el-table-column>
          <el-table-column prop="createdAt" label="申请时间" width="160">
            <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- 我的通知 -->
      <el-tab-pane label="我的通知" name="notifications">
        <div class="notice-toolbar">
          <div class="notice-filter">
            <el-select
              v-model="noticeFamilyFilter"
              placeholder="全部家族"
              clearable
              style="width: 180px"
              @change="loadNotifications"
            >
              <el-option v-for="f in myFamilies" :key="f.id" :value="f.id" :label="f.name" />
            </el-select>
            <span v-if="notificationStore.unreadCount > 0" class="unread-tip">{{ notificationStore.unreadCount }} 条未读</span>
          </div>
          <el-button v-if="notifications.length > 0" link type="primary" @click="handleMarkAllRead">全部已读</el-button>
        </div>
        <el-empty v-if="notifications.length === 0" description="暂无通知" />
        <div v-else class="notice-list">
          <div
            v-for="n in notifications"
            :key="n.id"
            class="notice-item antique-frame"
            :class="{ unread: n.isRead === 0 }"
            @click="handleOpenNotice(n)"
          >
            <div class="notice-head">
              <span class="ntitle">{{ n.title }}</span>
              <span class="ntime">{{ formatTime(n.createdAt) }}</span>
            </div>
            <p class="ncontent">{{ n.content }}</p>
            <el-tag v-if="familyNameOf(n.familyId)" size="small" class="nfamily">{{ familyNameOf(n.familyId) }}</el-tag>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useFamilyStore } from '@/stores/family'
import { useNotificationStore } from '@/stores/notification'
import { logout, updatePerson, changePassword, cancelAccount, type UserInfo } from '@/api/auth'
import { uploadAvatar } from '@/api/file'
import { getMyFamilies, bindPerson, getMyBinding, unbindMyBinding, type FamilySimpleVO, type JoinRequestVO } from '@/api/family'
import { getGenealogyTree, type PersonVO } from '@/api/genealogy'
import { getMyJoinRequests, getMyMuseumSubmissions, getMyTimelineSubmissions } from '@/api/me'
import type { TimelineEventVO } from '@/api/timeline'
import type { MuseumItemVO } from '@/api/museum'
import {
  getMyNotifications,
  getUnreadCount,
  markAllNotificationsRead,
  markNotificationRead,
  type NotificationVO,
} from '@/api/notification'
import { roleLabel } from '@/utils/role'

const router = useRouter()
const authStore = useAuthStore()
const familyStore = useFamilyStore()
const notificationStore = useNotificationStore()

const activeTab = ref('families')
const myFamilies = ref<FamilySimpleVO[]>([])
const timelineSubmissions = ref<TimelineEventVO[]>([])
const museumSubmissions = ref<MuseumItemVO[]>([])
const joinRequests = ref<JoinRequestVO[]>([])
const notifications = ref<NotificationVO[]>([])

// ---------------- 家族成员绑定 ----------------
interface FamilyBinding {
  familyId: string
  familyName: string
  personId: string | null
  personName: string | null
  generation: number | null
}
const bindings = ref<FamilyBinding[]>([])
const bindDialogVisible = ref(false)
const currentBinding = ref<FamilyBinding | null>(null)
const unboundPersons = ref<PersonVO[]>([])
const selectedPersonId = ref('')
const personsLoading = ref(false)
const binding = ref(false)

async function loadBindings() {
  bindings.value = await Promise.all(
    myFamilies.value.map(async (f) => {
      const res = await getMyBinding(f.id).catch(() => ({ data: null }))
      return {
        familyId: f.id,
        familyName: f.name,
        personId: res.data?.personId ?? null,
        personName: res.data?.personName ?? null,
        generation: res.data?.generation ?? null,
      }
    })
  )
}

async function openBindDialog(b: FamilyBinding) {
  currentBinding.value = b
  selectedPersonId.value = b.personId ?? ''
  bindDialogVisible.value = true
  personsLoading.value = true
  try {
    const res = await getGenealogyTree(b.familyId)
    // 可选人物：未被其他账号绑定的（自己当前绑定的人物保留可选，便于更换）
    unboundPersons.value = res.data.persons.filter((p) => !p.boundUserId || p.id === b.personId)
  } finally {
    personsLoading.value = false
  }
}

function personLabel(p: PersonVO): string {
  return p.generation ? `${p.name}（第 ${p.generation} 世）` : (p.name ?? '')
}

async function confirmBind() {
  const ctx = currentBinding.value
  if (!ctx || !selectedPersonId.value) return
  const person = unboundPersons.value.find((p) => p.id === selectedPersonId.value)
  binding.value = true
  try {
    await bindPerson(ctx.familyId, selectedPersonId.value, person?.generation ?? null)
    ElMessage.success('绑定成功')
    bindDialogVisible.value = false
    ctx.personId = selectedPersonId.value
    ctx.personName = person?.name ?? null
    ctx.generation = person?.generation ?? null
  } finally {
    binding.value = false
  }
}

async function handleUnbind(b: FamilyBinding) {
  const confirmed = await ElMessageBox.confirm('解除绑定后，族谱树中该人物将不再显示你的头像。', '解除绑定', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  await unbindMyBinding(b.familyId)
  b.personId = null
  b.personName = null
  b.generation = null
  ElMessage.success('已解除绑定')
}

// ---------------- 编辑资料 ----------------
const editDialogVisible = ref(false)
const editLoading = ref(false)
const editFormRef = ref()
const editForm = reactive({
  id: '',
  phone: '',
  nickname: '',
  avatarUrl: '',
  // 性别允许不选择（null 表示未设置，提交时原样传 null，不再默认为 0）
  gender: null as number | null,
})
const editRules = {
  nickname: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' },
  ],
  // 性别为选填，不再强制选择
}

function openEdit() {
  const user = authStore.user
  if (!user) {
    ElMessage.warning('用户未登录')
    return
  }
  editForm.id = user.id
  editForm.nickname = user.nickname || ''
  editForm.phone = user.phone || ''
  editForm.avatarUrl = user.avatarUrl || ''
  // 不默认性别：未设置时保持未选中（null），由用户显式选择
  editForm.gender = user.gender ?? null
  editDialogVisible.value = true
  nextTick(() => editFormRef.value?.clearValidate())
}

const customUploadRequest = async (options: any) => {
  const { file, onSuccess, onError } = options
  try {
    const res = await uploadAvatar(file)
    if (res.code === 0 && res.data) {
      editForm.avatarUrl = res.data
      ElMessage.success('头像上传成功')
      onSuccess(res)
    } else {
      ElMessage.error(res.message || '上传失败')
      onError(new Error(res.message || '上传失败'))
    }
  } catch (error) {
    ElMessage.error('上传请求失败')
    onError(error)
  }
}

const beforeAvatarUpload = (file: File) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.error('只能上传图片文件')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

async function submitEdit() {
  try {
    await editFormRef.value?.validate()
    editLoading.value = true
    const payload: UserInfo = {
      id: editForm.id,
      phone: editForm.phone,
      nickname: editForm.nickname,
      avatarUrl: editForm.avatarUrl || null,
      // 未选择（null）原样传给后端，不转成 0；UserInfo 类型为 number，故此处显式断言
      gender: (editForm.gender ?? null) as number,
    }
    await updatePerson(payload)
    const user = authStore.user
    if (user) {
      user.nickname = editForm.nickname
      user.phone = editForm.phone
      user.avatarUrl = editForm.avatarUrl || null
      // 未选择性别时保留原值，避免把 null 写进本地缓存
      if (editForm.gender != null) {
        user.gender = editForm.gender
      }
    }
    ElMessage.success('资料已更新')
    editDialogVisible.value = false
  } catch (error) {
    if (error !== false) {
      ElMessage.error('更新失败，请检查输入')
    }
  } finally {
    editLoading.value = false
  }
}

// ---------------- 修改密码 ----------------
const pwdDialogVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref()
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})
const pwdRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule: any, value: string, callback: Function) => {
        if (value !== pwdForm.newPassword) {
          callback(new Error('两次密码输入不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

async function submitPwd() {
  try {
    await pwdFormRef.value?.validate()
    pwdLoading.value = true
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请重新登录')
    pwdDialogVisible.value = false
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
    pwdForm.confirmPassword = ''
    // 密码已变更，强制重新登录
    try {
      await logout()
    } catch {
      // 忽略登出接口异常
    }
    authStore.clear()
    // 改密登出后清空家族上下文，避免残留影响下次登录
    familyStore.reset()
    router.push('/login')
  } catch (error) {
    if (error !== false) {
      ElMessage.error('修改失败，请检查当前密码')
    }
  } finally {
    pwdLoading.value = false
  }
}

// ---------------- 注销账号 ----------------
const cancelDialogVisible = ref(false)
const cancelLoading = ref(false)
const cancelPassword = ref('')

async function submitCancel() {
  cancelLoading.value = true
  try {
    await cancelAccount({ password: cancelPassword.value })
    cancelDialogVisible.value = false
    authStore.clear()
    // 注销后清空家族上下文，避免残留影响后续页面
    familyStore.reset()
    ElMessage.success('账号已注销')
    router.push('/login')
  } finally {
    cancelLoading.value = false
  }
}

function formatTime(value: string): string {
  return value ? value.replace('T', ' ').substring(0, 16) : ''
}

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

async function loadAll() {
  const [familiesRes, timelineRes, museumRes, joinRes, noticeRes, unreadRes] = await Promise.all([
    getMyFamilies(),
    getMyTimelineSubmissions(1, 50),
    getMyMuseumSubmissions(1, 50),
    getMyJoinRequests(1, 50),
    getMyNotifications(1, 50, noticeFamilyFilter.value),
    getUnreadCount(),
  ])
  myFamilies.value = familiesRes.data
  timelineSubmissions.value = timelineRes.data.list
  museumSubmissions.value = museumRes.data.list
  joinRequests.value = joinRes.data.list
  notifications.value = noticeRes.data.list
  notificationStore.unreadCount = unreadRes.data
  await loadBindings()
}

// ---------------- 通知（家族维度过滤） ----------------
const noticeFamilyFilter = ref<string | null>(null)

function familyNameOf(familyId: string | null): string {
  if (!familyId) return ''
  return myFamilies.value.find((f) => f.id === familyId)?.name ?? ''
}

async function loadNotifications() {
  const noticeRes = await getMyNotifications(1, 50, noticeFamilyFilter.value)
  notifications.value = noticeRes.data.list
}

/** 按通知类型/目标推导跳转地址；无对应页面返回 null */
function noticeRoute(n: NotificationVO): string | null {
  const fid = n.familyId
  if (!fid) return null
  if (n.type === 'SUBMIT_PENDING') {
    // 管理员侧：待审核提醒 → 对应审核页签（提案类统一去修改提案页签）
    if (n.title?.includes('提案') || n.targetType === 'family_history') {
      return `/family/${fid}/admin?tab=proposals`
    }
    if (n.targetType === 'timeline_event') return `/family/${fid}/admin?tab=timeline-review`
    if (n.targetType === 'museum_item') return `/family/${fid}/admin?tab=museum-review`
    return `/family/${fid}/admin`
  }
  if (n.type === 'SUBMIT_APPROVED' || n.type === 'SUBMIT_REJECTED') {
    // 投稿人侧：审核结果 → 对应内容页
    if (n.targetType === 'timeline_event') return `/family/${fid}/timeline`
    if (n.targetType === 'museum_item') return `/family/${fid}/museum`
    if (n.targetType === 'family_history') return `/family/${fid}/history`
    return `/family/${fid}`
  }
  if (n.type === 'JOIN_APPROVED' || n.type === 'JOIN_REJECTED') {
    return `/family/${fid}`
  }
  if (n.targetType === 'family' && n.targetId) {
    return `/family/${n.targetId}`
  }
  return null
}

async function handleOpenNotice(n: NotificationVO) {
  if (n.isRead === 0) {
    await markNotificationRead(n.id)
    n.isRead = 1
    notificationStore.decrease()
  }
  // 跳转到关联对象（审核提醒直达对应审核页签，审核结果直达内容页）
  const target = noticeRoute(n)
  if (target) {
    router.push(target)
  }
}

async function handleMarkAllRead() {
  await markAllNotificationsRead()
  notifications.value.forEach((n) => (n.isRead = 1))
  notificationStore.clearAll()
  ElMessage.success('已全部标记已读')
}

async function handleLogout() {
  try {
    await logout()
  } finally {
    authStore.clear()
    // 登出后清空家族上下文（familyId/角色/详情）
    familyStore.reset()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}

onMounted(loadAll)
</script>

<style scoped>
.me-page {
  padding-top: 24px;
  padding-bottom: 48px;
}

.user-card {
  margin-bottom: 16px;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
}

.user-card :deep(.el-card__body) {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.user-actions {
  display: flex;
  gap: 0;
}

/* 移动端：用户卡纵向堆叠，按钮换行 */
@media (max-width: 768px) {
  .user-card :deep(.el-card__body) {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .user-actions {
    flex-wrap: wrap;
  }

  /* 绑定卡片：信息在上、按钮独占一行，避免按钮被挤到右侧溢出错位 */
  .binding-item {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }

  .binding-actions {
    display: flex;
    flex-wrap: wrap;
  }
}

.avatar-uploader .avatar {
  width: 80px;
  height: 80px;
  display: block;
  border-radius: 50%;
  object-fit: cover;
}

.avatar-uploader :deep(.el-upload) {
  border: 1px dashed var(--gold-border);
  border-radius: 50%;
  cursor: pointer;
  width: 80px;
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: var(--el-transition-duration);
}

.avatar-uploader :deep(.el-upload:hover) {
  border-color: var(--gold-500);
}

.avatar-uploader-icon {
  font-size: 28px;
  color: var(--text-muted);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-info h2 {
  font-family: var(--font-kai);
  color: var(--text-title);
  letter-spacing: 2px;
}

.phone {
  color: var(--text-muted);
  font-size: 13px;
  margin-top: 4px;
}

.family-list {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 12px;
}

.family-item {
  cursor: pointer;
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: 10px;
}

.family-item-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.fname {
  font-family: var(--font-kai);
  font-weight: 600;
  color: var(--text-title);
  letter-spacing: 1px;
}

.fmeta {
  color: var(--text-muted);
  font-size: 13px;
  margin-top: 6px;
}

.binding-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.binding-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border: 1px solid var(--gold-border);
  border-radius: 10px;
  padding: 12px 16px;
}

.binding-info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.bfamily {
  font-family: var(--font-kai);
  font-weight: 600;
  color: var(--text-title);
  letter-spacing: 1px;
}

.bperson {
  color: var(--text-body);
  font-size: 13px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.bgen {
  color: var(--text-muted);
  font-size: 12px;
}

.bnone {
  color: var(--text-muted);
  font-size: 13px;
}

.bind-note {
  color: var(--text-muted);
  font-size: 12px;
  margin-top: 12px;
}

.group-title {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 15px;
  letter-spacing: 2px;
  margin: 12px 0 8px;
}

.notice-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.notice-filter {
  display: flex;
  align-items: center;
  gap: 10px;
}

.nfamily {
  margin-top: 6px;
}

.unread-tip {
  color: #b22222;
  font-size: 13px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.notice-item {
  border-radius: 10px;
  padding: 12px 16px;
  cursor: pointer;
  border: 1px solid var(--gold-border);
  transition: box-shadow 0.2s ease;
}

.notice-item:hover {
  box-shadow: var(--shadow-card);
}

.notice-item.unread {
  border-left: 3px solid var(--gold-500);
  background: #faf3e0;
}

.notice-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ntitle {
  font-family: var(--font-kai);
  font-weight: 600;
  color: var(--text-title);
  font-size: 14px;
  letter-spacing: 1px;
}

.ntime {
  color: var(--text-muted);
  font-size: 12px;
}

.ncontent {
  color: var(--text-body);
  font-size: 13px;
  margin-top: 6px;
}
</style>

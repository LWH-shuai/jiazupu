<template>
  <div class="comment-section">
    <!-- 点赞栏 -->
    <div class="like-bar">
      <el-button :type="like.liked ? 'danger' : 'default'" size="small" round @click="onToggleLike">
        {{ like.liked ? '❤ 赞' : '♡ 赞' }} · {{ like.count }}
      </el-button>
    </div>

    <h5 class="comment-title">评论（{{ rootCount }}）</h5>

    <!-- 根评论列表 -->
    <div v-if="roots.length" class="comment-list">
      <div v-for="c in roots" :key="c.id" class="comment-item">
        <el-avatar :size="32" :src="c.avatarUrl || undefined">{{ c.nickname?.charAt(0) }}</el-avatar>
        <div class="comment-body">
          <div class="comment-head">
            <span class="cname">{{ c.nickname }}</span>
            <span class="ctime">{{ shortTime(c.createdAt) }}</span>
          </div>
          <p class="ctext">{{ c.content }}</p>

          <!-- 操作行：回复 / 删除 -->
          <div class="comment-ops">
            <el-button link type="primary" size="small" @click="startReply(c)">回复</el-button>
            <el-button
              v-if="c.userId === authStore.user?.id || familyStore.isFamilyAdmin"
              link
              type="danger"
              size="small"
              @click="handleDeleteComment(c)"
            >
              删除
            </el-button>
          </div>

          <!-- 楼中楼预览 -->
          <div v-if="c.replies?.length" class="floor">
            <div v-for="r in c.replies" :key="r.id" class="floor-item">
              <span class="cname">{{ r.nickname }}</span
              >：<span class="ctext inline">{{ r.content }}</span>
              <el-button
                v-if="r.userId === authStore.user?.id || familyStore.isFamilyAdmin"
                link
                type="danger"
                size="small"
                class="floor-del"
                @click="handleDeleteComment(r, c.id)"
              >
                删除
              </el-button>
            </div>
            <el-button
              v-if="(c.replyCount ?? 0) > c.replies.length"
              link
              type="primary"
              size="small"
              class="floor-expand"
              :loading="expandingId === c.id"
              @click="expandReplies(c)"
            >
              共 {{ c.replyCount }} 条回复
            </el-button>
          </div>

          <!-- 楼内回复输入框 -->
          <div v-if="replyTarget?.id === c.id" class="comment-input reply-input">
            <el-input
              v-model="replyText"
              :placeholder="replyPlaceholder"
              maxlength="500"
              size="small"
              @keyup.enter="submitReply"
            />
            <el-button type="primary" size="small" :loading="submitting" @click="submitReply">回复</el-button>
            <el-button size="small" @click="cancelReply">取消</el-button>
          </div>
        </div>
      </div>
    </div>
    <p v-else class="comment-empty">还没有评论，来抢沙发～</p>

    <!-- 根评论输入框 -->
    <div class="comment-input">
      <el-avatar :size="28" :src="authStore.user?.avatarUrl || undefined">
        {{ authStore.user?.nickname?.charAt(0) }}
      </el-avatar>
      <el-input
        v-model="newComment"
        placeholder="写下你的评论…"
        maxlength="500"
        @keyup.enter="submitRoot"
      />
      <el-button type="primary" size="small" :loading="submitting" @click="submitRoot">发送</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useFamilyStore } from '@/stores/family'
import {
  addComment,
  deleteComment,
  listComments,
  listReplies,
  toggleLike,
  type CommentVO,
  type LikeState,
  type InteractionTargetType,
} from '@/api/interaction'

const props = defineProps<{
  familyId: string
  targetType: InteractionTargetType
  targetId: string
}>()

const authStore = useAuthStore()
const familyStore = useFamilyStore()

const roots = ref<CommentVO[]>([])
const like = ref<LikeState>({ liked: false, count: 0 })
const likeBusy = ref(false)
const newComment = ref('')
const submitting = ref(false)

const replyTarget = ref<CommentVO | null>(null)
const replyText = ref('')
const expandingId = ref<string | null>(null)

const rootCount = computed(() => roots.value.length)

// targetId 变化（切换详情）时自动加载评论与点赞状态
watch(
  () => props.targetId,
  (id) => {
    if (id) {
      load()
      loadLike()
    }
  },
  { immediate: true }
)

const replyPlaceholder = computed(() =>
  replyTarget.value && replyTarget.value.rootId
    ? `回复 @${replyTarget.value.nickname}：`
    : `回复 @${replyTarget.value?.nickname}：`
)

function shortTime(value: string): string {
  return value?.replace('T', ' ').slice(0, 16) ?? ''
}

async function load() {
  const res = await listComments(props.familyId, props.targetType, props.targetId)
  roots.value = res.data
}

async function loadLike() {
  const { batchLikeState } = await import('@/api/interaction')
  const res = await batchLikeState(props.familyId, props.targetType, [props.targetId])
  const first = res.data[0]
  like.value = { liked: first?.liked ?? false, count: first?.count ?? 0 }
}

/** 点赞/取消点赞：防连点，请求期间忽略重复点击 */
async function onToggleLike() {
  if (likeBusy.value) return
  likeBusy.value = true
  try {
    const res = await toggleLike(props.familyId, props.targetType, props.targetId)
    like.value = res.data
  } finally {
    likeBusy.value = false
  }
}

function startReply(c: CommentVO) {
  replyTarget.value = c
  replyText.value = ''
}

function cancelReply() {
  replyTarget.value = null
  replyText.value = ''
}

/** 回复统一提交到根评论楼层（B 站模式） */
async function submitReply() {
  if (!replyTarget.value || !replyText.value.trim()) return
  submitting.value = true
  try {
    const target = replyTarget.value
    // 回复楼中楼内某条时，parentId 指向该条；rootId 由后端归一
    await addComment(props.familyId, {
      targetType: props.targetType,
      targetId: props.targetId,
      content: replyText.value.trim(),
      parentId: target.id,
    })
    replyText.value = ''
    await refreshFloor(target.rootId ?? target.id)
  } finally {
    submitting.value = false
  }
}

async function submitRoot() {
  if (!newComment.value.trim()) return
  submitting.value = true
  try {
    await addComment(props.familyId, {
      targetType: props.targetType,
      targetId: props.targetId,
      content: newComment.value.trim(),
    })
    newComment.value = ''
    await load()
  } finally {
    submitting.value = false
  }
}

/** 展开某楼的全部回复 */
async function expandReplies(c: CommentVO) {
  expandingId.value = c.id
  try {
    const res = await listReplies(props.familyId, c.id)
    c.replies = res.data
  } finally {
    expandingId.value = null
  }
}

/** 刷新某楼回复（提交回复后调用） */
async function refreshFloor(rootId: string) {
  const target = roots.value.find((r) => r.id === rootId)
  if (!target) return
  const res = await listReplies(props.familyId, rootId)
  target.replies = res.data
  target.replyCount = res.data.length
}

/** 删除评论：先弹确认框，防止误触（删除后不可恢复） */
async function handleDeleteComment(c: CommentVO, rootId?: string) {
  const confirmed = await ElMessageBox.confirm('确定删除这条评论吗？删除后不可恢复', '删除确认', {
    type: 'warning',
  }).catch(() => false)
  if (!confirmed) return
  await deleteComment(props.familyId, c.id)
  if (c.rootId || rootId) {
    // 删楼中楼回复：刷新该楼
    const floorRoot = rootId ?? c.rootId!
    await refreshFloor(floorRoot)
  } else {
    // 删根评论：整楼移除
    roots.value = roots.value.filter((x) => x.id !== c.id)
  }
}
</script>

<style scoped>
.comment-section {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px dashed var(--gold-border);
}

/* 头像禁止被 flex 压缩，避免窄屏输入框旁头像被压扁成椭圆 */
.comment-item > .el-avatar,
.comment-input > .el-avatar {
  flex-shrink: 0;
}

.like-bar {
  margin-bottom: 10px;
}

.comment-title {
  font-family: var(--font-kai);
  color: var(--text-title);
  font-size: 14px;
  margin: 0 0 10px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.comment-item {
  display: flex;
  gap: 10px;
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
  font-weight: 600;
  color: var(--text-title);
}

.comment-head .ctime {
  font-size: 12px;
  color: var(--text-muted);
}

.comment-body > .ctext {
  margin: 4px 0;
  font-size: 14px;
  color: var(--text-body);
  overflow-wrap: anywhere;
}

.comment-ops {
  display: flex;
  gap: 4px;
  margin: 2px 0 4px;
}

/* 楼中楼 */
.floor {
  background: var(--bg-soft, #f7f3e8);
  border-radius: 8px;
  padding: 8px 10px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.floor-item {
  font-size: 13px;
  line-height: 1.5;
}

.floor-item .cname {
  color: var(--gold-dark, #8a6d1f);
  font-weight: 600;
}

.floor-item .ctext.inline {
  color: var(--text-body);
  overflow-wrap: anywhere;
}

.floor-del {
  margin-left: 6px;
  padding: 0;
  height: auto;
}

.floor-expand {
  align-self: flex-start;
  padding: 0;
}

.comment-empty {
  color: var(--text-muted);
  font-size: 13px;
  margin: 0 0 8px;
}

.comment-input {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  align-items: center;
}

.reply-input {
  margin-top: 6px;
}
</style>

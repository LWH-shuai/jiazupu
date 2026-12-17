<template>
  <div class="contacts-page">
    <div class="toolbar">
      <span class="tip">家族内部通讯录。此处只显示已绑定谱系人物的成员</span>
      <el-input v-model="keyword" placeholder="搜索昵称/分支" clearable style="width: 220px" />
    </div>

    <!-- 按分支折叠展示 -->
    <div v-loading="loading" class="branch-wrap">
      <el-collapse v-model="expanded" class="branch-collapse">
        <el-collapse-item v-for="g in grouped" :key="g.name" :name="g.name">
          <template #title>
            <span class="branch-title">
              {{ g.name }}
              <span class="branch-count">{{ g.list.length }} 人</span>
            </span>
          </template>
          <div v-for="m in g.list" :key="m.userId" class="member-row">
            <span class="name">{{ m.nickname }}</span>
            <button class="phone-copy" type="button" title="点击复制电话号码" @click="copyPhone(m.phone)">
              <span class="phone">{{ m.phone }}</span>
              <el-icon><DocumentCopy /></el-icon>
            </button>
          </div>
        </el-collapse-item>
      </el-collapse>
      <el-empty v-if="!loading && grouped.length === 0" :description="keyword.trim() ? '没有找到匹配的成员，可换个关键词试试' : '暂无成员'" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { DocumentCopy } from '@element-plus/icons-vue'
import { getFamilyMembers, type FamilyMemberVO } from '@/api/family'

const route = useRoute()
const familyId = computed(() => route.params.familyId as string)

const loading = ref(false)
const members = ref<FamilyMemberVO[]>([])
const keyword = ref('')
const expanded = ref<string[]>([])

/** 按所属分支分组（支持按昵称/分支/绑定人物过滤，未绑分支归入"未分配分支"） */
const grouped = computed<{ name: string; list: FamilyMemberVO[] }[]>(() => {
  const kw = keyword.value.trim()
  const map = new Map<string, FamilyMemberVO[]>()
  for (const m of members.value) {
    if (kw && !m.nickname?.includes(kw) && !m.householdName?.includes(kw) && !m.personName?.includes(kw)) continue
    const key = m.householdName || '未分配分支'
    const list = map.get(key)
    if (list) list.push(m)
    else map.set(key, [m])
  }
  return Array.from(map, ([name, list]) => ({ name, list }))
})

// 分支集合变化时默认全部展开（搜索过滤后自动展开命中分支）
watch(grouped, (groups) => {
  expanded.value = groups.map((g) => g.name)
})

async function reload() {
  loading.value = true
  try {
    // 树形折叠需要完整成员列表，一次拉取
    const res = await getFamilyMembers(familyId.value, 1, 500)
    members.value = res.data.list
  } finally {
    loading.value = false
  }
}

/** 一键复制电话号码：HTTPS 用 Clipboard API，HTTP 环境降级 execCommand */
async function copyPhone(phone: string | null) {
  if (!phone) return
  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(phone)
    } else {
      const ta = document.createElement('textarea')
      ta.value = phone
      ta.style.position = 'fixed'
      ta.style.opacity = '0'
      document.body.appendChild(ta)
      ta.select()
      document.execCommand('copy')
      document.body.removeChild(ta)
    }
    ElMessage.success(`已复制：${phone}`)
  } catch {
    ElMessage.error('复制失败，请手动复制')
  }
}

onMounted(reload)
</script>

<style scoped>
.contacts-page {
  padding-bottom: 24px;
}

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

.branch-wrap {
  min-height: 120px;
}

/* 分支折叠卡片 */
.branch-collapse {
  border-top: none;
  border-bottom: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.branch-collapse :deep(.el-collapse-item) {
  background: var(--card);
  border: 1px solid var(--gold-border);
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  overflow: hidden;
  transition: box-shadow 0.2s ease;
}

.branch-collapse :deep(.el-collapse-item:hover) {
  box-shadow: var(--shadow-card-hover);
}

.branch-collapse :deep(.el-collapse-item__header) {
  height: 52px;
  padding: 0 16px;
  background: linear-gradient(180deg, #fbf5e6, var(--card));
  border-bottom: 1px solid transparent;
  font-family: var(--font-kai);
  font-size: 16px;
  color: var(--text-title);
  transition: color 0.2s ease;
}

.branch-collapse :deep(.el-collapse-item__header.is-active) {
  border-bottom-color: rgba(217, 193, 145, 0.55);
  color: #8a6a2f;
}

.branch-collapse :deep(.el-collapse-item__arrow) {
  color: #b89b62;
  font-size: 15px;
}

.branch-collapse :deep(.el-collapse-item__wrap) {
  background: transparent;
  border-bottom: none;
}

.branch-collapse :deep(.el-collapse-item__content) {
  padding: 4px 16px 12px;
}

.branch-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* 标题左侧金色装饰条 */
.branch-title::before {
  content: '';
  width: 6px;
  height: 18px;
  border-radius: 3px;
  background: var(--gold-grad);
}

/* 人数：无背景，仅浅金色文字 */
.branch-count {
  color: #a8874e;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 400;
}

/* 成员行 */
.member-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 8px;
  border-bottom: 1px dashed rgba(217, 193, 145, 0.45);
  border-radius: 8px;
  transition: background 0.15s ease;
}

.member-row:hover {
  background: rgba(236, 211, 158, 0.14);
}

.member-row:last-child {
  border-bottom: none;
}

.member-row .name {
  display: flex;
  align-items: center;
  gap: 10px;
  font-family: var(--font-kai);
  font-size: 15px;
  color: var(--text-title);
}

/* 名字前的金色菱形符号 */
.member-row .name::before {
  content: '';
  width: 5px;
  height: 5px;
  flex-shrink: 0;
  background: #c9a55c;
  transform: rotate(45deg);
}

/* 手机号一键复制按钮 */
.member-row .phone-copy {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-left: auto;
  padding: 2px 8px;
  border: none;
  background: transparent;
  border-radius: 6px;
  cursor: pointer;
  color: var(--text-muted);
  font: inherit;
  transition: background 0.2s, color 0.2s;
}

.member-row .phone-copy:hover {
  background: rgba(201, 165, 92, 0.14);
  color: #a07b2f;
}

.member-row .phone-copy .el-icon {
  font-size: 13px;
}

.member-row .phone {
  color: var(--text-muted);
  font-size: 13px;
  letter-spacing: 0.5px;
  font-variant-numeric: tabular-nums;
}

/* 移动端：搜索框占满整行 */
@media (max-width: 768px) {
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  .toolbar .el-input {
    width: 100% !important;
  }
}
</style>

import relationship from 'relationship.js'
import type { MarriageVO, PersonVO } from '@/api/genealogy'

export interface RelationInfo {
  /** 称谓（多候选时取第一个） */
  title: string
  /** 全部候选称谓 */
  alt: string[]
  /** 人话关系路径，如「爸爸的哥哥」 */
  path: string
}

type SpouseEdge = { id: string; divorced: boolean }

/** relationship.js 的性别参数：0 女 / 1 男 */
const toEngineSex = (gender: number | null | undefined): number => (gender === 2 ? 0 : 1)

/**
 * 以 meId 的视角计算全家族关系称谓。
 * 范围：仅血亲（父系/母系）+ 本人当前配偶（姻亲不展开）。
 * 最短路径优先；兄弟长幼依据 sortYear，缺失时用统称「兄弟/姐妹」。
 */
export function buildRelationMap(
  persons: PersonVO[],
  marriages: MarriageVO[],
  meId: string | null,
  myGender: number | null | undefined
): Map<string, RelationInfo> {
  const map = new Map<string, RelationInfo>()
  if (!meId) return map

  const byId = new Map(persons.map((p) => [p.id, p]))
  if (!byId.has(meId)) return map

  // 子女索引：child.fatherId / motherId 反向挂到父母
  const childrenOf = new Map<string, string[]>()
  for (const p of persons) {
    for (const pid of [p.fatherId, p.motherId]) {
      if (pid && byId.has(pid)) {
        const list = childrenOf.get(pid)
        if (list) list.push(p.id)
        else childrenOf.set(pid, [p.id])
      }
    }
  }

  // 配偶索引（含离异标记）
  const spouseOf = new Map<string, SpouseEdge[]>()
  for (const m of marriages) {
    if (!byId.has(m.husbandId) || !byId.has(m.wifeId)) continue
    const divorced = !!m.divorceDateDesc
    const h = spouseOf.get(m.husbandId)
    if (h) h.push({ id: m.wifeId, divorced })
    else spouseOf.set(m.husbandId, [{ id: m.wifeId, divorced }])
    const w = spouseOf.get(m.wifeId)
    if (w) w.push({ id: m.husbandId, divorced })
    else spouseOf.set(m.wifeId, [{ id: m.husbandId, divorced }])
  }

  const byIdGet = (id: string) => byId.get(id) as PersonVO

  /** 从出生时间文本提取年份（支持 1985-06-01 / 1985 等格式），取不到时回退 sortYear */
  function birthYearOf(p: PersonVO): number | null {
    const m = (p.birthDate ?? '').match(/\d{4}/)
    if (m) {
      const y = parseInt(m[0], 10)
      if (y >= 1000 && y <= 3000) return y
    }
    return p.sortYear ?? null
  }

  /** 兄弟姐妹称谓片段：长幼可比则分哥哥/弟弟/姐姐/妹妹，否则统称 */
  function siblingLabel(cur: PersonVO, sib: PersonVO): string {
    const a = birthYearOf(cur)
    const b = birthYearOf(sib)
    const maleSib = sib.gender === 1
    if (a != null && b != null && a !== b) {
      const sibOlder = b < a
      if (maleSib) return sibOlder ? '哥哥' : '弟弟'
      return sibOlder ? '姐姐' : '妹妹'
    }
    return maleSib ? '兄弟' : '姐妹'
  }

  const sex = toEngineSex(myGender ?? byIdGet(meId).gender)
  const MAX_DEPTH = 10

  // BFS：首次到达即最短路径，visited 同时防脏数据成环
  const visited = new Set<string>([meId])
  const queue: { id: string; path: string[]; depth: number }[] = [{ id: meId, path: [], depth: 0 }]

  while (queue.length) {
    const cur = queue.shift() as { id: string; path: string[]; depth: number }
    const curP = byIdGet(cur.id)
    const atRoot = cur.depth === 0

    const push = (id: string | null | undefined, label: string) => {
      if (!id || visited.has(id) || !byId.has(id)) return
      visited.add(id)
      const path = [...cur.path, label]
      if (path.length > MAX_DEPTH) return
      queue.push({ id, path, depth: cur.depth + 1 })
      const text = path.join('的')
      let alt: string[] = []
      try {
        alt = (relationship({ text, sex }) as string[]) ?? []
      } catch {
        alt = []
      }
      const title = alt.length > 0 ? alt[0] : text
      map.set(id, { title, alt: alt.length > 0 ? alt : [title], path: text })
    }

    // 向上：父母
    push(curP.fatherId, '爸爸')
    push(curP.motherId, '妈妈')

    // 向下：子女
    for (const cid of childrenOf.get(cur.id) ?? []) {
      const child = byIdGet(cid)
      push(cid, child.gender === 1 ? '儿子' : '女儿')
    }

    // 横向：兄弟姐妹（同父或同母的其他子女）
    const parentIds = [curP.fatherId, curP.motherId].filter((x): x is string => !!x)
    const sibIds = new Set<string>()
    for (const pid of parentIds) {
      for (const sid of childrenOf.get(pid) ?? []) {
        if (sid !== cur.id) sibIds.add(sid)
      }
    }
    for (const sid of sibIds) {
      push(sid, siblingLabel(curP, byIdGet(sid)))
    }

    // 配偶：仅「我」的第一跳，且未离异（离异配偶不显示称谓）
    if (atRoot) {
      for (const sp of spouseOf.get(cur.id) ?? []) {
        if (sp.divorced) continue
        push(sp.id, curP.gender === 1 ? '老婆' : '老公')
      }
    }
  }
  return map
}

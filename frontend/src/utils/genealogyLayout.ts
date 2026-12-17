import type { MarriageVO, PersonVO } from '@/api/genealogy'
import type { RelationInfo } from '@/utils/relation'
import { Graph } from '@antv/x6'

/**
 * 家谱专用走线路由（标准家谱分支线 ┌─┬─┐）：
 * 起点 = 父节点【底部中心】垂直向下引出
 *   ↓ 下降固定高度（同父的子女共享同一水平总线高度）
 * 水平总线 → 垂直下分到每个子女节点【顶部中心】
 * 禁止随机乱折、禁止平滑曲线（connector 使用 rounded 圆角折线段）
 */
const FAMILY_BUS_OFFSET = 14

// Graph.registerRouter('family-tree', function (this: any) {
//   // X6 3.x：vertices 为空数组；锚点在调用前已计算，通过 this（EdgeView）获取
//   // sourceAnchor = 父节点底部中心（anchor: bottom）；targetAnchor = 子女顶部中心（anchor: top）
//   const start = this.sourceAnchor
//   const end = this.targetAnchor
//   const sx = start.x
//   const sy = start.y
//   const tx = end.x
//   const ty = end.y
//   // 下降高度固定；若子节点距父节点过近，取中点防御
//   // const busY = Math.min(sy + FAMILY_BUS_OFFSET, sy + (ty - sy) / 2)
//   const busY = Math.min(sy + FAMILY_BUS_OFFSET, ty - 20)
//   return [
//     { x: sx, y: sy }, // ① 父节点底部中心
//     { x: sx, y: busY }, // ② 垂直下降
//     { x: tx, y: busY }, // ③ 水平总线（同父子女共享 → 视觉连成一条总线）
//     { x: tx, y: ty }, // ④ 垂直下分到子女顶部中心
//   ]
// })

Graph.registerRouter('family-tree', function (this: any) {
  const start = this.sourceAnchor
  const end = this.targetAnchor
  const sx = start.x
  const sy = start.y
  const tx = end.x
  const ty = end.y

  const idealY = sy + FAMILY_BUS_OFFSET
  const safeMinY = ty - 20
  const busY = Math.min(idealY, safeMinY)

  return [
    { x: sx, y: sy },
    { x: sx, y: busY },
    { x: tx, y: busY },
    { x: tx, y: ty },
  ]
})

/**
 * 家谱关系边：路径线 + 子女落点装饰圆点。
 * dot 用 atConnectionRatio:1 固定在路径终点（子女节点顶部中心锚点处）。
 * 普通 SVG 元素（非 foreignObject），iOS Safari 无错位风险。
 */
Graph.registerEdge(
  'family-tree-edge',
  {
    inherit: 'edge',
    markup: [
      { tagName: 'path', selector: 'line' },
      { tagName: 'circle', selector: 'dot' },
    ],
    attrs: {
      // connection: true 让 EdgeView 把路由几何写入 path 的 d 属性（自定义 markup 覆盖默认 attrs 后必须显式声明）
      line: { connection: true, fill: 'none' },
      dot: { r: 3, fill: '#c9a06a', stroke: 'none', atConnectionRatio: 1 },
    },
  },
  true
)

/**
 * X6 宝塔式族谱数据转换：
 * 1. persons + marriages → 树形 JSON（type: single/couple，children 嵌套）
 * 2. 树形 JSON → X6 nodes/edges + dagre 布局坐标（TB 自上而下，同辈同一水平线）
 *
 * 合并规则（与后端数据语义一致）：
 * - 存续婚姻（divorce_date_desc 为空）按正室(1)优先挑选每人主婚姻
 * - 夫妻互为主婚姻 → couple 连体节点（单一整体节点参与布局）
 * - 侧室等未合并婚姻 → 独立 single 节点 + 虚线婚姻边
 * - 子女挂 father 节点（无父挂母节点、无父母为根）
 */

export const SINGLE_NODE_WIDTH = 80
// 高度收紧到内容实际高度（圆 64 + 间距 6 + 名字 16），否则包围盒底部离视觉节点
// 空出一大截，父子连线从空白处才开始，看起来与父节点脱离
export const SINGLE_NODE_HEIGHT = 88
export const COUPLE_NODE_WIDTH = 160
export const COUPLE_NODE_HEIGHT = 84

/** 树形数据节点（数据驱动渲染） */
export interface TreeDataNode {
  id: string
  type: 'single' | 'couple'
  man?: PersonVO
  woman?: PersonVO
  person?: PersonVO
  /** couple 携带婚姻信息（抽屉展示用） */
  marriage?: MarriageVO
  /** 与「我」的关系称谓（single 节点） */
  relation?: RelationInfo
  /** 与「我」的关系称谓（couple 节点夫妻双方） */
  manRelation?: RelationInfo
  womanRelation?: RelationInfo
  children: TreeDataNode[]
}

/** 侧室虚线婚姻边（连接主节点与侧室节点） */
export interface SideLink {
  source: string
  target: string
  marriage: MarriageVO
}

export interface TreeTransformResult {
  roots: TreeDataNode[]
  sideLinks: SideLink[]
  /** id → 节点引用（点击抽屉映射用） */
  nodeMap: Map<string, TreeDataNode>
}

export function transformTree(persons: PersonVO[], marriages: MarriageVO[]): TreeTransformResult {
  const byId = new Map(persons.map((p) => [p.id, p]))

  // ① 存续婚姻（正室优先，其次 id 小；id 为雪花字符串，用 BigInt 按数值比较）
  const idAsc = (x: string, y: string) => (BigInt(x) < BigInt(y) ? -1 : BigInt(x) > BigInt(y) ? 1 : 0)
  const ongoing = marriages
    .filter((m) => !m.divorceDateDesc && byId.has(m.husbandId) && byId.has(m.wifeId))
    .sort((a, b) => a.marriageType - b.marriageType || idAsc(a.id, b.id))

  // ② 每人主婚姻
  const mainOf = new Map<string, MarriageVO>()
  for (const m of ongoing) {
    for (const pid of [m.husbandId, m.wifeId]) {
      if (!mainOf.has(pid)) mainOf.set(pid, m)
    }
  }

  // ③ 夫妻节点（双方互为主婚姻才合并为单一整体节点）
  const nodeMap = new Map<string, TreeDataNode>()
  const nodeOf = new Map<string, string>()
  for (const m of ongoing) {
    if (mainOf.get(m.husbandId) !== m || mainOf.get(m.wifeId) !== m) continue
    const id = `m-${m.id}`
    const node: TreeDataNode = {
      id,
      type: 'couple',
      man: byId.get(m.husbandId),
      woman: byId.get(m.wifeId),
      marriage: m,
      children: [],
    }
    nodeMap.set(id, node)
    nodeOf.set(m.husbandId, id)
    nodeOf.set(m.wifeId, id)
  }

  // ④ 单人节点
  for (const p of persons) {
    if (nodeOf.has(p.id)) continue
    const id = `p-${p.id}`
    nodeMap.set(id, { id, type: 'single', person: p, children: [] })
    nodeOf.set(p.id, id)
  }

  // ⑤ 侧室虚线边（未合并的存续婚姻；入赘以妻节点为锚，其余以夫节点为锚）
  const sideLinks: SideLink[] = []
  for (const m of ongoing) {
    const hNode = nodeOf.get(m.husbandId)
    const wNode = nodeOf.get(m.wifeId)
    if (!hNode || !wNode || hNode === wNode) continue
    const anchor = m.marriageType === 4 ? wNode : hNode
    const side = anchor === hNode ? wNode : hNode
    sideLinks.push({ source: anchor, target: side, marriage: m })
  }

  // ⑥ 子女挂载：父母在同一夫妻节点 → 挂该节点；
  // 分属不同节点（一夫多妻的侧室/续弦、再婚等）时优先挂生母，
  // 避免子女被父系优先规则拆散，保证母亲节点下子女齐全
  const roots: TreeDataNode[] = []
  const parentNodeOf = new Map<string, string>()
  for (const p of persons) {
    const childNode = nodeMap.get(nodeOf.get(p.id)!)!
    const fatherNode = p.fatherId ? nodeOf.get(p.fatherId) : undefined
    const motherNode = p.motherId ? nodeOf.get(p.motherId) : undefined
    let parentId: string | undefined
    if (fatherNode && motherNode && fatherNode === motherNode) {
      parentId = fatherNode
    } else {
      parentId = motherNode ?? fatherNode
    }
    if (parentId && parentId !== childNode.id) {
      nodeMap.get(parentId)!.children.push(childNode)
      parentNodeOf.set(childNode.id, parentId)
    }
  }
  // ⑦ 根：无父节点者（含侧室节点，让其独立成支）
  for (const node of nodeMap.values()) {
    if (!parentNodeOf.has(node.id)) {
      roots.push(node)
    }
  }
  // 根排序：couple 优先，其次子树大小（大分支靠左）
  const countChildren = (node: TreeDataNode): number =>
    node.children.reduce((sum, c) => sum + 1 + countChildren(c), 0)
  roots.sort((a, b) => {
    if (a.type !== b.type) return a.type === 'couple' ? -1 : 1
    return countChildren(b) - countChildren(a)
  })

  return { roots, sideLinks, nodeMap }
}

// ---------------- X6 图数据构建（dagre 宝塔布局坐标） ----------------

export interface X6GraphData {
  nodes: {
    id: string
    shape: 'single-person' | 'couple-person'
    x: number
    y: number
    width: number
    height: number
    data: TreeDataNode
  }[]
  edges: {
    /** X6 端点：字符串 id 或 {cell, anchor, connectionPoint} 锚点对象 */
    source: string | { cell: string; anchor: { name: string }; connectionPoint?: { name: string } }
    target: string | { cell: string; anchor: { name: string }; connectionPoint?: { name: string } }
    shape?: string
    router: string
    connector?: string | { name: string; args?: Record<string, unknown> }
    attrs?: Record<string, unknown>
    data?: { marriage?: MarriageVO; kind: 'parent' | 'marriage' }
  }[]
}

/**
 * 树形数据 → X6 nodes/edges，并调用 dagre 计算宝塔布局坐标（TB、同辈同行、自动居中）
 */
export async function buildX6GraphData(
  roots: TreeDataNode[],
  sideLinks: SideLink[]
): Promise<X6GraphData> {
  const nodes: X6GraphData['nodes'] = []
  const edges: X6GraphData['edges'] = []

  const walk = (node: TreeDataNode) => {
    nodes.push({
      id: node.id,
      shape: node.type === 'couple' ? 'couple-person' : 'single-person',
      x: 0,
      y: 0,
      width: node.type === 'couple' ? COUPLE_NODE_WIDTH : SINGLE_NODE_WIDTH,
      height: node.type === 'couple' ? COUPLE_NODE_HEIGHT : SINGLE_NODE_HEIGHT,
      data: node,
    })
    for (const child of node.children) {
      edges.push({
        // 起终点锚点：父节点底部中心 → 子女节点顶部中心。
        // connectionPoint 用 anchor：直接取锚点坐标。
        // 默认的 boundary 会按 DOM 实际边界求交点，亚像素溢出会让端点偏移 1px，
        // 在节点连接处形成小拐折（线不在连接点中心）。
        shape: 'family-tree-edge',
        source: {
          cell: node.id,
          anchor: { name: 'bottom' },
          connectionPoint: { name: 'anchor' },
        },
        target: {
          cell: child.id,
          anchor: { name: 'top' },
          connectionPoint: { name: 'anchor' },
        },
        // 家谱专用路由：贴身垂直引出 → 水平总线 → 垂直下分（┌─┬─┐）
        router: 'family-tree',
        // 圆角转角连接器：半径 6 在 14px 引出段上仍留 ~8px 直线，节点连接处笔直不弯
        connector: { name: 'rounded', args: { radius: 6 } },
        attrs: {
          line: {
            stroke: '#c9a06a',
            strokeWidth: 2,
            strokeLinecap: 'round',
            strokeLinejoin: 'round',
            targetMarker: null,
            sourceMarker: null,
          },
        },
        data: { kind: 'parent' },
      })
      walk(child)
    }
  }
  roots.forEach(walk)

  // 侧室虚线婚姻边（orth 直角折线，圆角柔化 + 圆线帽，与父子线风格统一）
  for (const link of sideLinks) {
    edges.push({
      source: { cell: link.source, anchor: { name: 'bottom' }, connectionPoint: { name: 'anchor' } },
      target: { cell: link.target, anchor: { name: 'top' }, connectionPoint: { name: 'anchor' } },
      router: 'orth',
      connector: { name: 'rounded', args: { radius: 8 } },
      attrs: {
        line: {
          stroke: '#c88bb5',
          strokeWidth: 2,
          strokeLinecap: 'round',
          strokeLinejoin: 'round',
          strokeDasharray: '5 5',
          targetMarker: null,
          sourceMarker: null,
        },
      },
      data: { kind: 'marriage', marriage: link.marriage },
    })
  }

  // dagre 宝塔布局：TB 自上而下，同辈同一水平线
  return applyDagreLayout(nodes, edges)
}

async function applyDagreLayout(nodes: X6GraphData['nodes'], edges: X6GraphData['edges']): Promise<X6GraphData> {
  const { DagreLayout } = await import('@antv/layout')
  // dagre 需要节点 id 字符串（X6 端点对象形式需提取 cell）
  const toId = (t: X6GraphData['edges'][number]['source']): string =>
    typeof t === 'string' ? t : (t as { cell: string }).cell

  // 没有任何连线相连的孤立节点：dagre 会把它们全部堆在原点 (0,0)（表现为画布左上角脱节的节点），
  // 这里先剔除，布局完成后单独排成一行放在主布局下方
  const linked = new Set<string>()
  for (const e of edges) {
    linked.add(toId(e.source))
    linked.add(toId(e.target))
  }
  const connected = nodes.filter((n) => linked.has(n.id))
  const isolated = nodes.filter((n) => !linked.has(n.id))

  if (connected.length > 0) {
    const layout = new DagreLayout({
      rankdir: 'TB',
      ranksep: 150,
      nodesep: 120,
    })
    await layout.execute({
      nodes: connected.map((n) => ({ id: n.id, size: { width: n.width, height: n.height } })),
      edges: edges.map((e) => ({ source: toId(e.source), target: toId(e.target) })),
    })
    // 坐标在布局内部模型上，用 forEachNode 取回（v2 API）
    const posMap = new Map<string, { x: number; y: number }>()
    layout.forEachNode((node: any) => {
      posMap.set(String(node.id), { x: node.x, y: node.y })
    })
    // dagre 返回节点中心坐标，X6 使用左上角坐标
    connected.forEach((n) => {
      const pos = posMap.get(n.id)
      if (pos) {
        n.x = pos.x - n.width / 2
        n.y = pos.y - n.height / 2
      }
    })
  }

  // 孤立节点排成一行，与主布局左对齐，放在主布局下方（无主布局时从原点开始）
  if (isolated.length > 0) {
    const bottom = connected.reduce((max, n) => Math.max(max, n.y + n.height), 0)
    const left = connected.length ? Math.min(...connected.map((n) => n.x)) : 0
    let cursor = left
    for (const n of isolated) {
      n.x = cursor
      n.y = bottom + (connected.length ? 120 : 0)
      cursor += n.width + 40
    }
  }

  return { nodes, edges }
}

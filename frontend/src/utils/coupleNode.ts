import { register, ExtensionCategory, BaseNode, Icon } from '@antv/g6'
import { Rect, Text } from '@antv/g'
import type { PersonVO } from '@/api/genealogy'

/**
 * 夫妻合并自定义节点（G6 5.1.1）：
 * 胶囊底 + 两个圆形头像（头像→首字兜底）+ 两人姓名。
 * 节点不显示生卒信息（用户确认：只显示名字；生卒在详情抽屉展示）。
 */

/** X6 节点挂载数据（FamilyTree 构建图数据时传入） */
interface CoupleUnit {
  members?: PersonVO[]
}

const COUPLE_WIDTH = 168
const COUPLE_HEIGHT = 92
const AVATAR_SIZE = 52

let registered = false

export function ensureCoupleNodeRegistered() {
  if (registered) return
  register(ExtensionCategory.NODE, 'couple-node', CoupleNode)
  registered = true
}

function personAvatar(p: PersonVO): string | undefined {
  return p.avatarUrl || p.photoUrl || undefined
}

class CoupleNode extends BaseNode {
  /** key 形状在 render 中统一绘制（upsert 'key'），此处仅满足基类抽象成员 */
  protected drawKeyShape(attributes: any, container: any) {
    return undefined
  }

  render(attributes?: any, container?: any) {
    // 数据源：从图数据读取（render 的 attributes 对自定义字段无公开契约，图数据兜底）
    const nodeData = this.context.graph.getNodeData(this.id) as { data?: CoupleUnit } | undefined
    const unit = nodeData?.data
    const members = (unit?.members ?? []).slice(0, 2)
    if (members.length === 0) return

    // key 形状：胶囊底（决定边锚点与命中区域）
    this.upsert(
      'key',
      Rect,
      {
        x: -COUPLE_WIDTH / 2,
        y: -COUPLE_HEIGHT / 2,
        width: COUPLE_WIDTH,
        height: COUPLE_HEIGHT,
        radius: COUPLE_HEIGHT / 2,
        fill: '#fff',
        stroke: '#c26b8a',
        lineWidth: 2,
      },
      container
    )

    members.forEach((m, i) => {
      const cx = (i === 0 ? -1 : 1) * (COUPLE_WIDTH / 4)
      const avatar = personAvatar(m)
      // 头像：Icon 以 (x, y) 为中心；有头像画图，无头像用首字+性别底色
      this.upsert(
        `icon-${i}`,
        Icon,
        {
          x: cx,
          y: -8,
          width: AVATAR_SIZE,
          height: AVATAR_SIZE,
          radius: AVATAR_SIZE / 2,
          src: avatar ?? '',
          text: avatar ? '' : (m.name ?? '').charAt(0),
          fill: m.gender === 2 ? '#f7e3ea' : '#f3e7d6',
          fontSize: 20,
          fillText: '#a67c52',
          textAlign: 'center',
          textBaseline: 'middle',
        } as any,
        container
      )
    })
    // 两人名字合并一行显示于胶囊节点内部（头像下方）：张三、李四
    const namesText = members.map((m) => m.name ?? '').join('、')
    if (namesText) {
      this.upsert(
        'couple-names',
        Text,
        {
          x: 0,
          y: 32,
          text: namesText,
          fontSize: 13,
          fill: '#3a2a18',
          fontWeight: 500,
          textAlign: 'center',
          textBaseline: 'middle',
        },
        container
      )
    }
  }
}

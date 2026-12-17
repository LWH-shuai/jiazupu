declare module 'relationship.js' {
  interface RelationshipOptions {
    /** 目标关系：中文称谓路径（如「爸爸的哥哥」） */
    text: string
    /** 相对对象（空表示自己） */
    target?: string
    /** 本人性别：0 女 / 1 男 */
    sex?: number
    /** default 计算称谓 / chain 计算关系链 / pair 计算关系合称 */
    type?: 'default' | 'chain' | 'pair'
    /** true 对方称呼我 */
    reverse?: boolean
    mode?: string
    /** 最短关系 */
    optimal?: boolean
  }

  function relationship(options: RelationshipOptions): string[]

  export default relationship
}

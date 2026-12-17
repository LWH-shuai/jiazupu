-- ============================================================
-- 家族传承平台 V1 全量建表脚本
-- 通用约定：
--   1. 所有表主键 id BIGINT：应用层生成 19 位雪花 ID（MyBatis-Plus ASSIGN_ID，
--      后端全局序列化 Long→String 防前端精度丢失）；列保留 AUTO_INCREMENT 仅作兜底
--   2. 枚举统一存 VARCHAR（可读、易扩展）
--   3. 审核状态机统一四字段：status / reviewer_id / review_comment / reviewed_at
--   4. 核心业务表预留 ext JSON NULL 字段，后期加自定义属性不改表
--   5. person 表逻辑删除 deleted（保护血缘链完整）
--   6. 存储约定：*_key / storage_key / photo_url 存对象存储键（展示时后端转签名 URL），
--      avatar_url 存固定公共 URL（公共读桶，无签名会过期问题）
-- ============================================================

-- 1. 用户表
CREATE TABLE `user` (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    phone         VARCHAR(11)  NOT NULL COMMENT '手机号（登录账号）',
    password      VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
    nickname      VARCHAR(50)  NOT NULL COMMENT '昵称',
    avatar_url    VARCHAR(255) NULL COMMENT '头像',
    gender        TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知 1男 2女',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    last_login_at DATETIME     NULL COMMENT '最后登录时间',
    ext           JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_phone (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户表';

-- 2. 家族表
CREATE TABLE family (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '家族ID',
    name         VARCHAR(100) NOT NULL COMMENT '家族名称',
    surname      VARCHAR(20)  NULL COMMENT '姓氏（族谱根节点）',
    origin_place VARCHAR(200) NULL COMMENT '祖籍/发源地',
    intro        TEXT         NULL COMMENT '家族简介',
    cover_url    VARCHAR(255) NULL COMMENT '封面图（已弃用，展示走 cover_key）',
    creator_id   BIGINT       NOT NULL COMMENT '创建者=首任家族管理员',
    invite_code  VARCHAR(20)  NOT NULL COMMENT '唯一邀请码（加入家族的唯一凭证，管理员可重置）',
    member_count INT          NOT NULL DEFAULT 0 COMMENT '成员数（冗余统计）',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0封禁',
    ext          JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_invite_code (invite_code),
    KEY idx_creator (creator_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族表';

-- 3. 家庭分支表（分户）
CREATE TABLE household (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分支ID',
    family_id   BIGINT       NOT NULL COMMENT '所属家族ID',
    name        VARCHAR(100) NOT NULL COMMENT '分支名称（如「长房」「二房」）',
    ancestor_id BIGINT       NULL COMMENT '分支始祖 person.id',
    intro       VARCHAR(500) NULL COMMENT '分支简介',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    ext         JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family (family_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家庭分支表';

-- 4. 家族成员表（用户×家族关系 + 家族内角色）
CREATE TABLE family_member (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '成员关系ID',
    user_id      BIGINT      NOT NULL COMMENT '用户ID',
    family_id    BIGINT      NOT NULL COMMENT '家族ID',
    household_id BIGINT      NULL COMMENT '所属分支ID；家族管理员为 NULL（代表全家族）',
    role         VARCHAR(20) NOT NULL DEFAULT 'member' COMMENT '家族内角色: family_admin/household_admin/member',
    join_type    TINYINT     NOT NULL DEFAULT 2 COMMENT '1创建 2申请加入 3管理员添加',
    person_id    BIGINT      NULL COMMENT '绑定的谱系人物 person.id（可空）',
    generation   INT         NULL COMMENT '辈分（第几世，未绑定人物时声明所属辈分）',
    status       TINYINT     NOT NULL DEFAULT 1 COMMENT '1正常 0已移出',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_family (user_id, family_id),
    UNIQUE KEY uk_person (person_id),
    KEY idx_family_role (family_id, role),
    KEY idx_household (household_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族成员表（一个用户可属多个家族，每个家族一条记录）';

-- 5. 入族申请表
CREATE TABLE family_join_request (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请ID',
    user_id        BIGINT       NOT NULL COMMENT '申请人用户ID',
    family_id      BIGINT       NOT NULL COMMENT '申请加入的家族ID',
    household_id   BIGINT       NULL COMMENT '想加入的分支ID（可选）',
    person_id      BIGINT       NULL COMMENT '申请时绑定的谱系人物（可选）',
    generation     INT          NULL COMMENT '辈分（可选）',
    real_name      VARCHAR(50)  NULL COMMENT '真实姓名',
    reason         VARCHAR(500) NULL COMMENT '与家族的关系说明',
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/CANCELLED',
    reviewer_id    BIGINT       NULL COMMENT '审核人',
    review_comment VARCHAR(500) NULL COMMENT '审核意见',
    reviewed_at    DATETIME     NULL COMMENT '审核时间',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_status (family_id, status),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '入族申请表';

-- 6. 族谱人物表（核心：双亲指针模型，人物独立于账号体系，无需注册即可建档）
CREATE TABLE person (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '人物ID',
    family_id        BIGINT       NOT NULL COMMENT '所属家族ID',
    household_id     BIGINT       NULL COMMENT '所属分支ID',
    name             VARCHAR(50)  NOT NULL COMMENT '姓名',
    alias            VARCHAR(100) NULL COMMENT '字/号',
    gender           TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知 1男 2女',
    father_id        BIGINT       NULL COMMENT '生父 person.id（双亲指针之一）',
    mother_id        BIGINT       NULL COMMENT '生母 person.id（同父异母靠此区分）',
    generation       INT          NULL COMMENT '第几世（1=始祖）',
    generation_name  VARCHAR(20)  NULL COMMENT '字辈（如「德」字辈）',
    birth_date_desc  DATETIME     NULL COMMENT '出生时间（历史列名带 desc 后缀，现为 datetime 类型）',
    death_date_desc  DATETIME     NULL COMMENT '去世时间（历史列名带 desc 后缀，现为 datetime 类型）',
    sort_year        INT          NULL COMMENT '用于年代筛选/排序的数值年份',
    is_living        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否在世',
    origin_place     VARCHAR(200) NULL COMMENT '籍贯',
    biography        TEXT         NULL COMMENT '生平简介',
    photo_url        VARCHAR(500) NULL COMMENT '人像照片存储键（历史列名带 url，现存存储 key，展示时转签名 URL）',
    path             VARCHAR(500) NULL COMMENT '物化路径预留（未来大数据量优化用，可空）',
    deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除（保护血缘链）',
    created_by       BIGINT       NULL COMMENT '创建人',
    updated_by       BIGINT       NULL COMMENT '最后编辑人（审计）',
    ext              JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family (family_id),
    KEY idx_family_name (family_id, name),
    KEY idx_household (household_id),
    KEY idx_father (father_id),
    KEY idx_mother (mother_id),
    KEY idx_generation (family_id, generation)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '族谱人物表';

-- 7. 配偶关系表
CREATE TABLE marriage (
    id                 BIGINT       NOT NULL AUTO_INCREMENT COMMENT '婚姻关系ID',
    family_id          BIGINT       NOT NULL COMMENT '所属家族ID',
    husband_id         BIGINT       NOT NULL COMMENT '夫 person.id',
    wife_id            BIGINT       NOT NULL COMMENT '妻 person.id',
    marriage_type      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正室 2续弦 3侧室/妾 4入赘 5其他',
    marriage_date_desc VARCHAR(50)  NULL COMMENT '结婚时间（文本描述）',
    divorce_date_desc  VARCHAR(50)  NULL COMMENT '离婚/丧偶分界（再婚依据）',
    note               VARCHAR(200) NULL COMMENT '备注',
    ext                JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family (family_id),
    KEY idx_husband (husband_id),
    KEY idx_wife (wife_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '配偶关系表（多配偶=多条记录；再婚=按年份排序）';

-- 8. 时间轴事件表
CREATE TABLE timeline_event (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '事件ID',
    family_id      BIGINT       NOT NULL COMMENT '所属家族ID',
    household_id   BIGINT       NULL COMMENT '所属分支ID；NULL=家族公共大事',
    title          VARCHAR(200) NOT NULL COMMENT '事件标题',
    content        TEXT         NULL COMMENT '事件内容',
    event_date_desc VARCHAR(50) NULL COMMENT '开始时间（文本描述）',
    end_date_desc  VARCHAR(50)  NULL COMMENT '结束时间（文本描述，支持时间段事件）',
    sort_year      INT          NULL COMMENT '年代筛选用数值年份',
    category       VARCHAR(20)  NULL COMMENT '分类：家族事件/分支事件/人物事件',
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    submitter_id   BIGINT       NULL COMMENT '投稿人',
    reviewer_id    BIGINT       NULL COMMENT '审核人',
    review_comment VARCHAR(500) NULL COMMENT '审核意见',
    reviewed_at    DATETIME     NULL COMMENT '审核时间',
    ext            JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_status_year (family_id, status, sort_year),
    KEY idx_household_status (household_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族时间轴事件表（投稿与修改均需家族管理员审核）';

-- 9. 博物馆藏品表
CREATE TABLE museum_item (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '藏品ID',
    family_id      BIGINT       NOT NULL COMMENT '所属家族ID',
    household_id   BIGINT       NULL COMMENT '归档分支ID',
    type           VARCHAR(20)  NOT NULL COMMENT '类型: photo老照片/scan旧家谱扫描/letter家书/object老物件/audio口述史录音/video视频',
    title          VARCHAR(200) NOT NULL COMMENT '藏品名称',
    description    TEXT         NULL COMMENT '背后家族故事',
    sort_year      INT          NULL COMMENT '年代（分类浏览维度：类型×年代×分支）',
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    submitter_id   BIGINT       NULL COMMENT '投稿人',
    view_count     INT          NOT NULL DEFAULT 0 COMMENT '浏览数',
    reviewer_id    BIGINT       NULL COMMENT '审核人',
    review_comment VARCHAR(500) NULL COMMENT '审核意见',
    reviewed_at    DATETIME     NULL COMMENT '审核时间',
    ext            JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_status (family_id, status),
    KEY idx_family_type_year (family_id, type, sort_year),
    KEY idx_household_type (household_id, type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家史博物馆藏品表';

-- 10. 藏品文件表（一个藏品多文件，如一本家谱扫 20 页）
CREATE TABLE museum_media (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文件ID',
    item_id     BIGINT       NOT NULL COMMENT '关联藏品 museum_item.id',
    storage_key VARCHAR(255) NOT NULL COMMENT '对象存储键（OSS/COS key）',
    file_type   VARCHAR(20)  NULL COMMENT 'image/audio/video/pdf',
    file_size   BIGINT       NULL COMMENT '文件大小（字节）',
    sort_order  INT          NOT NULL DEFAULT 0 COMMENT '排序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_item (item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '博物馆藏品文件表';

-- 11. 通用编辑提案表（修改/删除已有内容需审核）
CREATE TABLE content_edit_proposal (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '提案ID',
    family_id      BIGINT      NOT NULL COMMENT '所属家族ID',
    target_type    VARCHAR(30) NOT NULL COMMENT '目标类型: timeline_event/family_history/museum_item',
    target_id      BIGINT      NOT NULL COMMENT '目标记录ID',
    action         VARCHAR(10) NOT NULL COMMENT 'UPDATE/DELETE',
    proposed_data  JSON        NOT NULL COMMENT '修改后的完整字段快照',
    user_id        BIGINT      NOT NULL COMMENT '提案人',
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    reviewer_id    BIGINT      NULL COMMENT '审核人',
    review_comment VARCHAR(500) NULL COMMENT '审核意见',
    reviewed_at    DATETIME    NULL COMMENT '审核时间',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_status (family_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通用编辑提案表（审核通过前原内容保持不变）';

-- 12. 家族历史主文档（每家族一份，始终只有审核通过的最新版本生效）
CREATE TABLE family_history (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主文档ID',
    family_id  BIGINT       NOT NULL COMMENT '所属家族ID',
    title      VARCHAR(200) NOT NULL COMMENT '标题',
    content    MEDIUMTEXT   NULL COMMENT '正文内容',
    version    INT          NOT NULL DEFAULT 1 COMMENT '版本号（每次审核通过 +1）',
    updated_by BIGINT       NULL COMMENT '最后编辑人',
    ext        JSON         NULL COMMENT '扩展字段（自定义属性）',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_family (family_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族历史主文档（全员可编辑，修改经家族管理员审核后生效）';

-- 13. 家族公告表
CREATE TABLE family_notice (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    family_id    BIGINT       NOT NULL COMMENT '所属家族ID',
    title        VARCHAR(200) NOT NULL COMMENT '标题',
    content      TEXT         NULL COMMENT '内容',
    is_top       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
    publisher_id BIGINT       NULL COMMENT '发布人',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_time (family_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族公告表';

-- 14. 留言墙表
CREATE TABLE message (
    id         BIGINT        NOT NULL AUTO_INCREMENT COMMENT '留言ID',
    family_id  BIGINT        NOT NULL COMMENT '所属家族ID',
    user_id    BIGINT        NOT NULL COMMENT '留言人',
    content    VARCHAR(1000) NOT NULL COMMENT '留言内容',
    status     TINYINT       NOT NULL DEFAULT 1 COMMENT '1正常 2被管理员删除',
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_family_time (family_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家族留言墙表';

-- 15. 站内通知表
CREATE TABLE notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    user_id     BIGINT       NOT NULL COMMENT '接收人用户ID',
    type        VARCHAR(30)  NULL COMMENT '类型: JOIN_APPROVED/JOIN_REJECTED/SUBMIT_APPROVED/SUBMIT_REJECTED/NEW_NOTICE/SYSTEM',
    title       VARCHAR(200) NULL COMMENT '标题',
    content     VARCHAR(500) NULL COMMENT '内容',
    target_type VARCHAR(30)  NULL COMMENT '关联对象类型（跳转用）',
    target_id   BIGINT       NULL COMMENT '关联对象ID（跳转用）',
    is_read     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_read (user_id, is_read, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '站内通知表';

-- 16. 通用审核日志表（审计用）
CREATE TABLE review_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    family_id   BIGINT       NULL COMMENT '所属家族ID',
    target_type VARCHAR(30)  NOT NULL COMMENT '审核对象类型: join_request/timeline_event/museum_item/content_edit_proposal',
    target_id   BIGINT       NOT NULL COMMENT '审核对象ID',
    action      VARCHAR(20)  NOT NULL COMMENT 'APPROVE/REJECT',
    reviewer_id BIGINT       NULL COMMENT '审核人',
    comment     VARCHAR(500) NULL COMMENT '审核意见',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_target (target_type, target_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '通用审核日志表';

-- 17. 短信验证码发送记录表（兜底审计，主流程走缓存）
CREATE TABLE sms_code (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    phone      VARCHAR(11)  NOT NULL COMMENT '手机号',
    code_hash  VARCHAR(100) NOT NULL COMMENT '验证码哈希',
    expire_at  DATETIME     NOT NULL COMMENT '过期时间',
    ip         VARCHAR(50)  NULL COMMENT '发送IP',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_phone_time (phone, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '短信验证码发送记录表';

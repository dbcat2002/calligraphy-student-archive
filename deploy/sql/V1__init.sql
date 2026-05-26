-- ============================================================
-- V1__init.sql · 中老年硬笔书法学员档案系统 · 完整建表
-- 字段命名与 DEVELOPMENT.md V1.2 第四章 + 原型 Mock 数据 100% 一致
-- ============================================================

-- -----------------------------------------------------------
-- 系统模块 sys_*
-- -----------------------------------------------------------

CREATE TABLE sys_employee (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    username        VARCHAR(64)      NOT NULL,
    password        VARCHAR(128)     NOT NULL,
    real_name       VARCHAR(64)      NOT NULL,
    phone           VARCHAR(32)      DEFAULT NULL,
    email           VARCHAR(128)     DEFAULT NULL,
    avatar          VARCHAR(255)     DEFAULT NULL,
    status          TINYINT          NOT NULL DEFAULT 1 COMMENT '1启用/0禁用',
    team_id         BIGINT UNSIGNED  DEFAULT NULL,
    primary_role_id BIGINT UNSIGNED  DEFAULT NULL,
    last_login_at   DATETIME         DEFAULT NULL,
    last_login_ip   VARCHAR(64)      DEFAULT NULL,
    remark          VARCHAR(255)     DEFAULT NULL,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_username (username),
    KEY idx_team_id (team_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工表';

CREATE TABLE sys_role (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    role_code       VARCHAR(64)      NOT NULL,
    role_name       VARCHAR(64)      NOT NULL,
    description     VARCHAR(255)     DEFAULT NULL,
    is_builtin      TINYINT          NOT NULL DEFAULT 0 COMMENT '0否/1内置不可删',
    sort_order      INT              NOT NULL DEFAULT 0,
    status          TINYINT          NOT NULL DEFAULT 1,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';

CREATE TABLE sys_permission (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    perm_code       VARCHAR(128)     NOT NULL,
    perm_name       VARCHAR(64)      NOT NULL,
    module          VARCHAR(64)      NOT NULL,
    action          VARCHAR(64)      DEFAULT NULL,
    type            VARCHAR(16)      NOT NULL DEFAULT 'api' COMMENT 'menu/button/api',
    parent_id       BIGINT UNSIGNED  DEFAULT NULL,
    sort_order      INT              NOT NULL DEFAULT 0,
    description     VARCHAR(255)     DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_perm_code (perm_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='权限点表';

CREATE TABLE sys_role_permission (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    role_id         BIGINT UNSIGNED  NOT NULL,
    permission_id   BIGINT UNSIGNED  NOT NULL,
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色权限关联表';

CREATE TABLE sys_employee_role (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    employee_id     BIGINT UNSIGNED  NOT NULL,
    role_id         BIGINT UNSIGNED  NOT NULL,
    is_primary      TINYINT          NOT NULL DEFAULT 0 COMMENT '0否/1主角色',
    UNIQUE KEY uk_emp_role (employee_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='员工角色关联表';

-- -----------------------------------------------------------
-- 组织模块 org_*
-- -----------------------------------------------------------

CREATE TABLE org_team (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    team_code       VARCHAR(64)      NOT NULL,
    team_name       VARCHAR(64)      NOT NULL,
    team_type       VARCHAR(32)      NOT NULL COMMENT 'training_camp/companion_camp/member_service',
    description     VARCHAR(255)     DEFAULT NULL,
    sort_order      INT              NOT NULL DEFAULT 0,
    status          TINYINT          NOT NULL DEFAULT 1,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_team_code (team_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='团队表';

CREATE TABLE org_supervisor_member (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    supervisor_id   BIGINT UNSIGNED  NOT NULL,
    member_id       BIGINT UNSIGNED  NOT NULL,
    team_id         BIGINT UNSIGNED  NOT NULL,
    started_at      DATETIME         NOT NULL,
    status          VARCHAR(16)      NOT NULL DEFAULT 'active' COMMENT 'active/inactive',
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='主管成员关系表';

CREATE TABLE org_supervisor_member_history (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    supervisor_id   BIGINT UNSIGNED  NOT NULL,
    member_id       BIGINT UNSIGNED  NOT NULL,
    team_id         BIGINT UNSIGNED  NOT NULL,
    started_at      DATETIME         NOT NULL,
    ended_at        DATETIME         DEFAULT NULL,
    change_reason   VARCHAR(255)     DEFAULT NULL,
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='主管成员关系历史表';

CREATE TABLE org_employee_data_grant (
    id                  BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    grantee_employee_id BIGINT UNSIGNED  NOT NULL,
    target_type         VARCHAR(32)      NOT NULL COMMENT 'student/team',
    target_id           BIGINT UNSIGNED  NOT NULL,
    grant_type          VARCHAR(16)      NOT NULL DEFAULT 'read_only' COMMENT 'read_only/full',
    valid_until         DATETIME         DEFAULT NULL,
    granted_by          BIGINT UNSIGNED  DEFAULT NULL,
    reason              VARCHAR(255)     DEFAULT NULL,
    status              VARCHAR(16)      NOT NULL DEFAULT 'active' COMMENT 'active/revoked/expired',
    created_by          BIGINT UNSIGNED  DEFAULT NULL,
    created_at          DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by          BIGINT UNSIGNED  DEFAULT NULL,
    updated_at          DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted             TINYINT          NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据授权表';

-- -----------------------------------------------------------
-- 学员档案模块 stu_*
-- -----------------------------------------------------------

CREATE TABLE stu_student (
    id                      BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_no              VARCHAR(32)      NOT NULL,
    name                    VARCHAR(64)      NOT NULL,
    wechat_nickname         VARCHAR(128)     DEFAULT NULL,
    phone                   VARCHAR(32)      DEFAULT NULL,
    wechat_id               VARCHAR(128)     DEFAULT NULL,
    external_customer_id    VARCHAR(128)     DEFAULT NULL,
    city                    VARCHAR(64)      DEFAULT NULL,
    age_range               VARCHAR(16)      DEFAULT NULL COMMENT '50-55/56-60/61-65/66+',
    source_channel          VARCHAR(64)      DEFAULT NULL,
    -- 基础信息扩展 (V1.2)
    gender                  VARCHAR(8)       DEFAULT NULL COMMENT 'male/female',
    age                     INT              DEFAULT NULL,
    birthday                DATE             DEFAULT NULL,
    occupation              VARCHAR(64)      DEFAULT NULL,
    marital_status          VARCHAR(128)     DEFAULT NULL,
    is_retired              TINYINT          DEFAULT NULL,
    free_time_slots         VARCHAR(128)     DEFAULT NULL,
    member_docking_date     DATE             DEFAULT NULL,
    initial_overview        TEXT             DEFAULT NULL,
    -- 归属与状态
    current_stage           VARCHAR(32)      NOT NULL COMMENT 'training_camp/companion_camp/member_service',
    current_team_id         BIGINT UNSIGNED  DEFAULT NULL,
    current_owner_id        BIGINT UNSIGNED  DEFAULT NULL COMMENT '可空=待分配池',
    current_supervisor_id   BIGINT UNSIGNED  DEFAULT NULL,
    training_camp_period    VARCHAR(64)      DEFAULT NULL,
    assignment_status       VARCHAR(16)      NOT NULL DEFAULT 'assigned' COMMENT 'assigned/unassigned',
    user_status             VARCHAR(32)      DEFAULT NULL COMMENT 'just_enrolled/high_engagement/starting_silent/re_active/starting_consult/hesitating/high_intent/dealt/stable_learning/churn_risk',
    enrollment_date         DATE             DEFAULT NULL COMMENT '入营时间',
    risk_status             VARCHAR(16)      NOT NULL DEFAULT 'normal' COMMENT 'normal/attention/high_risk/lost',
    intent_level            VARCHAR(4)       DEFAULT NULL COMMENT 'A/B/C/D',
    deal_status             VARCHAR(16)      NOT NULL DEFAULT 'none' COMMENT 'none/deal_980/deal_3980/repeat',
    purchased_products      JSON             DEFAULT NULL,
    -- 会员活跃和认可度 (V1.2)
    activity_level          VARCHAR(32)      DEFAULT NULL,
    service_participation   VARCHAR(32)      DEFAULT NULL,
    class_integration       VARCHAR(32)      DEFAULT NULL,
    current_satisfaction    VARCHAR(32)      DEFAULT NULL,
    best_point              VARCHAR(255)     DEFAULT NULL,
    worst_point             VARCHAR(255)     DEFAULT NULL,
    teacher_trust           VARCHAR(32)      DEFAULT NULL,
    class_teacher_trust     VARCHAR(32)      DEFAULT NULL,
    community_belonging     VARCHAR(32)      DEFAULT NULL,
    willing_to_share        VARCHAR(16)      DEFAULT NULL,
    spread_willingness      VARCHAR(32)      DEFAULT NULL,
    emotional_value_need    VARCHAR(64)      DEFAULT NULL,
    companionship_need      VARCHAR(64)      DEFAULT NULL,
    -- 会员消费能力初级判断 (V1.2)
    payment_ability         VARCHAR(32)      DEFAULT NULL,
    need_focus_followup     TINYINT          DEFAULT NULL,
    historical_consumption  VARCHAR(32)      DEFAULT NULL,
    price_sensitivity       VARCHAR(32)      DEFAULT NULL,
    high_ticket_acceptance  VARCHAR(32)      DEFAULT NULL,
    suitable_as_case        TINYINT          DEFAULT NULL,
    interested_member_benefit VARCHAR(255)  DEFAULT NULL,
    -- 其他
    remark                  VARCHAR(500)     DEFAULT NULL,
    last_followup_at        DATETIME         DEFAULT NULL,
    created_by              BIGINT UNSIGNED  DEFAULT NULL,
    created_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by              BIGINT UNSIGNED  DEFAULT NULL,
    updated_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted                 TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_student_no (student_no),
    KEY idx_phone (phone),
    KEY idx_wechat_id (wechat_id),
    KEY idx_external_customer_id (external_customer_id),
    KEY idx_current_owner (current_owner_id),
    KEY idx_current_team (current_team_id),
    KEY idx_current_stage (current_stage),
    KEY idx_assignment_status (assignment_status),
    KEY idx_user_status (user_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员主表';

CREATE TABLE stu_tag (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    tag_name        VARCHAR(64)      NOT NULL,
    tag_color       VARCHAR(16)      DEFAULT NULL,
    tag_category    VARCHAR(32)      NOT NULL DEFAULT 'learning' COMMENT 'learning/personality/risk/conversion',
    sort_order      INT              NOT NULL DEFAULT 0,
    status          TINYINT          NOT NULL DEFAULT 1,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标签字典';

CREATE TABLE stu_student_tag (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id      BIGINT UNSIGNED  NOT NULL,
    tag_id          BIGINT UNSIGNED  NOT NULL,
    source_type     VARCHAR(16)      NOT NULL DEFAULT 'manual' COMMENT 'manual/auto',
    auto_rule_id    BIGINT UNSIGNED  DEFAULT NULL,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_student_tag (student_id, tag_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员标签关联';

CREATE TABLE stu_owner_history (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id      BIGINT UNSIGNED  NOT NULL,
    owner_id        BIGINT UNSIGNED  NOT NULL,
    supervisor_id   BIGINT UNSIGNED  DEFAULT NULL,
    team_id         BIGINT UNSIGNED  DEFAULT NULL,
    stage           VARCHAR(32)      DEFAULT NULL,
    started_at      DATETIME         NOT NULL,
    ended_at        DATETIME         DEFAULT NULL COMMENT 'NULL=当前有效',
    source_type     VARCHAR(32)      NOT NULL COMMENT 'initial/transfer/supervisor_assign/admin_assign',
    source_ref_id   BIGINT UNSIGNED  DEFAULT NULL,
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_student_id (student_id),
    KEY idx_owner_id (owner_id),
    KEY idx_owner_ended (owner_id, ended_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='负责人历史';

CREATE TABLE stu_stage_history (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id      BIGINT UNSIGNED  NOT NULL,
    stage           VARCHAR(32)      NOT NULL,
    team_id         BIGINT UNSIGNED  DEFAULT NULL,
    owner_id        BIGINT UNSIGNED  DEFAULT NULL,
    period          VARCHAR(64)      DEFAULT NULL,
    started_at      DATETIME         NOT NULL,
    ended_at        DATETIME         DEFAULT NULL,
    source_type     VARCHAR(32)      DEFAULT NULL,
    source_ref_id   BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='阶段历史';

CREATE TABLE stu_service_record (
    id                      BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id              BIGINT UNSIGNED  NOT NULL,
    owner_id                BIGINT UNSIGNED  DEFAULT NULL,
    stage                   VARCHAR(32)      DEFAULT NULL,
    content                 TEXT             DEFAULT NULL,
    service_type            VARCHAR(32)      DEFAULT NULL,
    intent_level_snapshot   VARCHAR(4)       DEFAULT NULL,
    risk_status_snapshot    VARCHAR(16)      DEFAULT NULL,
    next_followup_at        DATETIME         DEFAULT NULL,
    attachments             JSON             DEFAULT NULL,
    created_by              BIGINT UNSIGNED  DEFAULT NULL,
    created_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by              BIGINT UNSIGNED  DEFAULT NULL,
    updated_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted                 TINYINT          NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='服务记录';

-- V1.2 新增：生命周期事件
CREATE TABLE stu_lifecycle_event (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id      BIGINT UNSIGNED  NOT NULL,
    event_type      VARCHAR(32)      NOT NULL COMMENT 'stage_change/deal/transfer/import/custom',
    event_name      VARCHAR(64)      NOT NULL,
    event_time      DATETIME         NOT NULL,
    ref_id          BIGINT UNSIGNED  DEFAULT NULL,
    ref_type        VARCHAR(32)      DEFAULT NULL,
    metadata        JSON             DEFAULT NULL,
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_student_time (student_id, event_time),
    KEY idx_event_type (event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='生命周期事件';

-- V1.2 新增：自动标签规则
CREATE TABLE stu_auto_tag_rule (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    rule_code       VARCHAR(64)      NOT NULL,
    rule_name       VARCHAR(64)      NOT NULL,
    tag_id          BIGINT UNSIGNED  NOT NULL,
    tag_category    VARCHAR(32)      NOT NULL,
    check_expression VARCHAR(255)    DEFAULT NULL,
    check_cron      VARCHAR(64)      NOT NULL DEFAULT '0 0 2 * * ?' COMMENT '默认凌晨2点',
    is_enabled      TINYINT          NOT NULL DEFAULT 0,
    priority        INT              NOT NULL DEFAULT 0,
    description     VARCHAR(255)     DEFAULT NULL,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_rule_code (rule_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='自动标签规则';

-- V1.2 新增：赠送产品/权益
CREATE TABLE stu_gift_product (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id      BIGINT UNSIGNED  NOT NULL,
    product_name    VARCHAR(128)     NOT NULL,
    gift_date       DATE             DEFAULT NULL,
    valid_until     DATE             DEFAULT NULL,
    status          VARCHAR(16)      NOT NULL DEFAULT 'active' COMMENT 'active/expired/revoked',
    granted_by      BIGINT UNSIGNED  DEFAULT NULL,
    remark          VARCHAR(255)     DEFAULT NULL,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='赠送产品/权益';

-- -----------------------------------------------------------
-- 学员导入模块
-- -----------------------------------------------------------

CREATE TABLE stu_import_batch (
    id                      BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    batch_no                VARCHAR(64)      NOT NULL,
    file_name               VARCHAR(255)     DEFAULT NULL,
    file_url                VARCHAR(500)     DEFAULT NULL,
    import_type             VARCHAR(16)      NOT NULL DEFAULT 'student' COMMENT 'student/chat',
    default_team_id         BIGINT UNSIGNED  DEFAULT NULL,
    default_owner_id        BIGINT UNSIGNED  DEFAULT NULL,
    default_supervisor_id   BIGINT UNSIGNED  DEFAULT NULL,
    default_stage           VARCHAR(32)      DEFAULT NULL,
    default_period          VARCHAR(64)      DEFAULT NULL,
    default_source_channel  VARCHAR(64)      DEFAULT NULL,
    duplicate_strategy      VARCHAR(16)      NOT NULL DEFAULT 'skip' COMMENT 'skip/update/prompt',
    total_count             INT              NOT NULL DEFAULT 0,
    success_count           INT              NOT NULL DEFAULT 0,
    failed_count            INT              NOT NULL DEFAULT 0,
    duplicate_count         INT              NOT NULL DEFAULT 0,
    unassigned_count        INT              NOT NULL DEFAULT 0,
    status                  VARCHAR(16)      NOT NULL DEFAULT 'uploading' COMMENT 'uploading/parsing/done/failed',
    operator_id             BIGINT UNSIGNED  DEFAULT NULL,
    started_at              DATETIME         DEFAULT NULL,
    finished_at             DATETIME         DEFAULT NULL,
    error_summary           TEXT             DEFAULT NULL,
    created_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_batch_no (batch_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员导入批次';

CREATE TABLE stu_import_error (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    batch_id        BIGINT UNSIGNED  NOT NULL,
    `row_number`    INT              DEFAULT NULL,
    raw_data        JSON             DEFAULT NULL,
    error_type      VARCHAR(64)      DEFAULT NULL,
    error_message   VARCHAR(500)     DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员导入错误';

-- -----------------------------------------------------------
-- 学员流转模块
-- -----------------------------------------------------------

CREATE TABLE stu_transfer (
    id                      BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    transfer_no             VARCHAR(64)      NOT NULL,
    student_id              BIGINT UNSIGNED  NOT NULL,
    initiator_id            BIGINT UNSIGNED  NOT NULL,
    initiator_team_id       BIGINT UNSIGNED  DEFAULT NULL,
    from_owner_id           BIGINT UNSIGNED  DEFAULT NULL,
    from_stage              VARCHAR(32)      DEFAULT NULL,
    to_team_id              BIGINT UNSIGNED  DEFAULT NULL,
    to_owner_id             BIGINT UNSIGNED  DEFAULT NULL COMMENT '可空=流给主管',
    to_supervisor_id        BIGINT UNSIGNED  DEFAULT NULL,
    transfer_type           VARCHAR(32)      NOT NULL COMMENT 'intra_team/cross_team/deal_to_next/no_deal_continue/supervisor_assign/admin_force',
    transfer_reason         VARCHAR(500)     DEFAULT NULL,
    -- 结构化阶段总结 (V1.2)
    core_concerns           JSON             DEFAULT NULL,
    user_personality        JSON             DEFAULT NULL,
    current_status_summary  JSON             DEFAULT NULL,
    recommended_followup    VARCHAR(255)     DEFAULT NULL,
    best_contact_point      VARCHAR(255)     DEFAULT NULL,
    stage_summary           TEXT             DEFAULT NULL,
    risk_alert              TEXT             DEFAULT NULL,
    next_step_advice        TEXT             DEFAULT NULL,
    is_dealt                TINYINT          NOT NULL DEFAULT 0,
    order_id                BIGINT UNSIGNED  DEFAULT NULL,
    attachments             JSON             DEFAULT NULL,
    status                  VARCHAR(16)      NOT NULL DEFAULT 'draft' COMMENT 'draft/pending/accepted/rejected/cancelled',
    submitted_at            DATETIME         DEFAULT NULL,
    accepted_at             DATETIME         DEFAULT NULL,
    rejected_at             DATETIME         DEFAULT NULL,
    cancelled_at            DATETIME         DEFAULT NULL,
    reject_reason           VARCHAR(500)     DEFAULT NULL,
    cancel_reason           VARCHAR(500)     DEFAULT NULL,
    remark                  VARCHAR(500)     DEFAULT NULL,
    created_by              BIGINT UNSIGNED  DEFAULT NULL,
    created_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by              BIGINT UNSIGNED  DEFAULT NULL,
    updated_at              DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted                 TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_transfer_no (transfer_no),
    KEY idx_student_id (student_id),
    KEY idx_initiator (initiator_id),
    KEY idx_to_owner (to_owner_id),
    KEY idx_status (status),
    KEY idx_to_supervisor (to_supervisor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学员流转单';

CREATE TABLE stu_transfer_log (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    transfer_id     BIGINT UNSIGNED  NOT NULL,
    from_status     VARCHAR(16)      DEFAULT NULL,
    to_status       VARCHAR(16)      DEFAULT NULL,
    action          VARCHAR(32)      NOT NULL,
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    reason          VARCHAR(500)     DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='流转日志';

-- -----------------------------------------------------------
-- 聊天记录模块
-- -----------------------------------------------------------

CREATE TABLE chat_import_batch (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    batch_no        VARCHAR(64)      NOT NULL,
    file_name       VARCHAR(255)     DEFAULT NULL,
    file_url        VARCHAR(500)     DEFAULT NULL,
    total_count     INT              NOT NULL DEFAULT 0,
    success_count   INT              NOT NULL DEFAULT 0,
    failed_count    INT              NOT NULL DEFAULT 0,
    duplicate_count INT              NOT NULL DEFAULT 0,
    status          VARCHAR(16)      NOT NULL DEFAULT 'uploading',
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    started_at      DATETIME         DEFAULT NULL,
    finished_at     DATETIME         DEFAULT NULL,
    error_summary   TEXT             DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_batch_no (batch_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='聊天导入批次';

CREATE TABLE chat_message (
    id                  BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    batch_id            BIGINT UNSIGNED  DEFAULT NULL,
    student_id          BIGINT UNSIGNED  NOT NULL,
    employee_id         BIGINT UNSIGNED  DEFAULT NULL,
    conversation_id     VARCHAR(128)     DEFAULT NULL,
    external_message_id VARCHAR(128)     DEFAULT NULL,
    sender_type         VARCHAR(16)      NOT NULL COMMENT 'employee/student/system',
    sender_name         VARCHAR(128)     DEFAULT NULL,
    message_time        DATETIME(3)      NOT NULL,
    message_type        VARCHAR(16)      NOT NULL DEFAULT 'text' COMMENT 'text/image/voice/video/file/link/video_account_link/mixed/system/unsupported',
    text_content        LONGTEXT         DEFAULT NULL,
    raw_content         JSON             DEFAULT NULL,
    media_url           VARCHAR(500)     DEFAULT NULL,
    content_hash        CHAR(64)         DEFAULT NULL COMMENT 'SHA-256去重',
    is_important        TINYINT          NOT NULL DEFAULT 0,
    important_reason    VARCHAR(255)     DEFAULT NULL,
    important_marked_by BIGINT UNSIGNED  DEFAULT NULL,
    important_marked_at DATETIME         DEFAULT NULL,
    remark              VARCHAR(255)     DEFAULT NULL,
    created_at          DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_student_employee_time (student_id, employee_id, message_time),
    KEY idx_conversation_time (conversation_id, message_time),
    KEY idx_external_msg (external_message_id),
    KEY idx_content_hash (content_hash),
    KEY idx_message_time (message_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='聊天消息';

CREATE TABLE chat_import_error (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    batch_id        BIGINT UNSIGNED  NOT NULL,
    `row_number`    INT              DEFAULT NULL,
    raw_data        JSON             DEFAULT NULL,
    error_type      VARCHAR(64)      DEFAULT NULL,
    error_message   VARCHAR(500)     DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='聊天导入错误';

-- -----------------------------------------------------------
-- 订单与商机
-- -----------------------------------------------------------

CREATE TABLE order_record (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    order_no        VARCHAR(64)      NOT NULL,
    student_id      BIGINT UNSIGNED  NOT NULL,
    owner_id        BIGINT UNSIGNED  DEFAULT NULL,
    product_type    VARCHAR(64)      DEFAULT NULL,
    amount          DECIMAL(10,2)    DEFAULT NULL,
    deal_at         DATETIME         DEFAULT NULL,
    status          VARCHAR(16)      NOT NULL DEFAULT 'paid' COMMENT 'paid/refunded/cancelled',
    remark          VARCHAR(500)     DEFAULT NULL,
    created_by      BIGINT UNSIGNED  DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      BIGINT UNSIGNED  DEFAULT NULL,
    updated_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT          NOT NULL DEFAULT 0,
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单';

CREATE TABLE opp_opportunity (
    id                  BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    student_id          BIGINT UNSIGNED  NOT NULL,
    owner_id            BIGINT UNSIGNED  DEFAULT NULL,
    product_type        VARCHAR(64)      DEFAULT NULL,
    intent_level        VARCHAR(4)       DEFAULT NULL,
    expected_amount     DECIMAL(10,2)    DEFAULT NULL,
    expected_deal_at    DATETIME         DEFAULT NULL,
    status              VARCHAR(16)      NOT NULL DEFAULT 'open' COMMENT 'open/won/lost',
    description         TEXT             DEFAULT NULL,
    next_action         VARCHAR(255)     DEFAULT NULL,
    created_by          BIGINT UNSIGNED  DEFAULT NULL,
    created_at          DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by          BIGINT UNSIGNED  DEFAULT NULL,
    updated_at          DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted             TINYINT          NOT NULL DEFAULT 0,
    KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商机';

-- -----------------------------------------------------------
-- 日志模块
-- -----------------------------------------------------------

CREATE TABLE log_operation (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    request_id      VARCHAR(64)      DEFAULT NULL,
    operator_id     BIGINT UNSIGNED  DEFAULT NULL,
    operator_name   VARCHAR(64)      DEFAULT NULL,
    target_type     VARCHAR(32)      NOT NULL,
    target_id       BIGINT UNSIGNED  DEFAULT NULL,
    action          VARCHAR(32)      NOT NULL,
    before_data     LONGTEXT         DEFAULT NULL,
    after_data      LONGTEXT         DEFAULT NULL,
    ip              VARCHAR(64)      DEFAULT NULL,
    user_agent      VARCHAR(500)     DEFAULT NULL,
    success         TINYINT          NOT NULL DEFAULT 1,
    fail_reason     VARCHAR(500)     DEFAULT NULL,
    remark          VARCHAR(500)     DEFAULT NULL,
    created_at      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_operator_id (operator_id),
    KEY idx_target (target_type, target_id),
    KEY idx_created_at (created_at),
    KEY idx_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志';

CREATE TABLE log_login (
    id              BIGINT UNSIGNED  NOT NULL PRIMARY KEY,
    employee_id     BIGINT UNSIGNED  DEFAULT NULL,
    username        VARCHAR(64)      DEFAULT NULL,
    login_at        DATETIME         NOT NULL,
    login_ip        VARCHAR(64)      DEFAULT NULL,
    user_agent      VARCHAR(500)     DEFAULT NULL,
    success         TINYINT          NOT NULL DEFAULT 1,
    fail_reason     VARCHAR(255)     DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志';

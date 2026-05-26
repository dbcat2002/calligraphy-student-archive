# 中老年硬笔书法学员档案系统 · 完整开发文档

> 版本：V1.2 · 适用对象：Claude Code 协同开发
> 配套文件：`README.md`（项目入口）、`CLAUDE.md`（AI 协作规范）
> V1.1 关键更新：新增"原型先行"阶段（Sprint -1）、原型设计规范（第九章）、原型/文档/代码三同步纪律
> V1.2 关键更新：基于业务方修改意见（优化需求.docx / 需求.docx / 会员基本信息表格4.29.xlsx）同步数据模型与业务设计，新增用户状态/成长概览/生命周期时间轴/学习数据/活跃认可度/消费能力/赠送产品/自动标签/结构化流转等模块，明确V1边界决策

---

## 阅读说明

1. **首次启动 Claude Code 时**：让其先读 `CLAUDE.md` 与本文档第一、二、九章。
2. **进入原型阶段**：按第九章 + Sprint -1 任务清单执行。
3. **进入功能开发**：定位到第十章对应 Sprint，使用其中的"Claude Code 推荐提示词"。
4. **遇到决策冲突时**：以本文档为唯一权威基线；原型与文档冲突时，按"原型优先 → 同步更新文档 → 再写代码"的顺序处理。
5. **本文档不写**：完整 SQL DDL 与完整代码——由 Claude Code 在 Sprint 中按规范产出。

---

## 第一章 · 项目定位与一期边界

### 1.1 一句话定位

面向中老年硬笔书法私域转化链路的"学员全生命周期档案与交接系统"——围绕 **学员归属 / 流转 / 可追溯** 的协作骨架，不是 CRM。

### 1.2 一期五件事

1. 谁能看谁的学员——边界清楚
2. 学员现在归谁负责——单一事实来源
3. 学员流转给谁、为何流转、谁接收了——可追溯
4. 新承接人能不能完整了解历史——交接不断档
5. 所有关键动作是否可追溯——不可抵赖

### 1.3 一期闭环

```
导入/新增 → 分配负责人 → 跟进沉淀 → 成交/未成交
       → 发起流转 → 接收/退回/取消 → 权限自动变化 → 全程留痕
```

### 1.4 一期不做

| 不做项 | 替代承载 |
| --- | --- |
| 企微 API 自动同步 / 会话存档 | 仅 Excel 导入 |
| 自动发消息、自动拉群 | 无 |
| 学员端 / 小程序端 | 仅后台 Web |
| 直播自动接入、AI 摘要 | 无 |
| 语音 / 图片 / 视频解析 | 字段预留，前端显示"暂不支持" |
| 教务、作业、到课、佣金、分销 | 无 |
| 复杂 BI、专属流程 | 用标签 / 服务记录 / 商机 / 订单 / 备注承载 |

### 1.5 V1.2 新增模块的一期边界决策（**重要**）

> 以下模块由业务方修改意见新增，涉及"学习数据""生命周期时间轴""自动标签"等与教务系统交叉的领域。
> 核心原则：**能从现有数据推导的自动做，需要教务数据的预留不硬上，框架和位置留好。**

#### 1.5.1 学习数据

| 指标 | V1 实现 | 说明 |
| --- | --- | --- |
| 累计学习天数 | ✅ 自动算 | 从 stage_history.started_at 到当前日期计算 |
| 最近学习时间 | ✅ 自动算 | 取最近一条 chat_message 或 service_record 的时间 |
| 作业提交次数 | 🔲 预留 | 前端显示"暂无数据（需接入教务系统）" |
| 直播参与次数 | 🔲 预留 | 同上 |
| 被点评次数 | 🔲 预留 | 同上 |
| 连续断练天数 | 🔲 预留 | 同上 |

#### 1.5.2 生命周期时间轴

V1 只展示系统自动产生的事件，架构支持可插拔节点：

| 事件类型 | V1 实现 | 数据来源 |
| --- | --- | --- |
| 阶段变更（入训练营/转陪伴营/转会员） | ✅ | stu_stage_history |
| 成交（980/3980） | ✅ | order_record |
| 流转交接 | ✅ | stu_transfer |
| 学员导入 | ✅ | stu_import_batch |
| 交作业 / 被点评 / 直播参与等 | 🔲 预留 | 等教务系统接入后注册新事件类型 |

时间轴节点架构：事件类型 + 事件时间 + 关联ID + 备注，新增事件类型只需插入 `stu_lifecycle_event` 配置，无需改前端。

#### 1.5.3 自动标签

V1 实现自动标签框架（规则表 + 定时任务），启用 2 条规则：

| 规则 | V1 状态 | 触发逻辑 |
| --- | --- | --- |
| 三天未互动 | ✅ 启用 | 最后一条 chat_message 或 service_record 时间距今 > 3天 |
| 长期潜水 | ✅ 启用 | 最后互动时间距今 > N天（阈值可配置，默认30天） |
| 连续打卡 | 🔲 未启用 | 需每日打卡数据 |
| 主动交作业 | 🔲 未启用 | 需教务数据 |
| 一周未练习 | 🔲 未启用 | 需练习数据 |
| 主动问课程 | 🔲 未启用 | 需语义识别，复杂度高 |

框架设计：`stu_auto_tag_rule`（规则定义）+ 定时任务扫描 + 自动打标签 + 🤖标识，后续新增规则只需配置规则表 + 实现检查方法。

#### 1.5.4 其他新增模块（V1 全量实现）

以下模块不依赖教务数据，V1 全量实现：
- **用户状态**（10种）：`stu_student.user_status` 字段，手动选择
- **学员成长概览**：聚合展示卡片，数据来源于已有字段
- **成交信息**：独立表格卡片，数据来源于 `order_record`
- **会员活跃和认可度**：手动填写的评价字段
- **消费能力初级判断**：手动填写的评价字段
- **赠送产品/权益**：`stu_gift_product` 新表
- **结构化流转选项**：`stu_transfer` 新增 JSON 字段
- **基础信息扩展**：性别/年龄/生日/职业等字段

### 1.6 成功标志（唯一）

> 任何一个学员，在任何一个时间点，**当前归属、历史归属、谁能看、谁能改、为什么变成了现在这样**——都能在系统里被一句话查清楚，且全程留痕。

---

## 第二章 · 技术栈与全局开发约定

### 2.1 后端

| 组件 | 版本 |
| --- | --- |
| JDK | 17 (LTS) |
| Spring Boot | 3.2.x |
| MyBatis-Plus | 3.5.5+ |
| Sa-Token | 1.37.0+ |
| MySQL | 8.0 (utf8mb4) |
| Redis | 7.x |
| EasyExcel | 4.0.x |
| MapStruct | 1.5.x |
| Hutool | 5.8.x |
| Lombok | latest |
| Knife4j | 4.4.x |

### 2.2 前端

| 组件 | 版本 |
| --- | --- |
| Vue | 3.4+ |
| TypeScript | 5.x |
| Vite | 5.x |
| Element Plus | 2.5+ |
| Pinia | 2.x |
| Axios | 1.x |
| Day.js | 1.x |
| Mock.js | 1.x（**原型阶段使用**） |
| ECharts | 5.x（预留） |

### 2.3 命名与编码约定

| 项目 | 约定 |
| --- | --- |
| Java 包名 | `com.calligraphy.{模块}` |
| 表前缀 | `sys_ / org_ / stu_ / chat_ / order_ / opp_ / log_` |
| API 路径 | `/api/v1/{module}/{resource}/{action}` |
| 时间格式 | `LocalDateTime` ↔ `yyyy-MM-dd HH:mm:ss` |
| 主键 | 全部 `Long` ↔ `BIGINT UNSIGNED`，雪花 ID |
| 软删除 | `deleted (TINYINT 0/1)`，MP 全局拦截 |
| 通用字段 | `created_by, created_at, updated_by, updated_at, deleted` |
| 字符集 | `utf8mb4 / utf8mb4_0900_ai_ci` |
| 统一返回 | `{ code, msg, data }` |
| 鉴权头 | `satoken: <token>` |
| 枚举传输 | 一律字符串编码 |

### 2.4 工程质量基线

- **每一个修改 / 删除 / 状态变更接口** 必须三件套：① 功能权限注解 ② 关系权限校验 ③ 操作日志
- **跨表事务**必须显式 `@Transactional(rollbackFor = Exception.class)`
- **聊天导入**必须批量 + 去重前置，禁止逐条 insert
- **原型阶段产物（Mock 接口契约、组件骨架）必须能被 Sprint 1+ 直接复用**，不允许写完原型就丢弃

---

## 第三章 · 项目结构

### 3.1 项目根结构（含原型产物）

```
calligraphy/
├── calligraphy-prototype/        # 【新增】原型项目（独立子工程）
│   ├── package.json
│   ├── vite.config.ts
│   ├── mock/                     # Mock.js 数据 + API 契约
│   │   ├── employee.ts
│   │   ├── student.ts
│   │   ├── transfer.ts
│   │   ├── chat.ts
│   │   └── _scenarios.ts         # 场景化数据预设
│   └── src/
│       ├── App.vue
│       ├── main.ts
│       ├── router/
│       ├── views/
│       │   └── prototype/
│       │       ├── S1-three-roles/      # 场景 1：三角色视图
│       │       ├── S2-transfer-flow/    # 场景 2：流转全流程
│       │       ├── S3-readonly-view/    # 场景 3：历史承接人只读
│       │       ├── S4-import-flow/      # 场景 4：学员导入
│       │       ├── S5-chat-viewer/      # 场景 5：ChatViewer
│       │       ├── S6-pool-assign/      # 场景 6：待分配池
│       │       └── S7-dashboard/        # 场景 7：Dashboard
│       └── shared/                # 与正式工程共享的类型与组件
│
├── calligraphy-backend/          # 后端（Sprint 0 起）
│   └── ...                       # 见 3.2
│
├── calligraphy-frontend/         # 正式前端（Sprint 0 起，复用 prototype 代码）
│   └── ...                       # 见 3.3
│
├── docs/
│   ├── prototype-feedback.md     # 【新增】业务方原型评审反馈记录
│   └── prototype-changelog.md    # 【新增】原型版本变更
│
├── docker-compose.yml
├── .env.example
├── README.md
├── CLAUDE.md
└── DEVELOPMENT.md
```

### 3.2 后端目录骨架

```
calligraphy-backend/
├── pom.xml
├── Dockerfile
└── src/main/
    ├── java/com/calligraphy/
    │   ├── CalligraphyApplication.java
    │   ├── common/
    │   │   ├── annotation/        # @RequiresPerm @DataScope @OperationLog
    │   │   ├── aspect/            # AOP 切面
    │   │   ├── base/              # BaseEntity / BaseController / BaseService
    │   │   ├── config/            # MybatisPlus / SaToken / Cors / Knife4j / Async
    │   │   ├── constant/          # 常量、错误码
    │   │   ├── enums/             # Stage / TeamType / TransferStatus / DataScope
    │   │   ├── exception/         # BusinessException + GlobalHandler
    │   │   ├── result/            # R<T>
    │   │   └── utils/             # IdUtil / IpUtil / DiffUtil / ExcelUtil
    │   ├── modules/
    │   │   ├── auth/              # 登录鉴权
    │   │   ├── system/            # 员工/角色/权限/菜单
    │   │   ├── org/               # 团队/主管成员关系/数据授权
    │   │   ├── student/           # 学员/服务记录/标签/历史
    │   │   ├── importing/         # 学员导入
    │   │   ├── transfer/          # 学员流转
    │   │   ├── chat/              # 聊天记录
    │   │   ├── order/             # 订单
    │   │   ├── opportunity/       # 商机
    │   │   └── log/               # 日志查询
    │   └── security/
    │       ├── PermissionService.java
    │       ├── StudentPermissionChecker.java
    │       └── DataScopeHandler.java
    └── resources/
        ├── application.yml
        ├── application-dev.yml
        ├── application-prod.yml
        ├── mapper/
        ├── db/migration/          # V1__init.sql / V2__seed.sql / ...
        ├── templates/             # Excel 模板
        └── logback-spring.xml
```

### 3.3 前端目录骨架

```
calligraphy-frontend/
├── package.json
├── vite.config.ts
├── tsconfig.json
└── src/
    ├── main.ts
    ├── App.vue
    ├── api/                       # 对应后端模块（接口签名与 prototype/mock 对齐）
    ├── components/
    │   ├── ChatViewer/            # 类微信聊天组件（自 prototype S5 升级）
    │   ├── PermissionWrap/
    │   ├── DataScopeTip/
    │   ├── StudentTimeline/       # 自 prototype S2 升级
    │   └── TransferStatusTag/
    ├── directives/                # v-perm
    ├── layouts/
    │   ├── AdminLayout.vue
    │   └── BlankLayout.vue
    ├── router/
    ├── stores/                    # employee / permission / dict
    ├── styles/
    ├── utils/                     # request / auth / dayjs / downloadFile
    ├── views/
    │   ├── login/
    │   ├── dashboard/
    │   ├── student/               # list / detail / edit / import / unassigned
    │   ├── transfer/              # list / my-pending / my-initiated / detail
    │   ├── chat/                  # import / history
    │   ├── system/                # employees / roles / permissions / teams / supervisor / grants
    │   ├── order/
    │   ├── opportunity/
    │   └── log/
    └── types/
```

---

## 第四章 · 数据模型详细设计

> 本章为权威表结构定义。Sprint 0 生成 `V1__init.sql` 时严格参照。**原型阶段的 Mock 数据字段必须与本章一致**，避免后期返工。

### 4.1 系统模块（sys_*）

#### sys_employee

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | 雪花 |
| username | VARCHAR(64) UK | |
| password | VARCHAR(128) | BCrypt |
| real_name | VARCHAR(64) | |
| phone | VARCHAR(32) | |
| email | VARCHAR(128) | |
| avatar | VARCHAR(255) | |
| status | TINYINT | 1启用 / 0禁用 |
| team_id | BIGINT | 主团队 |
| primary_role_id | BIGINT | 主角色 |
| last_login_at | DATETIME | |
| last_login_ip | VARCHAR(64) | |
| remark | VARCHAR(255) | |
| 通用 5 字段 | | |

索引：`uk_username`、`idx_team_id`、`idx_status`

#### sys_role

`id, role_code(UK), role_name, description, is_builtin(0/1), sort_order, status, 通用字段`

#### sys_permission

`id, perm_code(UK), perm_name, module, action, type(menu/button/api), parent_id, sort_order, description`

#### sys_role_permission

`id, role_id, permission_id`，UK `(role_id, permission_id)`

#### sys_employee_role

`id, employee_id, role_id, is_primary(0/1)`，UK `(employee_id, role_id)`

> 数据库支持多角色，前台一期默认显示主角色（`is_primary=1`）。

### 4.2 组织模块（org_*）

#### org_team

| 字段 | 说明 |
| --- | --- |
| id, team_code(UK), team_name | |
| team_type | `training_camp / companion_camp / member_service` |
| description, sort_order, status, 通用字段 | |

#### org_supervisor_member

`id, supervisor_id, member_id, team_id, started_at, status(active/inactive)`

> 关键规则：每个 `member_id` 同时只能存在一条 `status='active'` 记录（应用层强保证）。
> 切换主管时同事务：关闭旧 + 写历史 + 创建新 + 同步学员 supervisor。

#### org_supervisor_member_history

`id, supervisor_id, member_id, team_id, started_at, ended_at, change_reason, operator_id, created_at`

#### org_employee_data_grant

`id, grantee_employee_id, target_type(student/team), target_id, grant_type(read_only/full), valid_until, granted_by, reason, status, 通用字段`

### 4.3 学员档案模块（stu_*）

#### stu_student（核心主表）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | |
| student_no | VARCHAR(32) UK | `S` + yyyyMMdd + 6 序 |
| name | VARCHAR(64) | |
| wechat_nickname | VARCHAR(128) | |
| phone | VARCHAR(32) | 重要匹配字段 |
| wechat_id | VARCHAR(128) | |
| external_customer_id | VARCHAR(128) | 企微客户 ID |
| city | VARCHAR(64) | |
| age_range | VARCHAR(16) | `50-55 / 56-60 / 61-65 / 66+` |
| source_channel | VARCHAR(64) | |
| **— 基础信息扩展（V1.2 新增）—** | | |
| gender | VARCHAR(8) | `male / female` |
| age | INT | 精确年龄 |
| birthday | DATE | |
| occupation | VARCHAR(64) | 职业/身份 |
| marital_status | VARCHAR(128) | 婚姻/家庭情况 |
| is_retired | TINYINT | 0否 / 1是 |
| free_time_slots | VARCHAR(128) | 空闲时间段 |
| member_docking_date | DATE | 会员对接日期 |
| initial_overview | TEXT | 初步基本情况概述 |
| **— 归属与状态 —** | | |
| current_stage | VARCHAR(32) | `training_camp / companion_camp / member_service` |
| current_team_id | BIGINT | |
| current_owner_id | BIGINT | **可空**（待分配池为 NULL） |
| current_supervisor_id | BIGINT | |
| training_camp_period | VARCHAR(64) | |
| assignment_status | VARCHAR(16) | `assigned / unassigned` |
| user_status | VARCHAR(32) | `just_enrolled / high_engagement / starting_silent / re_active / starting_consult / hesitating / high_intent / dealt / stable_learning / churn_risk` |
| enrollment_date | DATE | 入营时间 |
| risk_status | VARCHAR(16) | `normal / attention / high_risk / lost` |
| intent_level | VARCHAR(4) | `A / B / C / D` |
| deal_status | VARCHAR(16) | `none / deal_980 / deal_3980 / repeat` |
| purchased_products | JSON | |
| **— 会员活跃和认可度（V1.2 新增）—** | | |
| activity_level | VARCHAR(32) | 活跃度 |
| service_participation | VARCHAR(32) | 服务参与度 |
| class_integration | VARCHAR(32) | 班级融入度 |
| current_satisfaction | VARCHAR(32) | 当前满意度 |
| best_point | VARCHAR(255) | 最满意点 |
| worst_point | VARCHAR(255) | 最大不满点 |
| teacher_trust | VARCHAR(32) | 对老师信任度 |
| class_teacher_trust | VARCHAR(32) | 对班主任信任度 |
| community_belonging | VARCHAR(32) | 对社群归属感 |
| willing_to_share | VARCHAR(16) | 是否愿意分享 |
| spread_willingness | VARCHAR(32) | 传播意愿 |
| emotional_value_need | VARCHAR(64) | 情绪价值需求 |
| companionship_need | VARCHAR(64) | 陪伴需求 |
| **— 会员消费能力初级判断（V1.2 新增）—** | | |
| payment_ability | VARCHAR(32) | 支付能力初判 |
| need_focus_followup | TINYINT | 是否需要重点跟进 |
| historical_consumption | VARCHAR(32) | 历史消费能力 |
| price_sensitivity | VARCHAR(32) | 对价格敏感度 |
| high_ticket_acceptance | VARCHAR(32) | 高客单接受度 |
| suitable_as_case | TINYINT | 是否适合做案例 |
| interested_member_benefit | VARCHAR(255) | 对会员权益最感兴趣点 |
| **— 其他 —** | | |
| remark | VARCHAR(500) | |
| last_followup_at | DATETIME | |
| 通用 5 字段 | | |

索引：`uk_student_no`、`idx_phone`、`idx_wechat_id`、`idx_external_customer_id`、`idx_current_owner`、`idx_current_team`、`idx_current_stage`、`idx_assignment_status`、`idx_user_status`

#### stu_tag / stu_student_tag

```
stu_tag(id, tag_name, tag_color, tag_category, sort_order, status, 通用)
stu_student_tag(id, student_id, tag_id, source_type, auto_rule_id, created_by, created_at)  -- UK(student_id, tag_id)
```

> `source_type`: `manual / auto` — 区分手动标签和自动标签（🤖标识）
> `auto_rule_id`: 自动标签来源规则ID，手动标签为NULL
> `tag_category` 扩展为4大类：`learning(学习类) / personality(性格类) / risk(风险类) / conversion(转化类)`

#### stu_auto_tag_rule（V1.2 新增 · 自动标签规则）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | |
| rule_code | VARCHAR(64) UK | 规则编码，如 `no_interaction_3d` |
| rule_name | VARCHAR(64) | 规则名称，如"三天未互动" |
| tag_id | BIGINT | 关联 stu_tag.id |
| tag_category | VARCHAR(32) | 所属标签分类 |
| check_expression | VARCHAR(255) | 检查表达式（Spring EL / 简易规则） |
| check_cron | VARCHAR(64) | 定时任务表达式，默认 `0 0 2 * * ?`（每日凌晨2点） |
| is_enabled | TINYINT | 0未启用 / 1启用 |
| priority | INT | 优先级，数值小优先 |
| description | VARCHAR(255) | 规则说明 |
| 通用 5 字段 | | |

V1 启用规则：
- `no_interaction_3d` — 三天未互动：最后 chat_message 或 service_record 时间距今 > 3天
- `long_term_lurker` — 长期潜水：最后互动时间距今 > 30天（阈值可配）

V1 未启用规则（预留）：
- `continuous_checkin` — 连续打卡
- `active_homework` — 主动交作业
- `no_practice_7d` — 一周未练习
- `active_ask_course` — 主动问课程

#### stu_lifecycle_event（V1.2 新增 · 生命周期事件）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | |
| student_id | BIGINT | |
| event_type | VARCHAR(32) | `stage_change / deal / transfer / import / custom` |
| event_name | VARCHAR(64) | 显示名称，如"进入训练营" |
| event_time | DATETIME | 事件发生时间 |
| ref_id | BIGINT | 关联ID（transfer_id / order_id / batch_id等） |
| ref_type | VARCHAR(32) | 关联类型 |
| metadata | JSON | 扩展信息 |
| operator_id | BIGINT | |
| created_at | DATETIME | |

索引：`idx_student_time(student_id, event_time)`、`idx_event_type`

V1 自动生成事件的触发点：
- 学员导入成功 → `import` 事件
- stage_history 新增 → `stage_change` 事件
- order_record 创建 → `deal` 事件
- transfer accept → `transfer` 事件

#### stu_gift_product（V1.2 新增 · 赠送产品/权益）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT PK | |
| student_id | BIGINT | |
| product_name | VARCHAR(128) | 赠送产品名称 |
| gift_date | DATE | 赠送日期 |
| valid_until | DATE | 有效期至 |
| status | VARCHAR(16) | `active / expired / revoked` |
| granted_by | BIGINT | 赠送操作人 |
| remark | VARCHAR(255) | |
| 通用 5 字段 | | |

索引：`idx_student_id`

#### stu_owner_history（核心审计表）

| 字段 | 说明 |
| --- | --- |
| id, student_id, owner_id, supervisor_id, team_id, stage | |
| started_at, ended_at | NULL 表示当前有效 |
| source_type | `initial / transfer / supervisor_assign / admin_assign` |
| source_ref_id | 流转单 / 导入批次 / 分配单 ID |
| operator_id, created_at | |

索引：`idx_student_id`、`idx_owner_id`、`idx_owner_ended`

#### stu_stage_history

`id, student_id, stage, team_id, owner_id, period, started_at, ended_at, source_type, source_ref_id, created_at`

#### stu_service_record

`id, student_id, owner_id, stage, content(TEXT), service_type, intent_level_snapshot, risk_status_snapshot, next_followup_at, attachments(JSON), 通用字段`

### 4.4 学员导入模块

#### stu_import_batch

```
id, batch_no, file_name, file_url, import_type(student/chat),
default_team_id, default_owner_id, default_supervisor_id,
default_stage, default_period, default_source_channel,
duplicate_strategy(skip/update/prompt),
total_count, success_count, failed_count, duplicate_count, unassigned_count,
status(uploading/parsing/done/failed),
operator_id, started_at, finished_at, error_summary, created_at
```

#### stu_import_error

`id, batch_id, row_number, raw_data(JSON), error_type, error_message, created_at`

### 4.5 学员流转模块

#### stu_transfer

| 字段 | 说明 |
| --- | --- |
| id, transfer_no | `T` + yyyyMMdd + 6 序 |
| student_id | |
| initiator_id, initiator_team_id | |
| from_owner_id, from_stage | 发起时快照 |
| to_team_id, to_owner_id, to_supervisor_id | `to_owner_id` 可空（流给主管时） |
| transfer_type | `intra_team / cross_team / deal_to_next / no_deal_continue / supervisor_assign / admin_force` |
| transfer_reason | |
| **— 结构化阶段总结（V1.2 新增）—** | | |
| core_concerns | JSON | 当前核心顾虑多选：`跟不上 / 缺信心 / 家人反对 / 时间不足 / 价格敏感` |
| user_personality | JSON | 用户性格多选：`慢热 / 需要鼓励 / 理性谨慎 / 爱分享` |
| current_status_summary | JSON | 当前状态多选：`稳定学习 / 开始沉默 / 活跃下降 / 高频互动 / 高意向` |
| recommended_followup | VARCHAR(255) | 推荐跟进方式 |
| best_contact_point | VARCHAR(255) | 当前最有效触点 |
| stage_summary, risk_alert, next_step_advice | TEXT | 补充说明 / 风险提示 / 下一步建议（保留自由文本） |
| is_dealt | 0/1 |
| order_id | |
| attachments | JSON 预留 |
| status | `draft / pending / accepted / rejected / cancelled` |
| submitted_at, accepted_at, rejected_at, cancelled_at | |
| reject_reason, cancel_reason, remark | |
| 通用 5 字段 | |

索引：`idx_student_id`、`idx_initiator`、`idx_to_owner`、`idx_status`、`idx_to_supervisor`

#### stu_transfer_log

`id, transfer_id, from_status, to_status, action, operator_id, reason, created_at`

### 4.6 聊天记录模块

#### chat_import_batch

`id, batch_no, file_name, file_url, total_count, success_count, failed_count, duplicate_count, status, operator_id, started_at, finished_at, error_summary, created_at`

#### chat_message（**预估最大表**）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | BIGINT | |
| batch_id | BIGINT | |
| student_id | BIGINT | |
| employee_id | BIGINT | |
| conversation_id | VARCHAR(128) | |
| external_message_id | VARCHAR(128) | 去重首选 |
| sender_type | VARCHAR(16) | `employee / student / system` |
| sender_name | VARCHAR(128) | |
| message_time | DATETIME(3) | 毫秒级 |
| message_type | VARCHAR(16) | `text/image/voice/video/file/link/video_account_link/mixed/system/unsupported` |
| text_content | LONGTEXT | |
| raw_content | JSON | |
| media_url | VARCHAR(500) | 预留 |
| content_hash | CHAR(64) | SHA-256 去重次选 |
| is_important | TINYINT | |
| important_reason | VARCHAR(255) | |
| important_marked_by | BIGINT | |
| important_marked_at | DATETIME | |
| remark | VARCHAR(255) | |
| created_at | DATETIME | |

索引：
- `idx_student_employee_time(student_id, employee_id, message_time)` — 主查询
- `idx_conversation_time(conversation_id, message_time)`
- `idx_external_msg(external_message_id)` — 去重
- `idx_content_hash(content_hash)` — 去重
- `idx_message_time` — 时间筛选
- `ft_text_content` — 全文索引（ngram）

> 单表 > 5000 万行时考虑按 `student_id` hash 或按 `created_at` 月度分表。一期不分。

#### chat_import_error

结构同 `stu_import_error`。

### 4.7 订单与商机

```
order_record(id, order_no, student_id, owner_id, product_type, amount(DECIMAL 10,2), 
             deal_at, status(paid/refunded/cancelled), remark, 通用字段)

opp_opportunity(id, student_id, owner_id, product_type, intent_level, 
                expected_amount, expected_deal_at, status(open/won/lost), 
                description, next_action, 通用字段)
```

### 4.8 日志模块

#### log_operation

| 字段 | 说明 |
| --- | --- |
| id, request_id | UUID |
| operator_id, operator_name | 冗余姓名（防改名后失真） |
| target_type | `student / transfer / chat / role / employee / team / grant ...` |
| target_id | |
| action | `create / update / delete / transfer_submit / transfer_accept / ...` |
| before_data, after_data | JSON LONGTEXT |
| ip, user_agent | |
| success, fail_reason, remark, created_at | |

索引：`idx_operator_id`、`idx_target(target_type, target_id)`、`idx_created_at`、`idx_action`

#### log_login

`id, employee_id, username, login_at, login_ip, user_agent, success, fail_reason`

---

## 第五章 · 权限系统详细设计

### 5.1 三层权限模型

```
┌─────────────────────────────────────────────────────────┐
│ 层 1：功能权限（perm_code）                                │
│   能否进入功能、能否调用接口                                │
│   实现：@RequiresPerm + Sa-Token AOP                     │
├─────────────────────────────────────────────────────────┤
│ 层 2：数据范围（DataScope）                                │
│   能查看的数据子集                                         │
│   实现：@DataScope + MyBatis 拦截器自动注入 SQL            │
├─────────────────────────────────────────────────────────┤
│ 层 3：学员关系权限（StudentRelation）                      │
│   单条数据细粒度（含历史承接人有限只读）                     │
│   实现：StudentPermissionChecker 显式调用                  │
└─────────────────────────────────────────────────────────┘
```

### 5.2 权限点清单

```
# 学员
student:view, student:create, student:update, student:update_team, student:delete,
student:import, student:export, student:tag, student:assign_unassigned

# 流转
transfer:view, transfer:create, transfer:accept, transfer:reject, transfer:cancel,
transfer:supervisor_assign, transfer:admin_force

# 聊天
chat:view, chat:import, chat:download_template, chat:mark_important

# 订单 / 商机
order:view, order:create, order:update
opportunity:view, opportunity:create, opportunity:update

# 系统
employee:view, employee:create, employee:update, employee:disable
role:view, role:create, role:update, role:delete
permission:assign
team:view, team:create, team:update
supervisor:assign
grant:create, grant:revoke

# 日志
log:view_all, log:view_team, log:view_self
```

### 5.3 数据范围枚举

```java
public enum DataScope {
    ALL,             // 全部（管理员）
    TEAM_MANAGED,    // 本人管理的成员及其学员（主管）
    OWN_CURRENT,     // 本人当前负责
    OWN_HISTORY,     // 本人曾经承接（仅有限只读）
    GRANTED,         // 被授权查看
    CREATED_BY_ME    // 本人创建
}
```

### 5.4 角色 × 权限矩阵

| 角色 | 关键权限 | 默认数据范围 |
| --- | --- | --- |
| 管理员 | 全部 | ALL |
| 训练营主管 | 学员查看/创建/换团队，流转 全套 + supervisor_assign，聊天 查看/导入/标重点，团队日志，员工查看（下属） | TEAM_MANAGED |
| 训练营班主任 | 学员 查看/创建/更新（自己当前），流转 创建/接收，聊天 查看/导入/标重点，订单/商机 全套，自己日志 | OWN_CURRENT + OWN_HISTORY + GRANTED |
| 陪伴营主管/班主任 | 同结构，团队不同 | 同上 |
| 会员服务团队主管/班主任 | 同结构 | 同上 |

### 5.5 学员关系权限校验（伪代码）

```pseudo
canViewStudent(userId, studentId):
    if isAdmin(userId): return ALLOW_FULL
    s = loadStudent(studentId)
    if s.current_owner_id == userId: return ALLOW_FULL
    if s.current_supervisor_id == userId: return ALLOW_FULL
    if isCurrentSupervisorOf(userId, s.current_owner_id): return ALLOW_FULL
    if existsActiveOwnerHistory(userId, studentId): return ALLOW_LIMITED_READONLY
    if hasGrant(userId, studentId): return ALLOW_GRANTED
    return DENY

canEditStudent(userId, studentId):
    if isAdmin(userId): return ALLOW
    s = loadStudent(studentId)
    if s.current_owner_id == userId: return ALLOW
    if s.current_supervisor_id == userId AND hasPerm("student:update_team"): return ALLOW
    return DENY

# 历史承接人有限只读边界（重要 — 必须在原型 S3 中可视化体现）
limitedReadVisibleData:
    可看：基础信息（只读）+ 自己承接期间的服务记录 + 自己的聊天 + 流转前历史摘要 + 当前负责人姓名
    不可看：流转后新服务记录、流转后新聊天、当前负责人详细联系方式（除非授权）
```

### 5.6 接口落地标准模式

```java
@PostMapping("/{id}/update")
@RequiresPerm("student:update")
@OperationLog(action = "update", target = "student")
public R<Void> update(@PathVariable Long id, @RequestBody StudentUpdateDTO dto) {
    studentPermissionChecker.assertCanEdit(StpUtil.getLoginIdAsLong(), id);
    studentService.update(id, dto);
    return R.ok();
}

@GetMapping("/list")
@RequiresPerm("student:view")
@DataScope(type = DataScopeType.STUDENT)
public R<PageResult<StudentVO>> list(StudentQueryDTO dto) { ... }
```

---

## 第六章 · 业务模块详细设计

### 6.1 员工 / 角色 / 权限

- 标准 RBAC
- 修改角色权限必写日志，`before_data / after_data` 序列化整组权限码集合
- 新建员工必须指定 `team_id` + `primary_role_id`
- 禁用员工：① 强制下线 Sa-Token 会话；② 不删 owner_history；③ 名下若有当前学员，提示先做强制流转

### 6.2 主管成员关系变更（核心事务）

```pseudo
@Transactional
changeSupervisor(memberId, newSupervisorId, reason, operator):
    old = orgRepo.findActiveByMember(memberId)
    if old != null:
        old.status = inactive; old.ended_at = now; save(old)
        history.insert(from=old, ended_at=now, change_reason, operator)
    new = create(supervisor=newSupervisorId, member=memberId, started_at=now, status=active)
    save(new)
    studentRepo.updateSupervisorByOwner(memberId, newSupervisorId)  -- 同步学员
    log.write(target=member, before, after, action=change_supervisor)
```

### 6.3 学员档案

#### 详情页结构（前端，7 Tab + V1.2 新增模块）

```
┌─────────────────────────────────────────────────────────┐
│ 学员档案头（姓名 + 标签 + 编号 + 手机号 + ...）          │
│   V1.2新增：用户状态标签 + 入营时间 + 成为粉丝总天数     │
├─────────────────────────────────────────────────────────┤
│ 📊 学员成长概览（V1.2 新增，Tab 上方独立卡片）           │
│   已学习天数(自动) | 当前状态 | 当前风险                   │
│   最近互动(自动) | 最近交作业(预留) | 当前建议             │
├─────────────────────────────────────────────────────────┤
│ 🕐 生命周期时间轴（V1.2 新增，成长概览下方）              │
│   可视化轨道：完成(绿) → 当前(蓝脉冲) → 待发生(灰)       │
│   V1事件：阶段变更 / 成交 / 流转 / 导入                  │
│   预留：交作业 / 被点评 / 直播参与等（等教务接入）         │
├─────────────────────────────────────────────────────────┤
│ Tab 1：概览                                             │
│   基础信息（V1.2 扩展：性别/年龄/生日/职业/婚姻等）       │
│   归属信息（V1.2 新增：用户状态/入营时间）                 │
│   成交信息（V1.2 新增独立表格卡片）                       │
│   学习数据（V1.2 新增：2项自动 + 4项预留）                │
│   会员活跃和认可度（V1.2 新增卡片）                       │
│   消费能力初级判断（V1.2 新增卡片）                       │
│   赠送产品/权益（V1.2 新增表格卡片）                      │
│   标签（V1.2 改为4类分组 + 🤖自动标签标识）               │
│ Tab 2：服务记录（按时间倒序）                             │
│ Tab 3：聊天记录（类微信组件，按员工分组）                  │
│ Tab 4：流转历史（时间线）                                 │
│ Tab 5：订单                                              │
│ Tab 6：商机                                              │
│ Tab 7：操作日志（仅本学员）                               │
└─────────────────────────────────────────────────────────┘
```

#### 学员成长概览数据来源（V1.2）

| 指标 | 数据来源 | V1 状态 |
| --- | --- | --- |
| 已学习天数 | `DATEDIFF(NOW(), stage_history.started_at)` WHERE stage=当前阶段 | ✅ 自动 |
| 当前状态 | `stu_student.user_status` | ✅ 手动选择 |
| 当前风险 | `stu_student.risk_status` + 自动标签规则判断 | ✅ 自动 |
| 最近互动 | `MAX(chat_message.message_time, service_record.updated_at)` | ✅ 自动 |
| 最近交作业 | — | 🔲 预留 |
| 当前建议 | 基于风险状态 + 用户状态的规则映射 | ✅ 自动 |

#### 生命周期时间轴事件生成规则（V1.2）

```
触发点 → 事件：
  stu_stage_history INSERT  → event_type='stage_change', event_name=阶段名
  order_record INSERT       → event_type='deal', event_name=产品名+金额
  stu_transfer ACCEPT       → event_type='transfer', event_name=流转交接
  stu_import_batch DONE     → event_type='import', event_name=学员导入
```

前端渲染：按 event_time 倒序排列，轨道节点按 event_type 映射图标与颜色。

#### 标签系统分类（V1.2）

```
📖 学习类：连续打卡🤖 / 容易断练 / 主动交作业🤖 / 喜欢被点评
😊 性格类：需要鼓励 / 慢热型 / 爱表达 / 理性型
⚠️ 风险类：三天未互动🤖 / 一周未练习🤖 / 长期潜水🤖
🎯 转化类：主动问课程🤖 / 对老师认可高 / 问长期学习 / 价格敏感

🤖 = 自动标签（source_type='auto'），由 stu_auto_tag_rule 规则引擎生成
```

#### 列表查询条件

当前阶段、团队、负责人、风险、意向、成交、**用户状态（V1.2 新增）**、标签、关键词（姓名/昵称/手机号）、分配状态、训练营期数、来源渠道、最近跟进时间、创建时间。

### 6.4 学员导入与初次绑定（**核心**）

#### 6.4.1 导入页表单字段

| 字段 | 必填 |
| --- | --- |
| 当前阶段（默认训练营） | 是 |
| 所属团队（自动联动） | 是 |
| 训练营期数 | 否 |
| 默认负责人 | 否（留空走 Excel / 待分配池） |
| 默认主管（自动联动） | 否 |
| 来源渠道 | 否 |
| 重复处理方式 | 是 |
| Excel 文件 | 是 |

#### 6.4.2 Excel 模板字段

学员姓名 / 微信昵称 / 手机号（推荐）/ 微信号 / 企微客户ID / 城市 / 年龄段 / 来源渠道 / 训练营期数 / 负责人账号 / 标签（`;` 分隔）/ 备注

V1.2 新增列：性别 / 年龄 / 生日 / 职业/身份 / 婚姻家庭情况 / 是否退休 / 空闲时间段 / 会员对接日期 / 初步情况概述 / 用户状态 / 活跃度 / 服务参与度 / 班级融入度 / 当前满意度 / 支付能力初判 / 价格敏感度 / 对会员权益最感兴趣点

#### 6.4.3 绑定优先级（**核心算法**）

```
对每一行：
  if 行内"负责人账号"能匹配到有效员工:
      owner = 该员工
      supervisor = 该员工当前主管
  elif 批次默认负责人不为空:
      owner = 批次默认负责人
      supervisor = 批次默认负责人当前主管
  elif 来源渠道规则匹配（一期预留）:
      owner = 规则推断
  else:
      owner = NULL; supervisor = NULL
      assignment_status = "unassigned"   # 进入待分配池
      current_team_id = 批次配置的团队（必有）
```

#### 6.4.4 重复学员三场景

匹配优先级：`external_customer_id > phone > wechat_id > (wechat_nickname + source_channel + ±30天)`

| 场景 | 处理 |
| --- | --- |
| 已在原训练营班主任手中 | 按 duplicate_strategy：skip / update（仅基础字段，不改 owner）/ prompt |
| 已在其他训练营班主任手中 | **绝不静默改 owner**。错误明细 `duplicate_other_owner`，提示走流转 |
| 已进入陪伴营 / 会员阶段 | 跳过 + 错误明细 `duplicate_advanced_stage`，提示用商机/标签/服务记录承载新信息 |

#### 6.4.5 导入成功事务

每行同事务：
1. `stu_student` insert/update
2. `stu_owner_history` insert (`source_type='initial'`)
3. `stu_stage_history` insert
4. 标签批量 insert
5. `log_operation` write

批次完成后更新 `stu_import_batch.status='done'` 与计数。

#### 6.4.6 待分配池

```
查询：assignment_status='unassigned' AND current_team_id=:team
分配（事务）：
    for each studentId:
        更新 stu_student: current_owner_id, current_supervisor_id, assignment_status='assigned'
        stu_owner_history insert (source_type='supervisor_assign')
        log_operation write
```

### 6.5 学员流转（状态机）

#### 6.5.1 状态机

```
[draft]    --submit--> [pending]
[draft]    --cancel--> [cancelled]
[pending]  --accept--> [accepted]
[pending]  --reject--> [rejected]
[pending]  --cancel--> [cancelled]   (发起人或管理员)
[accepted] [rejected] [cancelled]: 终态
```

#### 6.5.2 接收流转（**最关键事务**）

```
@Transactional
acceptTransfer(transferId, receiverId):
    t = transferRepo.lockForUpdate(transferId)
    assert t.status == pending
    assert receiverId == t.to_owner_id 或 t.to_supervisor_id
    
    # 流转单
    t.status = accepted; t.accepted_at = now; save(t)
    transferLog.insert(from=pending, to=accepted, action=accept, operator=receiverId)
    
    # 关闭旧 owner_history
    oldOH = ownerHistoryRepo.findActiveByStudent(t.student_id)
    oldOH.ended_at = now; save(oldOH)
    
    # 新 owner_history
    save(new OwnerHistory(student_id, receiverId, supervisor=resolveSupervisor(receiverId),
                          team=t.to_team_id, stage=resolveStage(t),
                          source_type='transfer', source_ref_id=t.id,
                          operator_id=receiverId, started_at=now))
    
    # 跨阶段时同步 stage_history
    if 跨阶段(t):
        oldSH = stageHistoryRepo.findActiveByStudent(t.student_id); oldSH.ended_at=now; save(oldSH)
        save(new StageHistory(...))
    
    # 主表
    student = studentRepo.lockForUpdate(t.student_id)
    student.current_team_id = t.to_team_id
    student.current_owner_id = receiverId
    student.current_supervisor_id = newOH.supervisor_id
    student.current_stage = resolveStage(t)
    if t.is_dealt:
        student.deal_status = upgrade(...); student.purchased_products = sync(...)
    save(student)
    
    log_operation.write(target=student, before, after, action='transfer_accept')
```

#### 6.5.2a 流转阶段总结结构化选项（V1.2 新增）

原纯自由文本改为"固定选项 + 补充备注"：

| 字段 | 类型 | 选项 |
| --- | --- | --- |
| 核心顾虑 | 多选 | `跟不上 / 缺信心 / 家人反对 / 时间不足 / 价格敏感` |
| 用户性格 | 多选 | `慢热 / 需要鼓励 / 理性谨慎 / 爱分享` |
| 当前状态 | 多选 | `稳定学习 / 开始沉默 / 活跃下降 / 高频互动 / 高意向` |
| 推荐跟进方式 | 文本 | 自由输入 |
| 当前最有效触点 | 文本 | 自由输入 |
| 补充说明 | 文本域 | 保留原 stage_summary 自由文本 |
| 风险提示 | 文本域 | 保留 |

结构化字段存储于 `stu_transfer.core_concerns / user_personality / current_status_summary`（JSON 数组），接收方可直接查看，无需翻阅长文本。

#### 6.5.3 退回 / 取消

- 退回：必填 `reject_reason` → status=rejected → 学员 owner 不变 → 写日志
- 取消：仅 draft / pending 可取消；管理员可强制取消任意非终态流转

#### 6.5.4 主管二次分配

流转目标为主管时（`to_owner_id=NULL`），主管接收后学员处于"主管手上"状态，UI 显著提示"待分配"。
主管在学员详情页 / 团队页发起"分配给班主任"动作（不走完整流转单，仅产生 `owner_history`，`source_type='supervisor_assign'`）。

#### 6.5.5 流转后权限自动变化（数据驱动）

| 角色 | 流转后状态 |
| --- | --- |
| 新承接人 | 自动 ALLOW_FULL |
| 新承接人主管 | 自动获得 TEAM_MANAGED 范围权限 |
| 原负责人 | 自动降级为 ALLOW_LIMITED_READONLY |
| 原主管 | 自动失去查看权 |
| 管理员 | 始终全权 |
| 被授权人 | 按 `org_user_data_grant` 继续生效 |

### 6.6 聊天记录导入与查看

#### 6.6.1 模板字段

学员标识（手机号/企微客户ID/微信号 至少一种）/ 学员姓名 / 学员微信昵称 / 学员手机号 / 企微客户ID / 员工姓名 / 员工账号 / 发送人类型（employee/student/system）/ 发送人名称 / 消息时间 / 消息类型（一期只处理 text）/ 消息文本内容 / 原始消息内容 / 原始消息ID / 会话ID / 备注

#### 6.6.2 导入流程（**异步**）

```
1. 上传 → 落地文件 → 创建 chat_import_batch(status=parsing)
2. 异步线程池消费：EasyExcel 流式读取（每 1000 行一批）
3. 每批：
   a. 学员匹配：external_customer_id > phone > wechat_id；找不到 → 错误明细
   b. 员工匹配：account → employee_id；找不到 → 错误明细
   c. content_hash = SHA256(student_id|employee_id|conversation_id|sender_type|sender_name|message_time|message_type|text_content)
   d. 去重：external_message_id 已存在 → 丢弃；否则 content_hash 已存在 → 丢弃；否则入库
   e. 批量 insert chat_message
4. 完成更新 batch.status=done + 三个计数
5. 失败行写 chat_import_error
```

#### 6.6.3 ChatViewer 组件

```
布局：
┌────────────────┬──────────────────────────────────────────┐
│ 左：会话列表    │ 右：消息区                                  │
│  - 全部         │   类微信气泡：                              │
│  - 与员工A     │   - employee 右侧                          │
│  - 与员工B     │   - student 左侧                           │
│  - 系统消息    │   - system 居中灰条                        │
│  └ 重点        │   每条：发送人/时间/重点/批次               │
└────────────────┴──────────────────────────────────────────┘
工具条：时间区间、关键词搜索（FT 索引）、仅看重点、按批次
```

非 text 类型一律渲染："📎 暂不支持的消息类型"。

#### 6.6.4 重点标记

拥有 `chat:mark_important` + 学员关系权限的员工可标重点（填原因），取消同样写日志。

### 6.7 操作日志

#### 6.7.1 实现（注解 + AOP + 异步）

```java
@OperationLog(action = "update", target = "student", recordDiff = true)
public void updateStudent(Long id, StudentUpdateDTO dto) { ... }
```

切面逻辑：进方法前查 before → 执行 → 出方法后查 after → diff 序列化 → 异步线程池写入

#### 6.7.2 必打日志的动作

| 模块 | 动作 |
| --- | --- |
| 学员 | create / update / delete / tag_change / merge |
| 流转 | submit / accept / reject / cancel / supervisor_assign / admin_force |
| 聊天 | import_start / import_finish / mark_important / unmark_important |
| 角色权限 | role_create / role_update / role_delete / role_perm_change |
| 员工 | employee_create / employee_update / employee_disable |
| 主管成员 | supervisor_change |
| 授权 | grant_create / grant_revoke |
| 学员详情 | view（敏感数据时记，可配置） |
| 数据导出 | 必须记 |

#### 6.7.3 日志查询页范围

| 范围 | 谁能用 |
| --- | --- |
| 全部 | 管理员（log:view_all） |
| 团队相关 | 主管（log:view_team） |
| 自己 | 任意员工（log:view_self） |

筛选项：操作人 / 对象类型 / 动作 / 时间 / 关键词 / 是否成功 / IP

### 6.8 订单 / 商机

- 仅 CRUD + 列表
- 订单创建后同步学员主表 `deal_status` 与 `purchased_products`
- 流转关联订单时，订单必须已存在
- 一期"订单不可硬删，仅可置 status=cancelled"

---

## 第七章 · API 接口规范

### 7.1 通用约定

```http
POST /api/v1/student/list           # 列表（POST 便于复杂筛选）
GET  /api/v1/student/{id}           # 详情
POST /api/v1/student/create
PUT  /api/v1/student/{id}
DELETE /api/v1/student/{id}
```

返回：

```json
{ "code": 0, "msg": "ok", "data": { "total": 234, "pageNum": 1, "pageSize": 20, "list": [...] } }
```

错误码段位：0 / 1xxx / 2xxx / 3xxx / 4xxx / 5xxx / 6xxx（见第 13.3 节）

### 7.2 接口分组

#### 认证
- `POST /auth/login` `POST /auth/logout` `GET /auth/me`

#### 员工/角色/权限
- `POST /system/employee/list` `POST /system/employee/create` `PUT /system/employee/{id}` `POST /system/employee/{id}/disable` `POST /system/employee/{id}/reset-password`
- `POST /system/role/list` `POST /system/role/create` `PUT /system/role/{id}` `DELETE /system/role/{id}`
- `GET /system/permission/tree`
- `POST /system/role/{id}/permissions`

#### 组织
- `POST /org/team/list` `POST /org/team/create` `PUT /org/team/{id}`
- `POST /org/employee/{employeeId}/team`
- `POST /org/employee/{employeeId}/supervisor`
- `GET /org/supervisor/{userId}/members`
- `GET /org/supervisor-history`
- `POST /org/grant/create` `POST /org/grant/{id}/revoke` `GET /org/grant/list`

#### 学员
- `POST /student/list` `GET /student/{id}` `POST /student/create` `PUT /student/{id}` `DELETE /student/{id}`
- `POST /student/{id}/tags`
- `POST /student/{id}/service-record/create` `POST /student/{id}/service-record/list`
- `GET /student/{id}/owner-history` `GET /student/{id}/stage-history`

#### 学员导入与待分配池
- `GET /student-import/template`
- `POST /student-import/upload`
- `GET /student-import/batch/{batchId}` `POST /student-import/batch/list`
- `GET /student-import/batch/{batchId}/errors` `GET /student-import/batch/{batchId}/errors/export`
- `POST /student/unassigned/list` `POST /student/unassigned/assign`

#### 学员流转
- `POST /transfer/draft/create` `PUT /transfer/{id}/draft`
- `POST /transfer/{id}/submit` `POST /transfer/{id}/accept` `POST /transfer/{id}/reject` `POST /transfer/{id}/cancel`
- `POST /transfer/{id}/supervisor-assign`
- `POST /transfer/admin-force`
- `GET /transfer/{id}` `POST /transfer/list` `POST /transfer/my-initiated` `POST /transfer/my-pending`
- `GET /transfer/student/{studentId}/history`

#### 聊天记录
- `GET /chat/template` `POST /chat/import/upload`
- `GET /chat/import/batch/{batchId}` `POST /chat/import/batch/list`
- `GET /chat/import/batch/{batchId}/errors`
- `POST /chat/messages/by-student`
- `POST /chat/message/{id}/mark-important` `POST /chat/message/{id}/unmark-important`

#### 订单 / 商机
- `POST /order/list` `POST /order/create` `PUT /order/{id}`
- `POST /opportunity/list` `POST /opportunity/create` `PUT /opportunity/{id}`

#### 操作日志
- `POST /log/operation/list` `GET /log/operation/{id}`
- `POST /log/operation/by-student/{studentId}`
- `POST /log/login/list`

---

## 第八章 · 前端页面与关键组件

### 8.1 路由（按权限动态加载）

```
/login
/dashboard
/student         /list /detail/:id /create /edit/:id /import /unassigned /import-batch/:id
/transfer        /list /my-pending /my-initiated /detail/:id /create
/chat            /import /import-batch/:id
/system          /employee /role /permission /team /supervisor /grant
/order           /list
/opportunity     /list
/log             /operation /login
```

### 8.2 关键组件

#### ChatViewer
Props：`studentId`、`employeeId?`、`conversationId?`、`onlyImportant?`、`keyword?`、`timeRange?`
能力：分组切换、虚拟滚动（消息 > 500 启用 vue-virtual-scroller）、搜索高亮、标记重点

#### StudentTimeline
输入：负责人历史 + 阶段历史 + 流转记录
输出：合并后的时间线，节点可点开查看流转单详情

#### v-perm 指令

```html
<el-button v-perm="'student:create'">新增学员</el-button>
```

> 仅做 UI 隐藏，**不能作为唯一防线**。

#### TransferStatusTag

| 状态 | 色调 |
| --- | --- |
| draft | info |
| pending | warning |
| accepted | success |
| rejected | danger |
| cancelled | info |

---

## 第九章 · 原型设计规范（V1.1 新增）

> 本章是 V1.1 新增的核心章节。在没有完成原型阶段之前，**禁止进入 Sprint 0 的功能开发**。

### 9.1 为什么这个项目必须先做原型——本质论证

这个项目的复杂度集中在**"语义"而非"功能"**：

| 难点维度 | 文字能否讲清 | 原因 |
| --- | --- | --- |
| 三层权限模型 | ❌ | 业务方读完会以为是"角色管理" |
| 流转五状态机 | ⚠️ 流程图能讲一半 | 状态变化的"肉眼证据"无法呈现 |
| **历史承接人有限只读** | ❌❌ | 这是最容易翻车的点，必须用对比图 |
| 学员详情 7 Tab 信息密度 | ❌ | 文字描述与实际布局差异巨大 |
| 三角色视图差异 | ❌ | 同一数据三种长相 |
| ChatViewer 类微信组件 | ❌ | 不画原型，开发出来 100% 不像微信 |
| 待分配池批量分配 UX | ⚠️ | 易错点在交互细节 |

> **核心判断**：这个项目的核心交付价值是"数据流变化"，而纯文字文档无法传达数据流。原型的真正价值是把**语义鸿沟**变成**视觉证据**——能让业务方、开发、AI 三方在同一张图前争吵；能争吵的，才是能对齐的。

### 9.2 原型分级

| 层级 | 形态 | 投入 | 本项目应用 |
| --- | --- | --- | --- |
| L1 · 线框图 | 灰白盒子 + 标注 | 0.5-1 天/页 | 标准 CRUD（员工、订单、商机、日志） |
| L2 · 交互原型 | 可点击跳转 | 1-2 天/流程 | 不单独使用，并入 L4 |
| L3 · 高保真静态稿 | 接近成品视觉 | 2-3 天/页 | **不使用** |
| **L4 · 带数据流的原型** | **能模拟状态变化** | **3-5 天/场景** | **7 个核心场景必做** |

### 9.3 7 个核心场景（必做 L4）

#### 🔴 P0 优先级

##### 场景 S1 · 三角色视图差异

**目的**：让业务方一眼理解三层权限的视觉表现。

**页面结构**：左中右三栏并排，同一学员（"张阿姨"）的详情页：

```
┌─────────────────┬─────────────────┬─────────────────┐
│   管理员视角     │    主管视角      │   班主任视角     │
│  顶部蓝条提示    │  顶部紫条提示    │  顶部绿条提示    │
│  全部 7 Tab     │  全部 7 Tab     │  受限 5 Tab     │
│  全部字段可编辑  │  可干预/可调岗   │  仅自己时段数据  │
│  危险操作可见    │  团队范围可见    │  当前归属可见    │
└─────────────────┴─────────────────┴─────────────────┘
```

**Mock 数据**：同一个 `studentId=1001`，三个 `currentEmployee`（admin / supervisor_a / teacher_a），后端响应模拟差异化字段裁剪。

**关键交互**：顶部切换"当前角色"按钮，整个页面实时刷新。

**验收点**：
- 班主任视角看不到"删除学员"按钮
- 班主任视角看不到 Tab 6 商机的"删除"操作
- 主管视角能看到"调岗"按钮，班主任不能
- 顶部提示色与文案明显区分三种角色

##### 场景 S2 · 流转全流程的"前-中-后"快照

**目的**：把流转的状态变化、数据库变化、视图变化用**同一组数据**贯穿。

**页面结构**：单页面 + 顶部时间轴步进器，每步对应不同视图：

```
T0：A 在学员详情页点"发起流转"          → A 看到流转表单
T1：A 提交（draft → pending）            → A 看待发起列表，B 看待办
T2：B 点击接收（pending → accepted）     → 同时展示三个面板：
   ├── A 视图：变成"只读 + 仅自己时段"
   ├── B 视图：成为新主人，看到完整历史
   ├── 主管视图：归属图谱更新
   └── 数据变化面板：列出 owner_history / stage_history / log 各表的变化
T3：B 在新主人身份下添加一条服务记录     → A 看不到这条新记录
```

**数据变化面板示例**：

```
[T2 时刻数据库变化]

stu_student
  current_owner_id: 101 → 102
  current_supervisor_id: 201 → 202
  current_team_id: 1 → 2
  current_stage: training_camp → companion_camp

stu_owner_history
  + 新增记录 #305 (owner=102, started_at=now, source_type=transfer)
  ~ 关闭记录 #304 (owner=101, ended_at=now)

stu_transfer
  status: pending → accepted
  accepted_at: now

log_operation
  + 新增 #5021 (action=transfer_accept, before/after JSON)
```

**关键交互**：步进器可前后切换；每步显示当前数据库状态、三角色视图。

**验收点**：
- T2 完成后，A 视图必须显示"只读"提示条
- A 在 T2 之后能看到的"服务记录"数量必须 = 流转前数量
- B 在 T2 之后能看到的"服务记录"数量必须 = 全部历史
- 数据变化面板字段命名必须与第四章 100% 一致

##### 场景 S3 · 历史承接人"有限只读"视图（**单独画，重点画**）

**目的**：彻底消除"什么是有限只读"的语义模糊。

**页面结构**：左右对比：班主任 A 在流转前 vs 流转后，对同一学员的视图：

```
┌──────────────────────────┬──────────────────────────┐
│  班主任 A（流转前）        │  班主任 A（流转后）        │
│  ━━━━━━━━━━━━━━━━━━     │  ━━━━━━━━━━━━━━━━━━     │
│  [无提示条]              │  [黄色提示条] "此学员已于  │
│                          │   2026-08-15 14:32 流转   │
│                          │   给王老师，您处于历史只读 │
│                          │   视图"                  │
│                          │                          │
│  Tab 1 概览              │  Tab 1 概览              │
│  ✓ 编辑按钮              │  ✗ 编辑按钮（隐藏）      │
│  ✓ 当前联系方式 138...   │  ✓ 当前联系方式 13****  │
│  ✓ 添加标签              │  ✗ 添加标签（隐藏）      │
│                          │                          │
│  Tab 2 服务记录          │  Tab 2 服务记录          │
│  全部 23 条              │  仅自己时段 18 条 + 灰条  │
│                          │  "流转后 5 条新增不可见"  │
│                          │                          │
│  Tab 3 聊天              │  Tab 3 聊天              │
│  全部消息                │  仅 owner_history 时段内 │
│                          │                          │
│  Tab 4 流转历史          │  Tab 4 流转历史          │
│  能看到自己发起的流转     │  能看到所有流转事件（脱敏 │
│                          │  接收人姓名后缀）         │
│                          │                          │
│  Tab 5/6/7               │  Tab 5/6/7（不可见或脱敏）│
└──────────────────────────┴──────────────────────────┘
```

**Mock 数据**：构造一个学员有 23 条服务记录，其中 18 条在 A 承接期间，5 条在 B 接手后。

**验收点**：
- 顶部黄条文案精确符合"此学员已于 X 流转给 Y，您处于历史只读视图"
- 所有写入按钮全部隐藏（不仅是禁用）
- 服务记录数量、聊天数量、订单数量准确按时间窗裁剪
- 联系方式做手机号脱敏（13****8889）

#### 🟡 P1 优先级

##### 场景 S4 · 学员导入"配置 → 解析中 → 结果对比 → 错误明细 → 入库成功"五屏

**Step 1 配置页**：表单（阶段、团队、期数、默认负责人、重复策略、Excel）

**Step 2 解析中**：进度条 + 实时计数（已读取 X 行 / 解析 Y 行 / 待处理 Z 行）

**Step 3 结果对比**：

```
┌────────────────────────────────────────────────────┐
│  导入结果（批次号 IB202608150001）                   │
├────────────────────────────────────────────────────┤
│  📊 总览                                            │
│     总行数：500    成功：387    失败：23            │
│     重复跳过：68   进入待分配池：22                  │
├────────────────────────────────────────────────────┤
│  📋 详细分布（点击下钻）                              │
│     ✅ 成功（387）→ 查看学员                         │
│     ⚠️ 重复-本人手中-跳过（45）→ 查看 Excel 行号     │
│     ⚠️ 重复-他人手中-阻断（18）→ 查看 + 申请流转     │
│     ⚠️ 重复-后续阶段-阻断（5）→ 查看                │
│     ❌ 失败（23）→ 下载错误明细 Excel                │
│     📦 进入待分配池（22）→ 查看 + 立即分配           │
└────────────────────────────────────────────────────┘
```

**Step 4 错误明细**：表格展示每行错误原因 + 原始数据快照 + 下载按钮

**Step 5 入库成功**：跳转至"待分配池"页 / 学员列表（按批次筛选）

**验收点**：
- 三种"重复"必须分开展示，文案准确
- "他人手中"提示"申请流转"按钮（一期可仅跳转流转表单）
- 错误明细可下载 Excel

##### 场景 S5 · ChatViewer 类微信组件

**布局**（必须近似微信网页版）：

```
┌─────────────────┬─────────────────────────────────────┐
│  会话列表        │  消息区                              │
│ ─────────────   │ ─────────────────────────────────  │
│ 🔍 搜索          │  [日期分隔条] 2026-08-15 周五       │
│                 │                                     │
│ ☆ 重点(8)       │  [system 灰条居中] 王老师 进入会话    │
│ ─────────────   │                                     │
│ 全部消息(523)   │  [student 左气泡] 老师好            │
│                 │   时间 10:23                       │
│ 与王老师(120)   │                                     │
│  最近：好的...   │  [employee 右气泡] 您好张阿姨       │
│  ★ 3 条重点    │   ⭐ 已标记                          │
│                 │   时间 10:24 · 来源批次 CB001       │
│ 与李老师(45)    │                                     │
│  最近：再见...   │  [unsupported 占位] 📎 暂不支持的   │
│                 │  消息类型（语音）                    │
│ 系统消息(8)     │                                     │
└─────────────────┴─────────────────────────────────────┘
工具条：[时间区间] [关键词] [仅看重点 ☐] [按批次 ▾] [⋮]
```

**Mock 数据**：构造一个学员 500+ 条消息（含 3 个员工对话 + 系统消息 + 5 条非 text 类型）。

**验收点**：
- 员工消息靠右、学员消息靠左、系统消息居中（视觉差异明显）
- 关键词搜索后高亮命中文字
- 标重点 → 出现 ⭐ 图标 + tooltip 显示原因
- 非 text 消息显示占位条
- 单学员 500+ 条消息滚动流畅（虚拟滚动验证）

##### 场景 S6 · 待分配池 + 主管批量分配

**布局**：

```
┌──────────────────────────────────────────────────────┐
│  待分配池（团队：训练营 · 共 142 人）                   │
├──────────────────────────────────────────────────────┤
│  [筛选] 期数 ▾  来源 ▾  导入批次 ▾  时间范围            │
│                                                      │
│  [批量操作] 已选 23 / 142  [分配给班主任 ▾] [立即分配] │
│                                                      │
│  ☑️  学员姓名   昵称    手机号     来源     导入时间     │
│  ☑️  张阿姨    春暖花开 138...   抖音直播  08-15 10:23 │
│  ☑️  李大爷    青松     159...   线下活动  08-15 10:23 │
│  ☐  王婶婶    宁静     186...   转介绍   08-15 10:23 │
│  ...                                                 │
└──────────────────────────────────────────────────────┘
```

**关键交互**：勾选 → 选班主任 → 提交 → 实时进度 → 完成提示。

**验收点**：
- 班主任下拉只能选当前主管下属（不能跨团队）
- 分配后该学员立即从待分配池消失
- 学员的 owner_history 多一条 `source_type='supervisor_assign'` 记录

#### 🟢 P2 优先级（可选）

##### 场景 S7 · 管理员 Dashboard

不强制做，可放到 Sprint 9。提供概览数字（活跃学员数、本周流转数、待接收流转数、本周新增、各团队分布）。

### 9.4 不做高保真的部分（用 L1 线框图带过）

| 模块 | 处理方式 |
| --- | --- |
| 员工/角色/权限管理 | Element Plus 模板截图标注即可 |
| 团队管理 | 表格 + 表单，1 张线框图 |
| 订单/商机 CRUD | 表格 + 表单，1 张线框图 |
| 操作日志查询 | 表格 + 筛选，1 张线框图 |
| 个人中心、修改密码 | 完全不画 |

**判断原则**：凡是市面上 SaaS 后台都长一个样的，不画；凡是本项目独有的、有自定义业务逻辑的，必画 L4。

### 9.5 工具选型

**最终决定：用 Vue 3 + Element Plus + Mock.js 做"代码原型"，不使用 Figma / MasterGo。**

**理由**：

| 维度 | 代码原型 | 设计稿原型 |
| --- | --- | --- |
| 与最终技术栈的关系 | 完全一致，可复用 | 需重新实现 |
| AI 协同效率 | Claude Code 写 Vue 比画 Figma 快 5 倍 | AI 生成 Figma 设计稿能力弱 |
| 业务方体验 | 可点点点、有真实交互 | 需要手把手讲解 |
| 后续生命周期 | 演进为正式前端骨架 | 完成验收即丢弃 |
| 投入 | +30% | 基准 |
| 产出物有效期 | 长 10 倍 | 短 |

**唯一例外**：如果出现"业务方非要看高保真视觉稿"的诉求，再补 1-2 张关键页面的 Figma 稿即可。

### 9.6 原型与文档、代码的同步纪律（**重要**）

```
┌──────────────────────────────────────────────────────┐
│  三同步规则（任何一方变化，必须同步另两方）             │
│                                                      │
│  原型 ←→ 文档 ←→ 代码                                 │
│                                                      │
│  优先级：原型 > 文档 > 代码                           │
│  顺序：先改原型 → 再改 DEVELOPMENT.md → 再改代码       │
└──────────────────────────────────────────────────────┘
```

**纪律条款**：

1. **原型评审通过后冻结一次**，记录在 `docs/prototype-changelog.md` 形成 v1.0 基线
2. **后续 Sprint 中如果发现原型有问题**，必须经历"改原型 → 改文档 → 改代码"完整流程
3. **任何 PR 涉及 UI/数据流变化的，必须附"原型截图"作为评审证据**
4. **每个 Sprint 启动前 30 分钟"原型 + 文档对齐会"**，由开发负责人主持
5. **业务方反馈记录在 `docs/prototype-feedback.md`**，每条反馈必须有"是否采纳 / 影响范围 / 是否更新文档"三个字段

### 9.7 原型阶段交付物清单

完成 Sprint -1 时，必须交付：

- [ ] `calligraphy-prototype/` 项目可独立运行（`pnpm install && pnpm dev`）
- [ ] 7 个核心场景全部可点击演示
- [ ] `docs/prototype-feedback.md` v1.0（业务方反馈基线）
- [ ] `docs/prototype-changelog.md` v1.0
- [ ] `DEVELOPMENT.md` 已根据原型反馈更新（修订标注 V1.2）
- [ ] 共享类型定义 `prototype/src/shared/types/` 与 `frontend/src/types/` 字段一致

---

## 第十章 · Sprint 任务分解（V1.1 修订）

### 10.0 总体节奏

```
┌──────────────────────────────────────────────────────┐
│ 阶段 0：原型阶段（5-7 天）                             │
│   Sprint -1: 原型对齐 → 业务方验收 → 文档更新           │
├──────────────────────────────────────────────────────┤
│ 阶段 1：基础建设（2 天）                               │
│   Sprint 0: 项目初始化（复用原型代码）                 │
├──────────────────────────────────────────────────────┤
│ 阶段 2：核心开发（约 23 天）                          │
│   Sprint 1-9: 按模块迭代                             │
├──────────────────────────────────────────────────────┤
│ 阶段 3：上线（1 天）                                  │
│   Sprint 10: 部署                                    │
└──────────────────────────────────────────────────────┘
合计：约 31-33 个工作日
```

---

### Sprint -1 · 原型对齐（5-7 天）【**新增**】

#### 任务清单

##### Day 1：流程梳理与场景清单确认（不写代码）

- [ ] -1.1 召开原型 Kickoff（开发负责人 + 业务方 + 关键班主任 1-2 名）
- [ ] -1.2 串讲第一章 + 第五章 + 第六章核心规则
- [ ] -1.3 在白板/纸上画出三角色全流程动线
- [ ] -1.4 输出 `docs/prototype-spec.md`：本次原型要做哪些场景，每个场景要表达什么
- [ ] -1.5 确认 7 个核心场景清单，业务方签字
- [ ] -1.6 输出 Mock 数据规格（关键学员、员工、流转、聊天的 ID 与字段）

##### Day 2：原型项目初始化 + 公共组件

- [ ] -1.7 初始化 `calligraphy-prototype` 项目（Vite + Vue3 + ElementPlus + Pinia + Mock.js）
- [ ] -1.8 搭建路由：`/prototype/s1` 到 `/prototype/s7`
- [ ] -1.9 搭建左侧场景导航 + 顶部"切换当前角色"全局开关
- [ ] -1.10 实现 Mock.js 拦截器，模拟登录、获取当前员工、权限码
- [ ] -1.11 准备 6 名假员工（admin / sup_tc / sup_cc / teacher_a / teacher_b / teacher_c）
- [ ] -1.12 准备 5 名假学员（zhang_ayi / li_dage / wang_shenshen / liu_ayi / chen_ayi）
- [ ] -1.13 提取共享 types（学员、员工、流转、聊天、操作日志）

##### Day 3-4：实现 P0 三个核心场景

- [ ] -1.14 **S1 三角色视图差异**（1 天）
  - 学员详情页 7 Tab 静态实现
  - 顶部角色切换按钮，整页响应
  - 三角色提示条 + 字段差异化裁剪
- [ ] -1.15 **S2 流转全流程**（1 天）
  - 时间轴步进器（T0-T3）
  - 每步左中右三角色面板 + 数据变化面板
  - 数据变化面板字段必须与第四章一致
- [ ] -1.16 **S3 历史承接人有限只读**（0.5-1 天）
  - 左右对比布局
  - 顶部黄条 + 各 Tab 的差异化裁剪
  - 联系方式脱敏

##### Day 5：实现 P1 三个场景

- [ ] -1.17 **S4 学员导入五屏**（0.5 天）
- [ ] -1.18 **S5 ChatViewer**（0.5-1 天，可适当简化虚拟滚动）
- [ ] -1.19 **S6 待分配池**（0.5 天）

##### Day 6：业务方原型评审

- [ ] -1.20 业务方在线/线下评审 1.5 小时
- [ ] -1.21 实时记录反馈到 `docs/prototype-feedback.md`
- [ ] -1.22 反馈分类：必改 / 建议改 / 二期 / 拒绝
- [ ] -1.23 当场决策每条反馈

##### Day 7：修正 + 文档同步

- [ ] -1.24 实现"必改"项
- [ ] -1.25 更新 `DEVELOPMENT.md`（标注修订版本 V1.2）
- [ ] -1.26 输出 `docs/prototype-changelog.md` v1.0
- [ ] -1.27 业务方二次确认（≤ 30 分钟）

#### Claude Code 推荐提示词

```
请根据 DEVELOPMENT.md 第九章实现 Sprint -1 全部任务。要求：

【范围】
1. 在项目根目录创建 calligraphy-prototype/ 子工程，独立运行（pnpm dev）
2. 实现 7 个核心场景（S1-S7），其中 S1/S2/S3 必须达到 L4 级（带数据流模拟）
3. S4/S5/S6 达到 L4 但可适当简化
4. S7 可作为占位页

【技术栈】
- Vite + Vue 3 (Composition API + <script setup lang="ts">)
- Element Plus 2.5+
- Pinia + Mock.js
- 不引入后端，所有数据走 Mock.js 拦截器

【强制要求】
- 字段命名必须与 DEVELOPMENT.md 第四章 100% 一致
- 6 名假员工、5 名假学员的数据放在 mock/_scenarios.ts 集中维护
- 共享 types 放 src/shared/types/，后续正式前端复用
- 顶部全局"切换当前角色"按钮，切换后整站权限码、菜单、视图实时变化
- 所有"按钮级权限"用 v-perm 指令实现（哪怕原型阶段也要养成习惯）

【交付物】
- 可运行的 prototype 项目
- docs/prototype-spec.md（场景清单）
- 所有 Mock 数据规格清晰、可追溯

【先做哪些】
1. 初始化项目 + 路由 + Mock 基础
2. 6 假员工 + 5 假学员的 Mock 数据
3. 顶部角色切换组件
4. S1 三角色视图（最优先做完）
5. S3 有限只读视图（次优先）
6. S2 流转全流程
7. S4-S6
8. 最后做 S7 占位

请按以上顺序逐步实现，每完成一个场景就输出阶段性报告。
```

---

### Sprint 0 · 项目初始化（2 天）【V1.1 修订】

> **修订要点**：复用 `calligraphy-prototype` 的代码结构、共享类型、Mock 接口契约，避免从零开始。

#### 任务清单

- [ ] 0.1 后端 Maven + 多环境 application.yml
- [ ] 0.2 通用模块：R<T>、BaseEntity、BusinessException、GlobalExceptionHandler、CorsConfig、MybatisPlusConfig
- [ ] 0.3 Sa-Token 集成
- [ ] 0.4 Knife4j
- [ ] 0.5 自定义注解骨架 + 三个 AOP 切面
- [ ] 0.6 **从 prototype 拷贝代码到 frontend**：路由、布局、shared/types、components 骨架、stores 骨架、Mock 接口契约转 axios 实际请求骨架
- [ ] 0.7 前端登录页、布局、v-perm、useEmployeeStore（基于 prototype 升级）
- [ ] 0.8 docker-compose（mysql + redis）
- [ ] 0.9 V1__init.sql：完整建表 DDL（**字段命名必须与 prototype Mock 数据 100% 一致**）
- [ ] 0.10 V2__seed.sql：admin / 3 团队 / 7 角色 / 全部权限点 / 角色-权限默认绑定 / 6 标签

#### Claude Code 推荐提示词

```
请按 DEVELOPMENT.md 第二、三、四章 + 第九章原型成果初始化项目，完成 Sprint 0 全部任务。

【关键约束】
1. 前端不要从零写，从 calligraphy-prototype/ 拷贝以下到 calligraphy-frontend/：
   - src/shared/types/ → src/types/
   - src/components/（公共组件）
   - src/layouts/、src/router/、src/stores/ 的骨架
   - vite.config.ts、tsconfig.json、package.json 依赖
2. 把 prototype 中的 Mock 接口契约转为 src/api/ 中的真实 axios 请求函数
3. 后端 V1__init.sql 字段命名必须与 prototype 中的 Mock 数据 100% 一致
4. V2__seed.sql 必须能让 admin 登录后看到所有菜单
5. 启动 docker-compose 并跑通 /auth/login，前端能用 admin 账号登录

【自检】
- prototype 中已有的页面在 frontend 中能继续访问（虽然此时后端尚未实现业务接口）
- 三角色切换功能从 prototype 平移到 frontend（通过 mock 兜底）
- DDL 中表字段命名符合第四章
```

---

### Sprint 1 · 员工认证与权限基础（3 天）

#### 任务清单

- [ ] 1.1 sys_employee CRUD + 禁用/重置密码
- [ ] 1.2 sys_role CRUD + 内置角色不可删
- [ ] 1.3 权限点树
- [ ] 1.4 角色权限分配（事务 + 日志）
- [ ] 1.5 登录、登出、/auth/me（菜单 + 权限码 + 数据范围）
- [ ] 1.6 完善 @RequiresPerm AOP 真实校验
- [ ] 1.7 @DataScope 拦截器骨架
- [ ] 1.8 完善 @OperationLog 异步写入
- [ ] 1.9 StudentPermissionChecker 雏形（admin/owner/supervisor 三规则）
- [ ] 1.10 前端：登录、员工管理、角色管理、权限分配、修改密码、个人中心

#### Claude Code 推荐提示词

```
请按第 5 章与 6.1 节实现 Sprint 1 全部任务。要求：
- @RequiresPerm 未通过抛 BusinessException(code=4030)
- @OperationLog 异步写入
- 前端 v-perm 做按钮级隐藏（与 prototype 保持一致）
- 跑通：admin 登录 → 创建班主任 → 分配权限 → 班主任登录看到对应菜单
- 注意：前端 UI 风格、组件、布局必须与 prototype 一致；只是把 mock 替换为真实接口
```

---

### Sprint 2 · 组织模块（2 天）

#### 任务清单

- [ ] 2.1 org_team CRUD
- [ ] 2.2 员工分配团队
- [ ] 2.3 员工分配主管（事务：关闭旧 + 历史 + 新 + 同步学员 supervisor）
- [ ] 2.4 主管下属查询、关系历史
- [ ] 2.5 数据授权 CRUD
- [ ] 2.6 前端：团队、主管成员关系（树形）、关系历史时间线、数据授权页

#### Claude Code 推荐提示词

```
请按 6.2 节实现组织模块。重点：
- 主管变更必须事务化，包括同步 stu_student.current_supervisor_id
- 历史表 ended_at 准确写入
- 前端用树形展示"团队 → 主管 → 班主任"
- 复用 prototype 中的角色切换演示思路：调整完主管关系后，对应班主任的视图要立即变化
```

---

### Sprint 3 · 学员档案（3 天）

#### 任务清单

- [ ] 3.1 stu_student CRUD（列表 @DataScope，详情 + 编辑 StudentPermissionChecker）
- [ ] 3.2 服务记录 CRUD
- [ ] 3.3 标签字典 + 学员打标签
- [ ] 3.4 owner-history、stage-history 查询
- [ ] 3.5 完善 @DataScope 拦截器
- [ ] 3.6 完善 StudentPermissionChecker（含历史承接人有限只读）
- [ ] 3.7 前端：列表、详情 7 Tab（**对照 prototype S1**）
- [ ] 3.8 历史承接人只读视图（**对照 prototype S3**）

#### Claude Code 推荐提示词

```
请按 6.3 与 5.5 实现学员档案。要求：
- 列表 SQL 由 @DataScope 拦截器自动加 WHERE，禁止业务代码拼条件
- 详情接口必须先调用 StudentPermissionChecker.assertCanView，返回访问级别
- 前端学员详情页必须 1:1 对照 prototype S1 的视觉与字段裁剪
- 历史承接人视图必须 1:1 对照 prototype S3
- 跑通：班主任 A 看不到 B 的学员；主管能看下属学员；流转出去后 A 仍以"只读"看到
```

---

### Sprint 4 · 学员导入与初次绑定（3 天）

#### 任务清单

- [ ] 4.1 Excel 模板下载
- [ ] 4.2 上传 + 异步解析（EasyExcel）
- [ ] 4.3 绑定优先级算法（6.4.3）
- [ ] 4.4 重复学员三场景（6.4.4）
- [ ] 4.5 导入成功事务（6.4.5）
- [ ] 4.6 待分配池查询 + 主管批量分配（6.4.6）
- [ ] 4.7 批次列表、详情、错误明细下载
- [ ] 4.8 前端：导入页、批次列表、进度页、错误明细页、待分配池页（**对照 prototype S4 + S6**）

#### Claude Code 推荐提示词

```
请严格按 6.4 实现，UI 1:1 对照 prototype S4 + S6。务必：
- 3 个绑定优先级（行内 owner → 批次默认 → 待分配池）顺序不能错
- 重复学员"已在他人手中"与"已进入后续阶段"绝不静默改 owner，必须进 stu_import_error
- 每行成功后事务内完成 stu_student + owner_history + stage_history + log_operation
- 上传后立即返回 batchId，解析异步进行
- 前端结果对比页的"五个分类"必须与 prototype S4 完全一致
```

---

### Sprint 5 · 学员流转（4 天）

#### 任务清单

- [ ] 5.1 流转单 CRUD（草稿）
- [ ] 5.2 提交 draft → pending
- [ ] 5.3 接收（**核心事务，按 6.5.2**）
- [ ] 5.4 退回 / 取消
- [ ] 5.5 主管二次分配
- [ ] 5.6 管理员强制调整
- [ ] 5.7 状态机校验切面
- [ ] 5.8 我的待接收 / 我发起的
- [ ] 5.9 学员详情 Tab 4 流转时间线
- [ ] 5.10 前端：流转表单（六大块）、待接收页、详情页（**对照 prototype S2**）

#### Claude Code 推荐提示词

```
请实现 Sprint 5 全部任务。重点验证：
- 接收流转事务覆盖 6.5.2 所有步骤，任何一步失败必须全回滚
- 接收成功后原负责人立即变成"有限只读"（不需重登录、不清缓存）
- 写一个集成测试：A 流转给 B → B 接收 → A 看不到 B 的新服务记录但能看自己旧的
- 前端必须能复现 prototype S2 的"流转前后三角色对比"效果（这是验收核心）
- 重新跑 prototype S2 的步进器场景，确保全流程在真实系统中也能演示
```

---

### Sprint 6 · 聊天记录导入与查看（4 天）

#### 任务清单

- [ ] 6.1 Excel 模板
- [ ] 6.2 上传 + 异步解析（EasyExcel 流式）
- [ ] 6.3 学员匹配、员工匹配
- [ ] 6.4 双重去重（external_message_id + content_hash）
- [ ] 6.5 批量入库（每 1000 条一事务）
- [ ] 6.6 错误明细
- [ ] 6.7 聊天查询接口（分组、时间、关键词、仅重点、按批次）
- [ ] 6.8 标记/取消重点
- [ ] 6.9 **前端 ChatViewer 升级**（自 prototype S5 演进，加入虚拟滚动）
- [ ] 6.10 学员详情 Tab 3 集成
- [ ] 6.11 前端聊天导入页

#### Claude Code 推荐提示词

```
请实现 Sprint 6。技术要点：
- EasyExcel 必须 ReadListener 流式，不能 readAll
- content_hash 字段顺序严格按 6.6.2，否则去重失效
- ngram 全文索引：ALTER TABLE chat_message ADD FULLTEXT INDEX ft_text_content(text_content) WITH PARSER ngram
- ChatViewer 视觉与交互 1:1 对照 prototype S5，但要把虚拟滚动从"模拟"升级为真实（vue-virtual-scroller）
- 单学员 > 500 条启用虚拟滚动
- 非 text 类型渲染"暂不支持的消息类型"占位条
```

---

### Sprint 7 · 订单 / 商机（1 天）

#### 任务清单

- [ ] 7.1 订单 CRUD + 同步学员 deal_status
- [ ] 7.2 商机 CRUD
- [ ] 7.3 学员详情 Tab 5 / Tab 6
- [ ] 7.4 流转单关联订单 UI

---

### Sprint 8 · 操作日志与审计（1 天）

#### 任务清单

- [ ] 8.1 完善 @OperationLog 的 diff 序列化（白/黑名单字段）
- [ ] 8.2 全部业务接口补齐 @OperationLog（参考 6.7.2）
- [ ] 8.3 日志查询页（管理员 / 主管 / 自己）
- [ ] 8.4 学员详情 Tab 7
- [ ] 8.5 登录日志查询

#### Claude Code 推荐提示词

```
按 6.7 完善：
- diff 屏蔽 password / token
- before/after 超 64KB 截断标记
- 日志查询页支持按 operator / target_type / target_id / action / 时间 / 关键词 / 是否成功
- 学员详情 Tab 7 调用 /log/operation/by-student/{id}
```

---

### Sprint 9 · 测试 / 修复 / 文档（3 天）

#### 任务清单

- [x] 9.1 关键场景集成测试：
  - 管理员全流程
  - 班主任 A 不能看 B 的学员
  - 主管能看下属学员
  - 流转接收后权限变化
  - 历史承接人有限只读
  - 重复学员三场景
  - 聊天去重
- [x] 9.2 性能：聊天导入 10 万条 < 5 分钟，单学员聊天查询 < 500ms
- [x] 9.3 README 与运维手册
- [ ] 9.4 操作手册（管理员 / 主管 / 班主任）
- [x] 9.5 **回归原型 7 个场景**：在真实系统中能完整复现所有原型展示效果
- [x] 9.6 实现 Dashboard（**对照 prototype S7**）

---

### Sprint 10 · 部署上线（1 天）

#### 任务清单

- [ ] 10.1 生产 docker-compose
- [ ] 10.2 nginx 反代 + HTTPS
- [ ] 10.3 数据库初始化与默认账号
- [ ] 10.4 备份脚本（mysqldump cron）
- [ ] 10.5 验收演练（**用 prototype 7 场景作为演练剧本**）

---

## 第十一章 · 验收标准（V1.1 修订）

> **核心修改**：所有 UI / 数据流相关验收，从"对照文档"升级为"对照原型 + 文档"。

### 11.1 原型阶段验收（Sprint -1 末）

1. 7 个核心场景全部可点击演示
2. 三角色切换实时生效
3. 业务方反馈记录完整、决策完整
4. `DEVELOPMENT.md` 已根据反馈更新
5. 共享类型定义稳定，可被正式前端复用

### 11.2 权限验收

1. 管理员可查看和操作全部数据
2. 管理员可创建/修改/删除（非内置）角色
3. 管理员可配置角色权限
4. 训练营主管 A 只看到自己下属班主任的学员
5. 训练营主管 A 看不到主管 B 下属学员
6. 班主任只能看到自己当前/历史承接/被授权的学员
7. 班主任不能修改已经流转出去的学员（编辑按钮消失，接口 403）
8. 新承接人接收后**无需重登录**就能看完整历史
9. 权限不足必须返回 403，不能仅靠前端隐藏
10. **三角色视图差异必须 1:1 对照 prototype S1**

### 11.3 组织验收

1. 员工可分配团队
2. 员工可分配直接主管
3. 主管可管多个班主任
4. 同团队可有多个主管
5. 调整主管后历史关系可追溯
6. 员工禁用后不能登录，但历史保留
7. 禁用员工时若名下有当前学员，提示先做强制流转

### 11.4 学员档案验收

1. 可新增/编辑学员
2. 可设置阶段/团队/负责人/主管
3. 可查看 7 Tab 详情页（**对照 prototype S1**）
4. 可查看负责人历史 / 阶段历史
5. 可打标签（手动 + 自动🤖标识）
6. 修改信息必产生日志
7. 历史承接人详情页明显标"只读视图"（**对照 prototype S3**）
8. **学员成长概览卡片展示正确**（V1.2 新增）
9. **生命周期时间轴展示阶段变更/成交/流转事件**（V1.2 新增）
10. **用户状态可选择和筛选**（V1.2 新增）
11. **基础信息扩展字段可填写和展示**（V1.2 新增）
12. **成交信息独立表格卡片展示**（V1.2 新增）
13. **学习数据2项自动计算正确，4项预留显示"暂无数据"**（V1.2 新增）
14. **会员活跃和认可度 / 消费能力 / 赠送产品可填写和展示**（V1.2 新增）
15. **标签按4大类分组展示，自动标签有🤖标识**（V1.2 新增）
16. **学员列表新增"用户状态"筛选列**（V1.2 新增）

### 11.5 学员导入与初次绑定验收

1. 可下载模板
2. 导入页可选默认负责人
3. Excel 行内负责人优先于批次默认
4. 都没填 → 进待分配池
5. 主管可批量分配
6. 重复学员三场景符合 6.4.4
7. 每个成功学员有 owner_history + stage_history + 日志
8. 错误行可下载明细 Excel
9. **导入结果页五分类与 prototype S4 一致**

### 11.6 学员流转验收

1. 当前负责人可发起流转
2. 可流转给团队成员或主管
3. 流转单含阶段总结 / 风险 / 下一步（V1.2 含结构化选项：核心顾虑/性格/状态）
4. 可接收 / 退回（必填原因）
5. 接收后当前负责人自动变化
6. 接收后可看完整历史
7. 原负责人转为历史承接人
8. 每次状态变化有日志
9. 详情可看完整流转时间线
10. 主管接收后可再分配
11. 管理员可强制调整
12. **流转前后三角色视图变化必须 1:1 对照 prototype S2**

### 11.7 聊天记录验收

1. 可下载模板
2. 可上传聊天记录
3. 可关联学员
4. 可识别员工 / 发送人类型
5. 可按员工/会话分组（**对照 prototype S5**）
6. 可时间筛选 / 关键词搜索 / 标重点 / 看批次
7. 重复消息不重复导入（双重保险）
8. 失败行能看原因
9. 非文字类型显示"暂不支持"
10. 单学员 > 500 条虚拟滚动不卡顿

### 11.8 操作日志验收

1. 6.7.2 列出的所有动作必有日志
2. 修改类含 before/after JSON
3. 含操作人 / 对象 / 动作 / 时间 / IP / UA / 是否成功
4. 普通员工不能删除日志
5. 学员详情 Tab 7 可查相关日志

### 11.9 自动标签验收（V1.2 新增）

1. 定时任务每日凌晨执行规则检查
2. "三天未互动"规则：3天无 chat_message 和 service_record 的学员自动打标签
3. "长期潜水"规则：30天（可配置）无互动的学员自动打标签
4. 自动标签有 🤖 标识，与手动标签区分
5. 互动恢复后自动标签可被移除（下一轮扫描）
6. 未启用规则不执行，但规则管理页可查看

### 11.10 生命周期时间轴验收（V1.2 新增）

1. 阶段变更时自动生成事件
2. 成交时自动生成事件
3. 流转接收时自动生成事件
4. 导入成功时自动生成事件
5. 时间轴按时间倒序渲染，完成/当前/待发生状态区分
6. 点击事件可跳转关联详情

### 11.11 最终验收（上线前）

**用 prototype 7 个场景作为最终演练剧本**：

1. 业务方按 prototype S1-S7 的顺序在真实系统中操作
2. 每个场景的实际效果与原型对照
3. 任何不一致都必须在 Sprint 10 之前修复或备案

---

## 第十二章 · 部署与运维

### 12.1 docker-compose 生产示例

```yaml
version: "3.8"
services:
  mysql:
    image: mysql:8.0
    restart: always
    command: --default-authentication-plugin=caching_sha2_password
             --character-set-server=utf8mb4
             --collation-server=utf8mb4_0900_ai_ci
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_DATABASE: calligraphy
    ports: ["3306:3306"]
    volumes:
      - ./data/mysql:/var/lib/mysql
      - ./db/init:/docker-entrypoint-initdb.d
  redis:
    image: redis:7-alpine
    restart: always
    command: ["redis-server", "--requirepass", "${REDIS_PASSWORD}"]
    ports: ["6379:6379"]
    volumes: ["./data/redis:/data"]
  backend:
    build: ./calligraphy-backend
    restart: always
    depends_on: [mysql, redis]
    environment:
      SPRING_PROFILES_ACTIVE: prod
      SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/calligraphy?useSSL=false&serverTimezone=Asia/Shanghai
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      SPRING_REDIS_HOST: redis
      SPRING_REDIS_PASSWORD: ${REDIS_PASSWORD}
    volumes:
      - ./uploads:/app/uploads
  frontend:
    build: ./calligraphy-frontend
    restart: always
    ports: ["80:80"]
    depends_on: [backend]
```

### 12.2 文件存储抽象

接口：`upload(file) → url`、`download(url)`、`delete(url)`、`thumbnail(url)`

实现：
- `LocalFileStorage`（默认，挂 `./uploads`）
- `OssFileStorage`（阿里云 OSS / 腾讯 COS / MinIO，配置切换）

### 12.3 备份策略

- 每日 02:00 mysqldump 全量
- 保留 30 天
- 聊天表单独导出

### 12.4 监控

- Spring Boot Actuator + `/actuator/health`
- 日志按天滚动

---

## 第十三章 · 附录

### 13.1 学员导入 Excel 模板（首行示例）

```
学员姓名 | 微信昵称 | 手机号 | 微信号 | 企微客户ID | 城市 | 年龄段 | 来源渠道 | 训练营期数 | 负责人账号 | 标签 | 备注
张阿姨   | 春暖花开 | 138... |        |             | 北京 | 56-60 | 抖音直播 | 2026年6月第1期 | teacher_a | 直播下粉;强意向 |
```

### 13.2 聊天记录 Excel 模板（首行示例）

```
学员姓名 | 学员微信昵称 | 学员手机号 | 企微客户ID | 员工姓名 | 员工账号 | 发送人类型 | 发送人名称 | 消息时间 | 消息类型 | 消息文本内容 | 原始消息内容 | 原始消息ID | 会话ID | 备注
张阿姨   | 春暖花开    | 138...    |           | 王老师   | teacher_a | employee   | 王老师     | 2026-06-08 14:30:12 | text | 您好...     |              |             |        |
```

### 13.3 错误码段位

| 段位 | 含义 | 示例 |
| --- | --- | --- |
| 0 | 成功 | |
| 1xxx | 参数 / 校验 | 1001 缺失，1002 格式错 |
| 2xxx | 业务规则 | 2001 学员已存在 |
| 3xxx | 状态机 | 3001 流转单状态非 pending |
| 4xxx | 权限 | 4030 无功能权限，4031 无数据权限，4032 无关系权限 |
| 5xxx | 服务器 | 5000 内部错误 |
| 6xxx | 第三方 / 文件 | 6001 文件解析失败 |

### 13.4 V2__seed.sql 必含

| 项目 | 内容 |
| --- | --- |
| 默认管理员 | admin / admin@2026（BCrypt） |
| 默认团队 | 训练营 / 陪伴营 / 会员服务 |
| 默认角色 | 管理员、训练营主管/班主任、陪伴营主管/班主任、会员服务团队主管/班主任 |
| 权限点 | 5.2 节全部 |
| 角色权限 | 5.4 矩阵 |
| 默认标签 | 直播下粉、强意向、价格敏感、家人反对、转介绍倾向、线下活动兴趣 |

### 13.5 原型 Mock 数据规格（参考）

```
假员工：
  admin             id=1   role=管理员
  sup_tc            id=2   role=训练营主管
  sup_cc            id=3   role=陪伴营主管
  teacher_a         id=11  role=训练营班主任    supervisor=2
  teacher_b         id=12  role=训练营班主任    supervisor=2
  teacher_c         id=13  role=陪伴营班主任    supervisor=3

假学员：
  zhang_ayi         id=1001  当前归属=teacher_a   当前阶段=训练营
  li_dage           id=1002  当前归属=teacher_a   当前阶段=训练营
  wang_shenshen     id=1003  当前归属=teacher_b   当前阶段=训练营
  liu_ayi           id=1004  当前归属=teacher_c   当前阶段=陪伴营
                              历史归属=teacher_a（已流转）
  chen_ayi          id=1005  当前归属=NULL（待分配池）
                              当前团队=训练营

流转单：
  T-001  zhang_ayi: teacher_a → teacher_b（同团队，pending）
  T-002  liu_ayi: teacher_a → teacher_c（跨团队，accepted）
  T-003  zhang_ayi: teacher_a → teacher_b（被退回）
```

---

## 第十四章 · 一期目标本质

第一期不是"做一个 CRM"，而是**用最少的功能撑起一条不可中断的人-学员协作链**。

成功标志只有一句话：

> 任何一个学员，在任何一个时间点，**当前归属、历史归属、谁能看、谁能改、为什么变成了现在这样**——都能在系统里被一句话查清楚，且全程留痕。

只要这句话成立，第一期就赢了。其他功能（自动分配、AI 摘要、企微 API、教务、BI ……）都可建立在此基线之上从容扩展。

而 V1.1 引入的"原型先行"方法论，本质上是把"最容易翻车的那部分"——**对'数据流变化'的语义对齐**——前移到开发之前用最低成本解决。这不是流程上的繁琐，而是把成本从"开发完返工"压缩到"开发前对齐"，是真正的**省时间**。

---

**文档版本**：V1.2
**版本历史**：
- V1.0：初始版本
- V1.1：新增原型先行阶段（Sprint -1）、原型设计规范（第九章）、三同步纪律
- V1.2：基于业务方修改意见同步数据模型与业务设计。新增：用户状态(10种)、学员成长概览、生命周期时间轴、学习数据(2自动+4预留)、会员活跃和认可度、消费能力初级判断、赠送产品/权益、自动标签框架(2规则启用)、结构化流转选项、基础信息扩展字段。明确V1边界决策（1.5节）

**适用对象**：Claude Code 协同开发
**最后更新**：2026-05-19
**配套文件**：`README.md` / `CLAUDE.md`
**修订基线**：V1.2 为当前开发基线，Sprint 0 启动后按三同步纪律维护
# 中老年硬笔书法学员档案系统

> 面向中老年硬笔书法私域转化链路的"学员全生命周期档案与交接系统"。
> 不是 CRM、不是教务系统，而是一套围绕"学员当前归谁、历史归谁、谁能看、谁能改、流转怎么发生、聊天历史怎么沉淀"的协作骨架。

[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen)]()
[![Vue](https://img.shields.io/badge/Vue-3.4-blue)]()
[![JDK](https://img.shields.io/badge/JDK-17-orange)]()
[![License](https://img.shields.io/badge/License-Internal-lightgrey)]()

---

## 一期核心价值

系统第一期只解决五件事：

1. **谁能看谁的学员**——边界清楚
2. **学员现在归谁负责**——单一事实来源
3. **学员流转给谁、为何流转、谁接收了**——可追溯
4. **新承接人能不能完整了解历史**——交接不断档
5. **所有关键动作是否可追溯**——不可抵赖

成功标志只有一句话：

> 任何一个学员，在任何一个时间点，**当前归属、历史归属、谁能看、谁能改、为什么变成了现在这样**——都能在系统里被一句话查清楚，且全程留痕。

---

## 一期闭环

```
学员进入系统（导入/新增）
    → 分配负责人（按批次/按行/进入待分配池）
    → 跟进记录沉淀（服务记录 + 聊天导入）
    → 成交或未成交
    → 发起流转（同团队 / 跨团队 / 主管分配）
    → 接收人承接（接收 / 退回 / 取消）
    → 权限自动变化
    → 操作全程留痕
```

---

## 技术栈

### 后端

| 组件 | 版本 | 用途 |
| --- | --- | --- |
| JDK | 17 (LTS) | 运行时 |
| Spring Boot | 3.2.x | 主框架 |
| MyBatis-Plus | 3.5.5+ | ORM |
| Sa-Token | 1.37.0+ | 鉴权 |
| MySQL | 8.0 | 主库（utf8mb4） |
| Redis | 7.x | 会话 / 缓存 |
| EasyExcel | 4.0.x | Excel 流式读写 |
| MapStruct | 1.5.x | DTO ↔ Entity 转换 |
| Knife4j | 4.4.x | API 文档 |

### 前端

| 组件 | 版本 |
| --- | --- |
| Vue | 3.4+ |
| TypeScript | 5.x |
| Vite | 5.x |
| Element Plus | 2.5+ |
| Pinia | 2.x |
| Axios | 1.x |

---

## 项目结构

```
calligraphy/
├── calligraphy-backend/         # 后端
│   ├── src/main/java/com/calligraphy/
│   │   ├── common/              # 通用：注解、AOP、基类、配置、异常、工具
│   │   ├── modules/             # 业务模块
│   │   │   ├── auth/            # 登录鉴权
│   │   │   ├── system/          # 员工/角色/权限
│   │   │   ├── org/             # 团队/主管成员关系/数据授权
│   │   │   ├── student/         # 学员主档/服务记录/标签/流转/聊天/导入
│   │   │   ├── order/           # 订单
│   │   │   ├── opportunity/     # 商机
│   │   │   ├── dashboard/       # 工作台统计
│   │   │   └── log/             # 操作日志/登录日志
│   │   └── security/            # 权限核心：StudentPermissionChecker / DataScopeHandler
│   └── src/main/resources/
│       ├── application.yml
│       ├── mapper/              # MyBatis XML
│       ├── db/migration/        # SQL 迁移脚本
│       └── templates/           # Excel 模板
│
├── calligraphy-frontend/        # 前端
│   └── src/
│       ├── api/                 # 按后端模块对应
│       ├── components/          # 公共组件（ChatViewer / StudentTimeline / 等）
│       ├── directives/          # v-perm 等
│       ├── layouts/             # 布局
│       ├── router/              # 静态 + 动态权限路由
│       ├── stores/              # Pinia
│       ├── views/               # 业务页面
│       └── types/               # TS 类型
│
├── docker-compose.yml           # 一键启动 MySQL + Redis + 后端 + 前端
├── .env.example                 # 环境变量样例
├── README.md                    # 本文件（项目入口）
├── CLAUDE.md                    # Claude Code 协同开发规范
└── DEVELOPMENT.md               # 完整开发文档
```

---

## 快速开始

### 前置环境

- JDK 17+
- Maven 3.9+
- Node.js 18+ / pnpm 8+
- Docker & Docker Compose
- MySQL 8.0、Redis 7.x（可由 docker-compose 提供）

### 1. 克隆项目并准备环境变量

```bash
git clone <repo-url> calligraphy
cd calligraphy
cp .env.example .env   # 修改其中的密码
```

### 2. 启动数据库与 Redis

```bash
docker compose up -d mysql redis
```

首次启动会自动执行 `src/main/resources/db/migration/V1__init.sql` 与 `V2__seed.sql`，
完成建表与种子数据写入。

### 3. 启动后端

```bash
cd calligraphy-backend
mvn clean install
mvn spring-boot:run
```

服务启动后：
- 基础接口：`http://localhost:8080/api/v1`
- API 文档：`http://localhost:8080/doc.html`
- 健康检查：`http://localhost:8080/actuator/health`

### 4. 启动前端

```bash
cd calligraphy-frontend
pnpm install
pnpm dev
```

访问 `http://localhost:5173`。

### 5. 默认账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | `admin` | `admin@2026` |

> ⚠️ 上线前**必须**修改默认密码。

---

## 默认数据

种子脚本会创建：

- **3 个团队**：训练营 / 陪伴营 / 会员服务
- **7 个角色**：管理员、训练营主管/班主任、陪伴营主管/班主任、会员服务团队主管/班主任
- **完整权限点**：参见 `DEVELOPMENT.md` 第 5.2 节
- **6 个种子标签**：直播下粉、强意向、价格敏感、家人反对、转介绍倾向、线下活动兴趣

---

## 开发流程

本项目按 Sprint 节奏开发，共 **10 个 Sprint**，单人约 25 个工作日，中型团队约 12-15 个工作日。

| Sprint | 主题 | 估时 |
| --- | --- | --- |
| Sprint 0 | 项目初始化 | 2 天 |
| Sprint 1 | 员工认证与权限基础 | 3 天 |
| Sprint 2 | 组织模块（团队、主管成员关系） | 2 天 |
| Sprint 3 | 学员档案 | 3 天 |
| Sprint 4 | 学员导入与初次绑定 | 3 天 |
| Sprint 5 | 学员流转（状态机） | 4 天 |
| Sprint 6 | 聊天记录导入与查看 | 4 天 |
| Sprint 7 | 订单 / 商机 | 1 天 |
| Sprint 8 | 操作日志与审计 | 1 天 |
| Sprint 9 | Dashboard / 回归 / 文档 | 3 天 |
| Sprint 10 | 部署上线 | 1 天 |

每个 Sprint 的具体任务清单与 Claude Code 推荐提示词，详见 `DEVELOPMENT.md` 第 9 章。

---

## 文档导航

| 文档 | 用途 | 受众 |
| --- | --- | --- |
| `README.md` | 项目入口、快速启动 | 所有人 |
| `CLAUDE.md` | Claude Code 协同开发规范、红线、风格 | AI 协作时 |
| `DEVELOPMENT.md` | 完整开发文档（架构、表、API、Sprint、验收） | 开发者 |

---

## 一期明确不做

为避免功能蔓延，以下能力第一期**不做**：

- 企微 API 自动同步 / 会话存档（仅 Excel 导入）
- 自动发消息、自动拉群
- 学员端 / 小程序端
- 直播间数据自动接入、AI 销售建议、AI 摘要
- 语音 / 图片 OCR / 视频解析
- 教务、作业批改、到课统计、佣金、分销
- 复杂 BI、专属业务流程

替代承载方案：通过 **标签 / 服务记录 / 商机 / 订单 / 备注** 五要素临时承载。

---

## 部署

生产环境使用 Docker Compose 一键部署，包含 MySQL、Redis、Backend、Frontend(Nginx) 四个服务。
完整部署指南参见 `DEVELOPMENT.md` 第 11 章。

```bash
# 生产环境
cp .env.example .env.prod      # 配置生产环境密码
docker compose -f docker-compose.yml --env-file .env.prod up -d
```

---

## 路线图（一期之后）

- 企微 API 自动同步学员与会话存档
- AI 客服建议、销售话术摘要
- BI 仪表盘（团队转化漏斗、班主任效能）
- 教务模块（课程进度、作业、到课）
- 学员端小程序

---

## 许可

内部项目，未经授权不得外传。

---

**项目维护**：硬笔书法事业部 · 数字化小组
**当前版本**：v1.0 · Sprint 9 完成（Dashboard + 日志审计 + 回归验证）
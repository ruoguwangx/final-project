# Northeastern University Course Chatbot — 项目方案 (Project Proposal)

**课程**: CSYE7374 - Intro AI Agent Infrastructure
**Team**: M. K.
**Instructor**: Prof. Yusuf Ozbek
**Date**: 2026-04-15

---

## 1. 项目目标 (Goals)

构建一个基于 **Akka Actor Model + Akka HTTP** 的课程问答聊天机器人，
支持三类用户场景：

1. **Course Information Retrieval** — 查询课程描述、先修课、学分、授课教师。
2. **Schedule Inquiries** — 查询上课时间、考试时间、开课学期。
3. **FAQ Handling** — 教学政策、教材、院系常见问题。

MVP 目标：在本地 mock 数据下跑通 "浏览器 → REST API → Actor 系统 → 回答" 全链路。

---

## 2. 技术选型 (Tech Stack)

| 层次              | 选型                                   | 理由 |
|-------------------|----------------------------------------|------|
| 语言              | **Java 17**（已有 `Main.java` / iml）  | 与现有工程一致；Akka Typed Java DSL 支持良好 |
| 并发/消息模型     | **Akka Typed Actors 2.9.x**            | 课程明确要求；天然契合会话隔离与并发 |
| HTTP 层           | **Akka HTTP 10.6.x**                   | 与 Actor 系统无缝集成，RESTful 路由 DSL |
| 序列化            | **Jackson** (akka-serialization-jackson) | JSON over HTTP 标准方案 |
| 构建              | **Maven** 或 **sbt**（推荐 Maven + Java） | IntelliJ Java 模块兼容性更好 |
| 数据源(MVP)       | **内存 Map + JSON 种子文件**           | 满足 "mock database" 要求，零依赖 |
| 意图识别(MVP)     | **关键词 + 正则规则引擎**              | 低复杂度、可解释、无需模型；可后续替换为 LLM |
| 意图识别(Stretch) | **Anthropic Claude API**（可选加分项） | 体现 "AI Agent Infrastructure" 课程主题 |
| 前端              | 单页 `index.html` + `fetch()`          | 非重点，用最小 UI 验证端到端 |
| 测试              | **JUnit 5 + Akka TestKit**             | Actor 行为与 HTTP 路由均可测 |
| 日志              | SLF4J + Logback                        | Akka 默认日志栈 |

**是否使用 Scala？** 不推荐。已有 Java 工程、课程不要求 Scala，Akka Typed 的
Java DSL 足够完成所有功能。切换 Scala 会引入额外学习与构建成本。

---

## 3. 系统架构 (Architecture)

```
┌──────────────┐    HTTP/JSON    ┌─────────────────────┐
│ Browser UI   │ ──────────────▶ │  Akka HTTP Route    │
└──────────────┘                 └──────────┬──────────┘
                                            │ ask()
                                            ▼
                                ┌───────────────────────┐
                                │  UserSessionActor     │  (per-session)
                                │  - 维护对话上下文     │
                                └──┬──────────────────┬─┘
                                   │ tell             │ ask
                                   ▼                  ▼
                      ┌────────────────────┐   ┌───────────────────┐
                      │IntentRecognition   │   │  CourseDataActor  │
                      │     Actor          │   │  - in-memory cache│
                      │  - 关键词匹配      │   │  - 查询 mock data │
                      └────────┬───────────┘   └───────────────────┘
                               │ dispatch intent
                               ▼
                      ┌────────────────────┐
                      │  ResponseBuilder   │
                      │  (pure function)   │
                      └────────────────────┘
```

### 3.1 Actor 职责

- **Guardian / RootBehavior** — 启动并持有 `CourseDataActor`、`IntentRecognitionActor` 单例。
- **UserSessionActor** — 每个 `sessionId` 一个实例；超时自动 stop。负责：
  接收用户消息 → 调用 Intent → 调用 CourseData → 聚合回复。
- **IntentRecognitionActor** — 输入原始文本，输出 `Intent` 枚举
  (`COURSE_INFO` / `SCHEDULE` / `FAQ` / `UNKNOWN`) + 抽取实体（如 `CS5800`）。
- **CourseDataActor** — 持有 `Map<CourseCode, Course>`；启动时从
  `resources/courses.json` 加载；对外提供 `GetCourse`、`ListByTerm` 等消息。

### 3.2 REST API

| Method | Path                     | 说明 |
|--------|--------------------------|------|
| POST   | `/api/chat`              | `{sessionId, message}` → `{reply, intent, entities}` |
| GET    | `/api/courses/{code}`    | 直接查询课程 |
| GET    | `/api/health`            | 健康检查 |

---

## 4. 复杂度评估 (Complexity)

| 模块                    | 复杂度 | 预估工作量 | 风险 |
|-------------------------|--------|-----------|------|
| Maven + Akka 脚手架     | 低     | 0.5 天    | 依赖版本冲突（可控） |
| Actor 骨架 + 消息协议   | 中     | 1.5 天    | Typed Actor 语法学习曲线 |
| Mock 数据加载           | 低     | 0.5 天    | — |
| 关键词意图识别          | 中     | 1 天      | 规则覆盖度 |
| Akka HTTP 路由 + JSON   | 中     | 1 天      | Route DSL in Java 较啰嗦 |
| 前端最小 UI             | 低     | 0.5 天    | — |
| 测试 (Actor + Route)    | 中     | 1 天      | — |
| 文档 + 演示脚本         | 低     | 0.5 天    | — |
| **合计 (MVP)**          |        | **~6.5 天** | |
| Stretch: LLM 意图识别   | 中-高  | +1.5 天   | API 成本 / 网络依赖 |
| Stretch: 真实 NEU 数据源| 高     | +2+ 天    | 无开放 API，需爬取 |

**整体判断**: 难度 **中等**。核心复杂度在
(a) Akka Typed 的类型化消息协议，
(b) ask pattern + CompletionStage 的异步串联。
这两点一旦跑通，后续是体力活。

---

## 5. 里程碑 (Milestones)

1. **M1 — Skeleton (Day 1-2)**: pom.xml + Guardian + Hello HTTP route 能启动。
2. **M2 — Data & Intent (Day 3-4)**: `CourseDataActor` 能返回课程；规则版 Intent 能分类。
3. **M3 — End-to-End (Day 5)**: `/api/chat` 全链路打通，浏览器可问答。
4. **M4 — Tests + Polish (Day 6)**: TestKit 单测、错误处理、日志、README。
5. **M5 — Stretch (可选)**: 接入 Claude API 做意图识别 / 生成更自然的回复。

---

## 6. 需要你确认的决策 (Decisions Needed)

请在开工前回复以下几点，我会据此开始实现：

1. **语言**: 继续用 **Java**（推荐）还是切换 Scala？
2. **构建工具**: **Maven**（推荐，IntelliJ Java 模块友好）还是 sbt？
3. **意图识别**: MVP 用 **规则引擎**（推荐先做），是否要做 LLM 版 stretch？
4. **前端**: 最小 `index.html` 就够（推荐），还是要 React？
5. **数据范围**: mock 多少门课？建议 **10-15 门** CS/CSYE 真实课程即可。
6. **部署**: 本地 `java -jar` 演示就行，还是要 Docker？

---

## 7. 交付物 (Deliverables)

- 可运行的 Java + Akka 工程（`mvn exec:java` 一键启动）
- `resources/courses.json` mock 数据
- 最小 Web UI (`src/main/resources/web/index.html`)
- JUnit 测试 (Actor 行为 + HTTP 路由)
- `README.md` — 运行说明 + 架构图 + 示例对话
- 演示脚本 (3-5 个示例问答)

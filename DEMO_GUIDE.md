# Northeastern Course Chatbot — 演示攻略

> CSYE7374 · Intro AI Agent Infrastructure
> Team M. K. · Instructor: Prof. Yusuf Ozbek

---

## 0. 演示前 60 秒（准备）

```bash
cd /Users/wangruogu/IdeaProjectss/final
mvn -DskipTests package         # 确保是最新 jar
```

- 确认产物存在：`target/course-chatbot-0.1.0-SNAPSHOT.jar`
- 关掉其它占用 8080 端口的进程：`lsof -ti:8080 | xargs kill -9`
- 打开终端和浏览器**两个窗口并排**（左终端右浏览器）——教授能同时看到日志和 UI
- 字体调大（终端 `⌘+`，浏览器 `⌘+`）

---

## 1. 开场一分钟（讲项目定位）

**英文开场模板**（Prof. Ozbek 可能想听英文）：

> "This is the Northeastern Course Chatbot — a Java + Akka implementation of the M. K. team proposal for CSYE7374. The architecture follows the actor model strictly: every HTTP request is translated into a message that flows through a chain of actors — a `SessionManager`, a per-session `UserSessionActor`, an `IntentRecognitionActor`, and a `CourseDataActor`. No shared state, no locks, no threads touching each other's memory."

**中文速记版**（万一改中文）：

> "这是一个基于 Akka Actor Model + Akka HTTP 的课程问答机器人。四个 actor 协作：会话管理 → 每会话一个 UserSession → 意图识别 → 课程数据。全链路消息驱动，无共享状态。"

---

## 2. 两分钟：启动 + 架构讲解

### 终端里启动

```bash
java -jar target/course-chatbot-0.1.0-SNAPSHOT.jar
```

**指着日志三行念**：

```
RootBehavior starting — spawning child actors
CourseDataActor loaded 12 courses
Chatbot listening at http://...:8080/
```

一句带过：

> "Root spawns three singleton children; the course data actor eagerly loads 12 mock courses from `courses.json` on startup; HTTP binds to 8080."

### 画一下架构（可选）

如果能展示白板/幻灯片，画这张图（或截图提前准备好）：

```
HTTP → SessionManager ─(spawns per-user)─→ UserSessionActor
                                                │
                                ┌───────────────┴──────────────┐
                                ▼                              ▼
                      IntentRecognitionActor          CourseDataActor
                         (regex rules)                (Map<code, Course>)
```

---

## 3. 四分钟：浏览器里跑 7 个 Golden Path 场景

打开 `http://localhost:8080/`，**按这个顺序点/敲**，每点一个就指着日志一两秒：

| # | 演示语句 | 预期 intent | 卖点 |
|---|---|---|---|
| 1 | `hello` | GREETING | 不需要课程代码也能走通 |
| 2 | `What are the prerequisites for CS 5800?` | PREREQUISITES | **课程代码空格**也能识别（正则 `\s?`） |
| 3 | `when does CSYE6225 meet` | SCHEDULE | 复合字段：上课时间 + 学期 + 考试 |
| 4 | `Who teaches CSYE7374?` | INSTRUCTOR | **这门课就是本课程，教授本人是 Yusuf Ozbek** |
| 5 | `textbook for CS5010` | FAQ | 返回 textbook + policy 两条 |
| 6 | `list all courses` | LIST_COURSES | 一次列 12 门，验证 `CourseDataActor.ListAll` |
| 7 | `tell me about CS6120` | COURSE_INFO | 默认兜底路径 |

**讲解要点**（每条只需说一两句）：

- **第 1 条**："Note the greeting never hits the CourseDataActor — the UserSessionActor short-circuits."
- **第 2 条**："See the entity tag `CS5800` under the bubble — that's the regex extractor."
- **第 4 条**：**一定要说** "This course itself — CSYE7374 — is in the mock data, and the instructor field is you, professor." 😎
- **第 6 条**："This triggers `ListAll` instead of `GetCourse`, same HTTP endpoint, different actor message."

---

## 4. 一分半：展示三个边界场景（防御性设计）

证明不是只跑 happy path：

| 演示语句 | 预期 | 讲什么 |
|---|---|---|
| `what are the prereqs` | "Which course are you asking about?" | 意图正确但实体缺失，UserSessionActor 会提问回补 |
| `tell me about CS9999` | "I don't have information on CS9999" | `Optional<Course>` 为空的分支 |
| `banana split rocket` | UNKNOWN 兜底 | 规则引擎未命中任何类别 |

---

## 5. 两分钟：后端视角（教授想看的东西）

**切回终端指着日志**，挑两个 session 的日志念：

```
Spawned session actor for 'u1' (now 1 active)
[u1] user> hello
[u1] bot> (GREETING) Hi! ...
Spawned session actor for 'u2' (now 2 active)
```

讲点：

> "Every new sessionId spawns its own `UserSessionActor`. They are isolated — u1 and u2 can't see each other's state. When a session dies, the supervisor cleans it up from the routing map."

### curl 演示（可选，代码狂热型教授喜欢看）

```bash
curl -s http://localhost:8080/api/health

curl -s http://localhost:8080/api/courses/CS5800 | jq

curl -s --get --data-urlencode 'q=prereq for CS5800' http://localhost:8080/api/intent

curl -s -X POST http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"demo","message":"who teaches CSYE7374"}'
```

说一句：

> "The REST API exposes the actors one-to-one: `/api/intent` for the classifier, `/api/courses` for the data actor, `/api/chat` for the orchestrator."

---

## 6. 一分钟：代码速览（教授可能要求看）

**只打开这 4 个文件**，别打开太多：

1. **`RootBehavior.java`** — 15 行，展示 actor 树的起点
   > "This is the actor system entry — three singletons spawned here."

2. **`UserSessionActor.java`** 的 `onChat` 和 `onIntentReady`
   > "Two-hop ask chain: `ctx.ask` the intent actor, adapt the reply into `IntentReady` back to self, then switch on intent to either reply directly or `ctx.ask` the course actor. All asynchronous, no blocking."

3. **`CourseDataActor.java`** 的 `createReceive`
   > "Typed message protocol. `GetCourse`, `ListAll`, `SearchByKeyword`. The internal Map is never exposed — you have to send a message to read it."

4. **`IntentRecognitionActor.java`** 的 `classify`
   > "Rule-based for the MVP — keyword matching with priority. The actor wrapper is thin so we can swap in an LLM classifier later without touching upstream."

---

## 7. 收尾 30 秒

```
ctrl+C  停掉服务
```

念一句总结：

> "Twelve courses, four actor types, seven intents, one REST API. About 600 lines of Java. The actor model handles all concurrency for free — I never wrote a single `synchronized` or `Lock`."

---

## 必须准备好回答的 5 个问题

教授大概率会问。提前想好答案：

### 1. "Why Akka instead of Spring Boot?"

> "Course requirement; but more importantly, the session isolation and concurrent request handling come for free — each user's state lives in its own actor's private fields."

### 2. "How do you handle concurrent users?"

> "Each `sessionId` gets its own `UserSessionActor` spawned on demand. They share the singleton `CourseDataActor` for lookups, but since it's single-threaded internally, no locking is needed."

### 3. "Is there persistence?"

> "Not in this milestone — the course catalog is loaded from `courses.json` at startup, sessions are in-memory. The actor boundary makes it easy to swap `CourseDataActor` for one backed by a real DB without changing any upstream code."

### 4. "Where's the AI?"

> "The current implementation uses rule-based classification for a reliable, deterministic baseline. The actor boundary was designed so the `IntentRecognitionActor` could be replaced by an LLM-backed implementation in a follow-up iteration, with zero changes to `UserSessionActor`."

### 5. "What would break first at scale?"

> "The sessions map grows unbounded right now — it needs a TTL or LRU. Also the `CourseDataActor` is a single actor, so very high QPS would need a router in front. But 12 courses loaded in memory scales to thousands of QPS fine."

---

## 现场事故避坑清单

- **端口被占**：提前 `lsof -ti:8080 | xargs kill -9`
- **不稳定 WiFi**：全程 localhost，不依赖网络；但投屏如果用 AirPlay 注意卡顿
- **浏览器缓存**：演示前 `⌘+Shift+R` 硬刷新一次
- **日志刷屏太快**：把终端字体调到 16pt 起，`tail -f` 不要加，让它自己滚
- **有人质疑"这就是 if-else"**：不躲，直接承认——"Yes, intent classification is rule-based for deterministic behavior. The actor architecture is the contribution — the classifier is pluggable."
- **被要求改代码现场演示热更新**：做不到（Java 不是 Erlang），别承诺

---

## 演示 Checklist（打印或复制到备忘录）

```
[ ] mvn package 成功，jar 存在
[ ] 端口 8080 空闲
[ ] 终端字体 16pt+，浏览器缩放 125%
[ ] 投屏测试过
[ ] 开场话术默念一遍
[ ] 7 条 golden path 语句抄在一张纸上防忘
[ ] 3 条边界语句抄在同一张纸上
[ ] 回答教授 5 问的答案熟练
[ ] 备一份 PROPOSAL.md 在屏幕上随时能翻
```

---

## 时间分配总表

| 阶段 | 时长 | 内容 |
|---|---|---|
| 开场 | 1 min | 项目定位 + 架构一句话 |
| 启动 | 2 min | `java -jar` + 日志解读 + 架构图 |
| Golden Path | 4 min | 浏览器跑 7 条成功场景 |
| 边界场景 | 1.5 min | 3 条异常/边界情况 |
| 后端视角 | 2 min | 日志 + `curl` |
| 代码速览 | 1 min | 4 个关键文件 |
| 收尾 | 0.5 min | 一句总结 + 关服务 |
| **小计** | **12 min** | |
| **Q&A** | **5 min** | |
| **总计** | **~17 min** | |

---

**祝演示顺利** 🎓

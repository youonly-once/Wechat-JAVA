# 🧡 Wechat-JAVA · WeChat Desktop Enhanced Version

[![Stars](https://img.shields.io/github/stars/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/stargazers)
[![Forks](https://img.shields.io/github/forks/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/network/members)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://github.com/youonly-once/Wechat-JAVA/blob/swing/LICENSE)
[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/technologies/downloads/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.3-brightgreen)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-1.4.0-orange)](https://docs.langchain4j.dev/)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.1-6DB33F)](https://docs.spring.io/spring-ai/reference/)
[![MCP](https://img.shields.io/badge/MCP-Server-1f6feb)](https://modelcontextprotocol.io/)

**A desktop WeChat client built on the WeChat Web API + Java Swing.** In addition to basic messaging, it packs AI auto-reply, **LLM tool calling**, an **MCP server**, anti-recall, friend attribute monitoring, group member analytics, a **scheduled task center**, group welcome, and more.

> 🧠 **AI is the focus of this release**: the WeChat sending capabilities are registered both as LLM tools and as MCP tools — when @mentioned, the model decides whether to send text, an image or a file, and external MCP clients can call the same tools directly.

> 💬 QQ Group: **682739021** · 🇨🇳 [中文说明](README.md)

---

## ✨ Features at a Glance

| # | Feature | Description |
|---|---------|-------------|
| 🤖 | **AI Auto-Reply** | Ollama / OpenAI / DashScope / Tongyi integration, personal + group @mention trigger |
| 🧠 | **AI Tool Calling** | The model can invoke WeChat sending tools on demand: text / image / file |
| 🔌 | **MCP Server** | Built-in Spring AI MCP Server (HTTP + SSE) exposing WeChat sending to any MCP client |
| ⏱️ | **Scheduled Task Center** | Quartz + cron UI for create / edit / enable / run-now; one job can have multiple configurations |
| ✉️ | **Scheduled Message Job** | Sends a text message to a contact (matched by remark name) on a cron schedule |
| 📝 | **Execution Logs** | Every run persisted (success / fail / running), paged view with detail dialog |
| 🛡️ | **Anti-Recall** | Intercepts revoked text / image / voice / video / file messages; supports delayed recall |
| 🔍 | **Friend Attribute Monitor** | Watches avatar, nickname, signature, location changes; auto-persists to DB |
| 📊 | **Friend & Group Analytics** | Gender / city / activity distribution charts, visual statistics |
| 🎉 | **Group Welcome** | Auto-greet new members, notify on departures |
| 💥 | **Scheduled Message Bombing** | Custom-frequency bulk sends to any contact or group |
| 🔎 | **Message & Contact Search** | Keyword search across history, contacts and groups |
| 📸 | **Built-in Screenshot** | In-app snapshot tool, quick-send to chats |
| 💾 | **Local SQLite Storage** | Messages / contacts / login info all persisted locally |
| 🎨 | **Modern UI** | FlatLaf theme + custom-drawn bubbles, dark/light switch |

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    Swing Desktop UI Layer                    │
│  LoginFrame · MainFrame · BombFrame · SystemConfigDialog … │
├─────────────────────────────────────────────────────────────┤
│                   Spring Boot Business                      │
│  MsgCenter · LoginService · ContactsTools · MessageTools    │
│  IMsgHandlerFace (AutoReply / AntiRecall / Welcome)        │
├─────────────────────────────────────────────────────────────┤
│                       AI Integration                         │
│  LangChain4j (tool calling) · Spring AI MCP Server ·        │
│  Ollama · OpenAI / DashScope                                │
├─────────────────────────────────────────────────────────────┤
│                 Data Persistence Layer                       │
│  MyBatis-Plus · SQLite (wechat.db) · Log4jdbc (SQL log)    │
├─────────────────────────────────────────────────────────────┤
│              WeChat Web API Core                             │
│  Core · MsgCenter · WebWxSync · WebWxSendMsg …              │
└─────────────────────────────────────────────────────────────┘
```

### Tech Stack

- **Language**: Java 21
- **Framework**: Spring Boot 3.5.3 · MyBatis-Plus 3.5.5 · AOP
- **AI**: LangChain4j 1.4.0 · Spring AI 1.0.1 · Ollama · DashScope (OpenAI-compatible)
- **UI**: Java Swing + FlatLaf 3.4 Look & Feel
- **Storage**: SQLite · log4jdbc (SQL logging)
- **Media**: JavaCV 1.5.12 · Thumbnailator · Animated-GIF-Lib · JLayer (voice playback)
- **Utilities**: FastJSON · Lombok · Jackson · Apache Commons Text · Jintellitype (global hotkeys)

### AI Capability Architecture

![AI capability architecture](docs/images/ai-capability.png)

> The same WeChat sending tool class is exposed to the @mention flow as LangChain4j tools **and** to external clients through the Spring AI MCP Server — **the original GUI sending path stays untouched**.

---

## 🚀 Quick Start (Pre-built Release)

### 1. Install JDK 21

Download and install [Oracle JDK 21](https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html) or [Eclipse Temurin 21](https://adoptium.net/).

### 2. Download the Release

Go to [Releases](https://github.com/youonly-once/Wechat-JAVA/releases) and download `wechat.zip`, then extract it to any directory (e.g. `D:\wechat`).

### 3. Prepare the Database

Inside the extracted folder, you'll find `conf/wechat.db` — a SQLite DB with the tables pre-created.

> To wipe all data, simply delete `wechat.db` and it will be rebuilt on next launch.

### 4. Launch

Double-click one of the scripts:

```
wechat\conf\wechat.vbs      ← Silent background launch (recommended)
wechat\conf\wechat.bat      ← Console launch (for debugging)
```

A browser tab will open automatically with the WeChat QR code → scan → enter the desktop client.

---

## 🛠️ Build from Source

### Prerequisites

| Dependency | Version |
|------------|---------|
| JDK | 21 |
| Maven | 3.9+ |
| OS | Windows x64 |

### Build Commands

```bash
# Clone
git clone https://github.com/youonly-once/Wechat-JAVA.git
cd Wechat-JAVA
git checkout swing

# Build (use home profile, output to E:\JAVA\eee\prod)
mvn clean package -P 2-home -DskipTests

# Or use company profile, output to E:\JAVA\eee\dev
mvn clean package -P 1-company -DskipTests
```

### Build Output

After packaging, the target directory (`output-directory` from the active profile) contains:

```
wechat/
├── wechat.vbs              # Silent launcher
├── wechat.bat              # Console launcher
├── wechat-1.0.jar          # Main artifact
├── conf/                   # Config + DB + MyBatis mapper XML
│   ├── application.yml
│   ├── application-home.yml
│   ├── application-company.yml
│   └── wechat.db
└── lib/                    # All dependency jars
```

### Running from an IDE

1. Open the project in IntelliJ IDEA
2. Set `spring.profiles.active` in the run configuration (`home` or `company`)
3. Edit `application-*.yml` and point `wechat.base-path` to a directory that exists on your machine
4. Run main class `cn.shu.WeChatStater`

---

## ⚙️ Configuration Reference

### Switching Profiles

Two profiles ship with the project — switch via Maven `-P` or IDE run config:

| Profile | File | Default base-path | Purpose |
|---------|------|-------------------|---------|
| `home` (2-home) | `application-home.yml` | `G:/weixin` | Personal / home use |
| `company` (1-company) | `application-company.yml` | `D:/weixin` | Office use |

> ⚠️ **Before first run, you MUST change `wechat.base-path` to a directory that exists on your machine.** The SQLite DB, chat images and downloaded files all live here.

### Key Settings (application.yml)

```yaml
wechat:
  # --- Auto-Reply ---
  auto-chat-prefix: ""
  auto-chat-suffix: "[Auto-Reply]"
  special-user: filehelper, weibo, ...  # Accounts excluded from auto-reply

  # --- Login & UI ---
  app-version: "1.0"
  login-title: "WeChat Login"
  user-agent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/138.0.0.0"
  fuzz-up-avatar: false

  # --- AI Models ---
  big-model-uni: llama3.1:8b             # Ollama model name (text)
  big-model-dual: llava                  # Ollama model name (multimodal, image understanding)

# --- Ollama (local, free, offline) ---
langchain4j:
  ollama:
    chat-model:
      model-name: qwen3:8b
      timeout: 600000

# --- OpenAI-compatible (Alibaba DashScope, etc.) ---
  open-ai:
    chat-model:
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      api-key: sk-xxxxxxxxxxxxxxxx
      model-name: qwen3-max-preview
```

### Data Source (application-*.yml)

```yaml
spring:
  datasource:
    driver-class-name: net.sf.log4jdbc.sql.jdbcapi.DriverSpy
    url: jdbc:log4jdbc:sqlite:${wechat.base-path}/wechat.db?date_string_format=yyyy-MM-dd HH:mm:ss
```

---

## 🧠 AI Capabilities (Highlight)

### 1. AI Auto-Reply

#### Option 1: Local Ollama (recommended, free, offline)

1. Install [Ollama](https://ollama.com/)
2. Pull models:
   ```bash
   ollama pull qwen3:8b        # Text model
   ollama pull llama3.1:8b     # Alternative
   ollama pull llava           # Multimodal (image understanding)
   ```
3. Verify `langchain4j.ollama.base-url` points to the right host
4. Start Wechat-JAVA

#### Option 2: Alibaba DashScope (API)

1. Get an API Key from the [DashScope console](https://dashscope.console.aliyun.com/)
2. Fill in `langchain4j.open-ai.chat-model.api-key` and `model-name` in `application.yml`
3. Supported models: qwen3-max-preview / qwen-plus / qwen-turbo, etc.

#### Trigger Rules

| Scope | How to Trigger |
|-------|----------------|
| 1-on-1 | Any incoming message triggers (auto-reply must be enabled) |
| Group | @mention the bot — prevents flooding the chat |

### 2. LLM Tool Calling

When @mentioned, the model can not only chat but also call WeChat sending tools directly:

| Tool | Purpose | Parameters |
|------|---------|------------|
| `sendTextMessage` | Send a text message | `to` recipient, `content` message body |
| `sendImageMessage` | Send a local image | `to` recipient, `imagePath` absolute path |
| `sendFileMessage` | Send a local file (images are sent as image messages) | `to` recipient, `filePath` absolute path |

- **Recipient resolution**: contact remark name → display name (nickname / group name) → WeChat UserName, matched in that order; a readable failure message is returned when nothing matches
- **Failures never throw**: not logged in, contact not found, missing file, or a non-zero API result are all returned to the model as tool output, letting the model decide how to explain it

### 3. The `【AI自动回复】` Marker

Messages sent through the three tools are automatically marked so recipients can tell AI from human:

| Message type | How it is marked |
|--------------|------------------|
| Text | `【AI自动回复】` appended to the end of the content |
| Image / file | A separate `【AI自动回复】` text is sent right after the media (WeChat image/file payloads carry no text field) |
| Manual GUI send | Unaffected — behaviour is exactly the same as before |

### 4. MCP Server (Expose Sending to External Clients)

A Spring AI MCP Server is embedded and started with the app, exposing an SSE endpoint at `http://127.0.0.1:18080/sse` (message endpoint `/mcp/message`) with the three tools above, so any MCP client (IDE, agent, automation script) can call them.

Configuration (`application.yml`, enabled by default):

```yaml
server:
  port: 18080
  address: 127.0.0.1        # localhost only — LAN machines cannot send WeChat messages

spring:
  ai:
    mcp:
      server:
        name: wechat-mcp-server
        version: 1.0.0
        type: SYNC          # synchronous execution
        instructions: 提供微信消息发送能力：sendTextMessage / sendImageMessage / sendFileMessage
        sse-endpoint: /sse
        sse-message-endpoint: /mcp/message
```

Example MCP client configuration (for SSE-capable clients):

```json
{
  "mcpServers": {
    "wechat": {
      "type": "sse",
      "url": "http://127.0.0.1:18080/sse"
    }
  }
}
```

> ⚠️ Log in to WeChat on the desktop client first, otherwise tools return `发送失败：微信尚未登录`.
> The server binds to `127.0.0.1` only; to allow LAN access, change `address` and evaluate the risk yourself.

### 5. Extensibility: What Else Can Be Done via MCP / Tools

The built-in set is just the three most common senders (text / image / file). **Tooling is the point of the design** — anything `MessageTools` / `ContactsTools` can do can be wrapped in the same way, and every MCP client sees the new tool without any client-side change.

**Tools you can add next (examples)**

| Area | Example tool | Purpose |
|------|--------------|---------|
| More message types | `sendEmojiMessage` / `sendVideoMessage` / `sendCardMessage` | Emoji, video, contact card — full message-type coverage |
| Group collaboration | `sendGroupAnnouncement` / `mentionGroupMember` / `createGroup` | Group notices, @-mention a member, create groups |
| Message management | `revokeMessage` / `forwardMessage` / `searchMessages` | Revoke, forward, keyword-search chat history |
| Lookups | `listContacts` / `listGroupMembers` / `getContactProfile` | Let the model resolve people before sending |
| Data egress | `exportChatHistory` / `downloadAttachment` | Feed chat history / attachments into other systems |
| Business notifications | `sendAlert` / `sendDailyReport` | Structured alerts and reports built on the sending tools |

**Typical external scenarios**

- **IDE / coding assistant**: after a refactor, have the model message a teammate on WeChat without leaving the editor
- **CI / monitoring alerts**: Jenkins, Prometheus or Zabbix push build failures and service alerts into a WeChat group via MCP
- **Personal assistant**: aggregate schedule and todos, let the model phrase them, then send; fetch files and forward them to a contact
- **Cross-system notifications**: OA approvals, ticket transitions, database inspection results
- **AI + scheduled jobs**: a `@WechatJob` task calls the LLM to generate a daily report, then sends it — "write automatically and send automatically on schedule"

**Adding a tool (emoji example)**

1. Add a method to `WechatMessageTools` annotated with both Spring AI and LangChain4j `@Tool` (same for parameters)
2. Reuse `resolveUserName` / `send` for recipient resolution and result validation
3. Restart — both the MCP clients and the @mention flow see the new tool, **no registration change required**

```java
@Tool(name = "sendEmojiMessage", description = "向指定微信联系人或群聊发送一个微信表情")
@dev.langchain4j.agent.tool.Tool("向指定微信联系人或群聊发送一个微信表情")
public String sendEmojiMessage(
        @ToolParam(description = "接收对象：联系人备注名、群名称或微信UserName") String to,
        @ToolParam(description = "表情文件的绝对路径") String emojiPath) {
    String userName = resolveUserName(to);
    if (userName == null) {
        return notFound(to);
    }
    Message message = EmoticonMessage.builder()
            .filePath(emojiPath)
            .msgType(WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_EMOTICON.getCode())
            .toUsername(userName)
            .build();
    return send(message, "表情已发送给「" + to + "」");
}
```

> For a larger tool set, create a separate `@Component` tool class and add it to `toolObjects(...)` in `McpServerConfiguration` and `.tools(...)` in `Qwen`.

---

## ⏱️ Scheduled Task Center

A Quartz + SQLite backed task page: search, create, edit, enable/disable, run now, view execution logs and remove tasks — **no code change needed to configure a schedule**.

> 🧩 **The same job can be created multiple times**: e.g. "Scheduled Message" can have one configuration per contact or per time slot, each with its own cron, parameters, next-run time and execution logs. Cards show a "配置 #id" chip plus a parameter line so identical jobs are distinguishable; click "Edit" to see the parameters of that particular configuration.

![Scheduled task page](docs/images/scheduled-task-page.png)

### Create / Edit a Task

![Create scheduled task](docs/images/scheduled-task-edit.png)

- **Task selection**: lists every class annotated with `@WechatJob`
- **Task parameters**: every job shares the same dialog; widgets are rendered from the declared parameter types (single-line text / multi-line text / number / switch / select / contact), so a new job only declares parameters — no new UI
- **Cron expression**: one-click presets (every 5 minutes / hourly / daily 09:00 / Monday 09:00) with a live preview of the next fire time
- **Enable switch**: disabling only pauses the schedule; configuration and logs are kept

### Execution Logs

![Execution logs](docs/images/scheduled-task-log.png)

- Every run is written to `QUARTZ_JOB_LOG` (RUNNING → SUCCESS / FAIL) with start/end time, duration, result message and stack trace
- Paged view (20 rows per page); double-click a row for the full detail dialog
- Task configuration is stored in the `scheduled_task` table and restored on restart; older databases get the new `params` column added automatically

### Built-in Job: Scheduled Message

| Parameter | Description |
|-----------|-------------|
| Recipient remark name | Matched by remark name first, falling back to display name (nickname / group name) |
| Message content | Text to send |

### Add Your Own Job

Create a class implementing `WechatJobTask` and annotate it with `@WechatJob` — it appears in the create-task drop-down on next launch. Parameters are declared with `@WechatJob.JobParam`, and the shared dialog renders the widgets from that declaration:

```java
@Log4j2
@WechatJob(
        name = "定时发送消息",
        description = "按 Cron 表达式给指定联系人发送一条文本消息，接收人按备注名匹配",
        cron = "0 0 9 * * ?",
        params = {
                @WechatJob.JobParam(name = "接收人备注名", type = JobParamType.CONTACT,
                        description = "按备注名匹配，未命中时用显示名兜底"),
                @WechatJob.JobParam(name = "消息内容", type = JobParamType.MULTILINE,
                        description = "支持多行文本")
        }
)
public class SendMessageJob implements WechatJobTask {

    @Override
    public void execute(List<String> params) throws Exception {
        String remarkName = params.get(0);
        String content = params.get(1);
        // business logic; a thrown exception is recorded as FAIL with its stack trace
    }
}
```

| Attribute | Description |
|-----------|-------------|
| `name` | Task name shown in the page and execution logs |
| `description` | Task description, pre-filled when creating a task |
| `cron` | Default cron expression (sec min hour day month week) |
| `params` | Parameter declarations; count and order must match `execute(List<String> params)` and decide which widgets the page renders |

| Parameter attribute | Description |
|---------------------|-------------|
| `name` | Parameter name, also used as the field label |
| `type` | Widget type: `TEXT` (single line), `MULTILINE`, `NUMBER`, `SWITCH` (stored as `true` / `false`), `SELECT` (drop-down), `CONTACT` (contact remark name) |
| `required` | Whether the value is mandatory, default `true`; ignored by `SWITCH` |
| `description` | Hint shown under the input |
| `defaultValue` | Value pre-filled when creating a task |
| `options` | Allowed values for `SELECT`, validated on save |

> 💡 **Why 10,000 jobs still need only one UI**: the page only understands the parameter declaration, never the concrete job. Widget type, required-field validation and the card summary are all derived from that declaration — adding a job means adding a class and a declaration, with zero UI changes.

---

## 📂 Project Layout

```
Wechat-JAVA/
├── pom.xml
├── src/main/java/cn/shu/wechat/
│   ├── WeChatStater.java                 # Main entry
│   ├── api/                              # WeChat API helpers
│   │   ├── ContactsTools.java            #   Contact / attribute monitoring
│   │   ├── MessageTools.java             #   Send-message utilities
│   │   ├── DownloadTools.java            #   File downloads
│   │   └── WeChatTool.java               #   Combined facade
│   ├── core/                             # WeChat core
│   │   ├── Core.java                     #   Login / heartbeat
│   │   └── MsgCenter.java                #   Message dispatcher
│   ├── service/                          # Business services
│   │   ├── IMsgHandlerFaceImpl.java      #   ★ Message handler (reply / recall / welcome)
│   │   ├── FunctionCallingService.java   #   ★ AI Function Calling features
│   │   └── LoginServiceImpl.java          #   Login service
│   ├── mcp/                              # ★ MCP / AI tool layer
│   │   ├── WechatMessageTools.java       #   Sending tools (Spring AI + LangChain4j dual annotations)
│   │   └── McpServerConfiguration.java   #   MCP tool registration
│   ├── task/                             # Tasks & scheduling
│   │   ├── job/                          #   Built-in jobs (heartbeat, scheduled message …)
│   │   └── schedule/                     #   ★ Quartz scheduling (@WechatJob / repository / logs)
│   ├── configuration/                    # Spring config
│   ├── constant/                         # Constants & enums
│   ├── dto/                              # Request / response DTOs
│   ├── entity/                           # DB entities
│   ├── mapper/                           # MyBatis mappers
│   └── swing/                            # Swing UI
│       ├── frames/                       #   Windows (login / main / bomb / config / task dialogs …)
│       ├── panels/                       #   Pages (chat / settings / scheduled tasks …)
│       ├── components/                   #   Custom widgets
│       ├── adapter/                      #   List adapters
│       └── helper/                       #   UI helpers
└── src/main/resources/
    ├── application.yml
    ├── application-home.yml
    ├── application-company.yml
    ├── wechat.bat / wechat.vbs           # Launch scripts
    ├── wechat.db                         # SQLite database
    ├── mapper/**                         # MyBatis XML
    └── lib/**                            # Local jar deps
```

---

## 🖥️ New UI Preview

Main window (FlatLaf + custom-drawn bubbles): the shot shows an @mention answered by the model, which also sent a file — text carries the `【AI自动回复】` marker.

![New main window](docs/images/main-window.png)

The three scheduled-task pages are in the section above: [task list](docs/images/scheduled-task-page.png) · [create task](docs/images/scheduled-task-edit.png) · [execution logs](docs/images/scheduled-task-log.png).

---

## 📱 Old UI Screenshots (historical)

<details>
<summary>Click to expand</summary>

### 🛡️ Anti-Recall
![Anti-Recall](https://github.com/youonly-once/itchat-gui/assets/67832925/9f0b3c3d-aa16-4ca4-9d64-8f3a7f4305ef)

### 🤖 Auto-Reply
![Auto-Reply](https://github.com/youonly-once/itchat-gui/assets/67832925/39ad8a0d-ebca-4746-adb3-7f11c018ecd4)

### 🔍 Attribute Monitor
![Attribute Monitor](https://user-images.githubusercontent.com/67832925/125041412-51c85b00-e0cb-11eb-9251-fc038bab3c2e.png)

### 📊 Group Analytics
![Group Analytics](https://github.com/youonly-once/itchat-gui/assets/67832925/31b7d2c8-f16e-4fe3-9c3b-a84cc7055a84)

### 💥 Message Bombing
![Message Bombing](https://github.com/youonly-once/itchat-gui/assets/67832925/4bb9dbe0-7081-4224-b73e-9b06f558ae7c)

### 🎉 Group Welcome
![Group Welcome](https://github.com/user-attachments/assets/b181d886-7a74-4c2b-b7f2-f425b58ba519)

</details>

---

## ❓ FAQ

<details>
<summary>An MCP client cannot connect to `http://127.0.0.1:18080/sse`?</summary>

1. Make sure the app finished starting (the log should show `Tomcat started on port 18080` and `Registered tools: 3`)
2. If port 18080 is taken, startup fails — change `server.port` in `application.yml`
3. The server binds to `127.0.0.1` only, so it is reachable from this machine only; for cross-machine access change `server.address` and mind the risk
4. Log in to WeChat first, otherwise tools only reply `发送失败：微信尚未登录`

</details>

<details>
<summary>A scheduled task did not run at its fire time?</summary>

- Check the toggle on the task card — it must be "enabled"
- Check that the row in `scheduled_task` is not marked `removed = 1`
- Open "Execution logs" to read the result message and stack trace; the usual causes are a wrong recipient remark name or a logged-out WeChat session
- After editing the cron expression, save the task; the "next run" time on the card refreshes accordingly

</details>

<details>
<summary>Do older databases need the `params` column added manually?</summary>

No. The `params` column on `scheduled_task` is detected and added at startup, and the Quartz tables are created from the bundled SQL script automatically.

</details>

<details>
<summary>How do I switch between local Ollama and DashScope?</summary>

Both are loaded simultaneously. To use only one, comment out or delete the other's section in `application.yml`. If both remain configured, `langchain4j.ollama` takes precedence.

</details>

<details>
<summary>App says "wechat.db not found" on launch?</summary>

1. Make sure `wechat.base-path` points to a directory that actually exists
2. Check `conf/wechat.db` is present — if not, copy it from the Release archive's `conf/` folder

</details>

<details>
<summary>App exits automatically or crashes right after login?</summary>

- Confirm JDK version is **21** — older or newer may break compatibility
- Launch via `.bat` to see the console log; most failures are DB path or port-conflict issues
- Don't manually edit sensitive fields in `conf/*.db`, `*.xml`, or `*.yml`

</details>

<details>
<summary>How do I update the database schema?</summary>

SQLite has no built-in migration. If you add fields in code, run DB Browser for SQLite manually on the local `wechat.db`, or delete the file and let the app rebuild it (⚠️ data will be lost).

</details>

<details>
<summary>Does this work on Linux / macOS?</summary>

The build scripts and some system-level deps (Jintellitype, video encoding) are Windows-only. Most of the UI and business logic is cross-platform — feel free to adapt.

</details>

---

## 🧾 License

[MIT License](LICENSE)

---

## 🙋 Get in Touch & Contribute

- 📝 [GitHub Issues](https://github.com/youonly-once/Wechat-JAVA/issues) — Bug reports & feature requests
- 💬 QQ Group: **682739021** — Real-time discussions
- 🙌 Fork → PR welcome

### Related Projects

- [itchat4j](https://github.com/YunzhiYike/itchat4j) — Java WeChat personal API that inspired this project

---

### ⭐ If this project helps you, please leave a Star! PRs are always welcome.

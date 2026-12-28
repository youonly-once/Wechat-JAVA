# 🧡 Wechat-JAVA · 微信桌面端增强版

[![Stars](https://img.shields.io/github/stars/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/stargazers)
[![Forks](https://img.shields.io/github/forks/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/network/members)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://github.com/youonly-once/Wechat-JAVA/blob/swing/LICENSE)
[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/technologies/downloads/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.3-brightgreen)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-1.4.0-orange)](https://docs.langchain4j.dev/)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0.1-6DB33F)](https://docs.spring.io/spring-ai/reference/)
[![MCP](https://img.shields.io/badge/MCP-Server-1f6feb)](https://modelcontextprotocol.io/)

**基于微信 Web API + Java Swing 构建的桌面客户端**。保留微信核心收发消息能力的同时，提供 AI 自动回复、**大模型工具调用**、**MCP 服务端**、防撤回、好友属性监测、群成员分析、语音转发、**定时任务中心**、群欢迎等多项增强功能。

> 🧠 **AI 是这一版的重点**：微信发送能力已同时注册为大模型 Tool 与 MCP 工具，@机器人 时模型可以自己决定发文本、图片还是文件，外部 MCP 客户端也能直接调用。

> 💬 QQ 群讨论：**682739021** · 🌐 [English Version](README-en.md)
## 🖥️ 新版界面预览

主界面（FlatLaf + 自绘气泡）：图中演示 @机器人 后由大模型直接回复并发送文件，文本末尾带 `【AI自动回复】` 标记。

![新版主界面](docs/images/main-window.png)
---

## ✨ 功能一览

| # | 功能 | 说明 |
|---|------|------|
| 🤖 | **AI 自动回复** | 接入 Ollama / OpenAI / 阿里 DashScope / 通义 等大模型，支持个人 + 群聊 @触发 |
| 🧠 | **AI 工具调用（Tool Calling）** | 大模型可直接调用微信发送工具，@机器人 时按需发送文本 / 图片 / 文件 |
| 🔌 | **MCP 服务端** | 内置 Spring AI MCP Server（HTTP + SSE），把微信发送能力暴露给任意 MCP 客户端 |
| ⏱️ | **定时任务中心** | Quartz + Cron 可视化增删改、启停、立即执行；同一任务可建多份配置（参数不同） |
| ✉️ | **定时发送消息** | 按 Cron 周期向指定备注名的联系人自动发送文本消息（接收人 + 内容两个参数） |
| 📝 | **执行日志** | 每次执行自动落库（成功 / 失败 / 运行中），分页查看、双击看详情 |
| 🛡️ | **防撤回** | 拦截文字/图片/语音/视频/文件等消息撤回，支持延迟撤回 |
| 🔍 | **好友属性监测** | 实时监控头像、昵称、个性签名、地区等变化，自动入库 |
| 📊 | **好友 & 群成员分析** | 按性别、城市、活跃度等维度统计，生成可视化图表 |
| 🎉 | **群成员欢迎** | 新成员进群自动欢迎、退群自动通知 |
| 💥 | **定时消息轰炸** | 支持自定义频率向指定对象批量发送消息 |
| 🔎 | **消息 & 联系人搜索** | 支持按关键词搜索历史消息、联系人、群聊 |
| 📸 | **内置截图 & 录屏** | 集成截图工具，可快速分享到聊天窗口 |
| 💾 | **本地 SQLite 存储** | 消息 / 联系人 / 登录信息全部本地持久化，方便二次开发 |
| 🎨 | **Modern UI** | FlatLaf 皮肤 + 自绘聊天气泡，支持深色/浅色主题切换 |

---

## 🏗️ 技术架构

```
┌─────────────────────────────────────────────────────────────┐
│                    Swing 桌面 UI 层                          │
│  LoginFrame · MainFrame · BombFrame · SystemConfigDialog … │
├─────────────────────────────────────────────────────────────┤
│                  Spring Boot 业务层                          │
│  MsgCenter · LoginService · ContactsTools · MessageTools    │
│  IMsgHandlerFace(自动回复 / 防撤回 / 欢迎)                  │
├─────────────────────────────────────────────────────────────┤
│                   AI 集成层                                  │
│  LangChain4j(工具调用) · Spring AI MCP Server · Ollama      │
│  OpenAI / DashScope                                        │
├─────────────────────────────────────────────────────────────┤
│                   数据持久化层                                │
│  MyBatis-Plus · SQLite (wechat.db) · Log4jdbc 打印 SQL      │
├─────────────────────────────────────────────────────────────┤
│                微信 Web API 核心层                            │
│  Core · MsgCenter · WebWxSync · WebWxSendMsg …              │
└─────────────────────────────────────────────────────────────┘
```

### 技术栈

- **语言**：Java 21
- **框架**：Spring Boot 3.5.3 · MyBatis-Plus 3.5.5 · AOP
- **AI**：LangChain4j 1.4.0 · Spring AI 1.0.1 · Ollama · DashScope 兼容 OpenAI
- **UI**：Java Swing + FlatLaf 3.4 皮肤
- **存储**：SQLite · log4jdbc（SQL 日志）
- **媒体处理**：JavaCV 1.5.12 · Thumbnailator · Animated-GIF-Lib · JLayer（语音播放）
- **工具**：FastJSON · Lombok · Jackson · Apache Commons Text · Jintellitype（全局热键）

### AI 能力架构

![AI 能力架构](docs/images/ai-capability.png)

> 同一套微信消息工具类，既通过 LangChain4j 作为大模型 Tool 喂给 @机器人，也通过 Spring AI MCP Server 暴露给外部客户端，**原有 GUI 发送链路完全不变**。

---

## 🚀 快速开始（运行预编译版本）

### 1. 安装 JDK 21

下载并安装 [Oracle JDK 21](https://www.oracle.com/java/technologies/javase/jdk21-archive-downloads.html) 或 [Eclipse Temurin 21](https://adoptium.net/)。

### 2. 下载 Release 包

前往 [Releases](https://github.com/youonly-once/Wechat-JAVA/releases) 下载 `wechat.zip`，解压到任意目录（例如 `D:\wechat`）。

### 3. 准备数据库文件

在解压目录下找到 `conf/wechat.db`，这是 SQLite 数据库，已包含初始化表结构。

> 如需清空数据，直接删除 `wechat.db` 即可启动后自动重建。

### 4. 启动程序

双击启动脚本：

```
wechat\conf\wechat.vbs      ← 后台静默启动（推荐）
wechat\conf\wechat.bat      ← 控制台启动（调试用）
```

浏览器会自动弹出微信扫码登录页 → 扫码 → 桌面端进入主界面。

---

## 🛠️ 源码构建

### 环境要求

| 依赖 | 版本 |
|------|------|
| JDK | 21 |
| Maven | 3.9+ |
| 操作系统 | Windows 64 位 |

### 构建命令

```bash
# 克隆仓库
git clone https://github.com/youonly-once/Wechat-JAVA.git
cd Wechat-JAVA
git checkout swing

# 编译 & 打包（默认使用 home profile，输出到 E:\JAVA\eee\prod）
mvn clean package -P 2-home -DskipTests

# 或使用 company profile，输出到 E:\JAVA\eee\dev
mvn clean package -P 1-company -DskipTests
```

### 构建产物

打包完成后，`${output-directory}`（即 Profile 中配置的 `output-basedir`）下会生成：

```
wechat/
├── wechat.vbs              # 静默启动脚本
├── wechat.bat              # 控制台启动脚本
├── wechat-1.0.jar          # 主程序
├── conf/                   # 配置文件 + 数据库 + mapper
│   ├── application.yml
│   ├── application-home.yml
│   ├── application-company.yml
│   └── wechat.db
└── lib/                    # 所有依赖 jar
```

### IDE 运行

1. IntelliJ IDEA 打开项目根目录
2. 配置启动 Profile 的 `spring.profiles.active`（`home` 或 `company`）
3. 修改 `application-*.yml` 中的 `wechat.base-path` 为你本机目录
4. 直接运行 `cn.shu.WeChatStater` 主类即可

---

## ⚙️ 配置说明

### Profile 切换

项目内置两套 Profile，通过 Maven `-P` 参数或 IDE 运行配置切换：

| Profile | 文件 | 默认 base-path | 用途 |
|---------|------|---------------|------|
| `home`（2-home） | `application-home.yml` | `G:/weixin` | 家用/个人 |
| `company`（1-company） | `application-company.yml` | `D:/weixin` | 公司 |

> ⚠️ **首次运行前务必修改 `wechat.base-path` 为你本机已存在的目录**，SQLite 数据库、聊天图片、下载文件都会存到这个路径下。

### 核心配置项（application.yml）

```yaml
wechat:
  # --- 自动回复 ---
  auto-chat-prefix: ""                 # AI 回复前追加的前缀
  auto-chat-suffix: "【自动回复】"      # AI 回复末尾追加的后缀
  special-user: filehelper, weibo, ... # 不参与聊天的特殊账号列表（逗号分隔）

  # --- 登录 & UI ---
  app-version: "1.0"
  login-title: "微信登录"
  user-agent: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/138.0.0.0"
  fuzz-up-avatar: false                # 本地头像是否模糊处理

  # --- AI 大模型 ---
  big-model-uni: llama3.1:8b           # Ollama 模型名（统一回复模型）
  big-model-dual: llava                # Ollama 模型名（多模态模型，用于图片理解）

# --- Ollama（本地模型，需本机运行 Ollama）---
langchain4j:
  ollama:
    chat-model:
      model-name: qwen3:8b             # 默认聊天模型
      timeout: 600000                  # 推理超时（毫秒）

# --- OpenAI 兼容接口（阿里 DashScope 等）---
  open-ai:
    chat-model:
      base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
      api-key: sk-xxxxxxxxxxxxxxxx     # DashScope API Key
      model-name: qwen3-max-preview
```

### 数据源配置（application-*.yml）

```yaml
spring:
  datasource:
    driver-class-name: net.sf.log4jdbc.sql.jdbcapi.DriverSpy
    url: jdbc:log4jdbc:sqlite:${wechat.base-path}/wechat.db?date_string_format=yyyy-MM-dd HH:mm:ss
```

---

## 🧠 AI 能力详解（重点）

### 1. AI 自动回复

#### 方式一：本地 Ollama（推荐，免费、离线）

1. 下载并安装 [Ollama](https://ollama.com/)
2. 拉取模型：
   ```bash
   ollama pull qwen3:8b        # 文字模型
   ollama pull llama3.1:8b     # 备选
   ollama pull llava           # 多模态（图片理解）
   ```
3. 确认 `application-*.yml` 中 `langchain4j.ollama.base-url` 指向正确地址
4. 启动 Wechat-JAVA 即可

#### 方式二：阿里 DashScope（API 调用）

1. 前往 [DashScope 控制台](https://dashscope.console.aliyun.com/) 获取 API Key
2. 修改 `application.yml` 中 `langchain4j.open-ai.chat-model.api-key` 和 `model-name`
3. 支持模型：qwen3-max-preview / qwen-plus / qwen-turbo 等

#### 触发 AI 回复

| 场景 | 触发方式 |
|------|----------|
| 个人聊天 | 对方发消息即触发（需开启自动回复） |
| 群聊 | 需要 @机器人 才触发，避免刷屏 |

### 2. 大模型工具调用（Tool Calling）

@机器人 提问时，模型除了正常对话，还可以直接调用微信发送工具完成动作：

| 工具 | 作用 | 参数 |
|------|------|------|
| `sendTextMessage` | 发送一条文本消息 | `to` 接收人、`content` 消息内容 |
| `sendImageMessage` | 发送本地图片 | `to` 接收人、`imagePath` 图片绝对路径 |
| `sendFileMessage` | 发送本地文件（图片会自动按图片消息发送） | `to` 接收人、`filePath` 文件绝对路径 |

- **接收人解析**：联系人备注名 → 显示名（昵称 / 群名）→ 微信 UserName，按顺序匹配，匹配不到会返回可读的失败说明
- **失败不抛异常**：发送失败（未登录、找不到联系人、文件不存在、接口返回非 0）都会把原因作为工具结果回传模型，再由模型决定是否告知用户

### 3. 【AI自动回复】标记

通过上面三个工具发送的消息会自动带上标记，方便接收方区分人工与 AI：

| 消息类型 | 标记方式 |
|----------|----------|
| 文本 | 内容末尾追加 `【AI自动回复】` |
| 图片 / 文件 | 发送成功后补发一条 `【AI自动回复】` 文本（微信图片/文件消息本身没有文本字段） |
| GUI 手动发送 | 不受影响，行为与原来完全一致 |

### 4. MCP 服务端（对外提供发送能力）

内置 Spring AI MCP Server，启动时自动在 `http://127.0.0.1:18080/sse` 提供 SSE 端点（消息端点 `/mcp/message`），把上面三个工具暴露给任意 MCP 客户端（IDE、Agent、自动化脚本等）。

配置项（`application.yml`，默认已开启）：

```yaml
server:
  port: 18080
  address: 127.0.0.1        # 只监听本机，避免局域网其它机器调用微信发送能力

spring:
  ai:
    mcp:
      server:
        name: wechat-mcp-server
        version: 1.0.0
        type: SYNC          # 同步执行
        instructions: 提供微信消息发送能力：sendTextMessage / sendImageMessage / sendFileMessage
        sse-endpoint: /sse
        sse-message-endpoint: /mcp/message
```

MCP 客户端配置示例（以支持 SSE 的客户端为例）：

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

> ⚠️ 调用前需先在桌面端完成微信登录，否则工具会返回「发送失败：微信尚未登录」。
> 端口仅监听 `127.0.0.1`，本机之外无法访问；如需局域网访问请自行修改 `address` 并评估风险。

### 5. 扩展性：通过 MCP / 工具还能做什么

目前内置的是「发文本 / 发图片 / 发文件」三个最常用的发送工具，但**工具化本身才是这套设计的目的**——凡是 `MessageTools` / `ContactsTools` 能做到的事，都可以按同样方式再包一个工具出来，MCP 客户端无需改代码就能立刻用上。

**可以继续扩展的工具（示例）**

| 方向 | 工具示例 | 用途 |
|------|----------|------|
| 更多消息类型 | `sendEmojiMessage` / `sendVideoMessage` / `sendCardMessage` | 表情、视频、名片，覆盖全部消息类型 |
| 群协作 | `sendGroupAnnouncement` / `mentionGroupMember` / `createGroup` | 群公告、@指定成员、拉群 |
| 消息治理 | `revokeMessage` / `forwardMessage` / `searchMessages` | 撤回、转发、按关键词检索历史消息 |
| 信息查询 | `listContacts` / `listGroupMembers` / `getContactProfile` | 让模型先查人再发消息，减少「找不到联系人」 |
| 数据出口 | `exportChatHistory` / `downloadAttachment` | 把聊天记录、附件导出给外部系统使用 |
| 业务通知 | `sendAlert` / `sendDailyReport` | 告警、日报等结构化通知（内部再调用发送工具） |

**典型外部场景**

- **IDE / 编码助手直连**：改完代码让模型直接给同事发一条微信说明，不用切窗口
- **CI / 监控告警**：Jenkins、Prometheus、Zabbix 通过 MCP 把构建失败、服务告警推到指定的微信群
- **个人助理**：定时汇总日程、待办，由 AI 组织语言后发送；查收文件、转发资料给指定联系人
- **跨系统通知**：OA 审批、工单流转、数据库巡检结果推送到微信
- **AI + 定时任务组合**：`@WechatJob` 任务里调用大模型生成日报内容，再走发送工具发出，实现「到点自动写 + 自动发」

**新增一个工具（以发送表情为例）**

1. 在 `WechatMessageTools` 里加一个方法，同时标注 Spring AI 与 LangChain4j 的 `@Tool`（参数同理）
2. 复用已有的 `resolveUserName` / `send` 做接收人解析与结果校验
3. 重启应用 —— MCP 客户端与 @机器人 会同时看到这个新工具，**无需修改任何注册配置**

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

> 若工具较多，也可以单独新建一个 `@Component` 工具类，再把它加入 `McpServerConfiguration` 的 `toolObjects(...)` 与 `Qwen` 的 `.tools(...)` 即可。

---

## ⏱️ 定时任务中心

基于 Quartz + SQLite 持久化的任务管理页面：支持搜索、新建、编辑、启停、立即执行、查看执行日志与移除任务，**不改一行代码就能配置调度**。

> 🧩 **同一个任务可以重复创建多份配置**：例如「定时发送消息」可以给不同联系人、不同时间各建一份，各自独立的 Cron、参数、下次执行时间与执行日志。任务卡片会显示「配置 #编号」和参数行，同名任务也能一眼区分；点「编辑」即可看到该配置自己填写的参数。

![定时任务页面](docs/images/scheduled-task-page.png)

### 新建 / 编辑任务

![新建定时任务](docs/images/scheduled-task-edit.png)

- **选择任务**：列出项目中所有带 `@WechatJob` 注解的实现类
- **任务参数**：所有任务共用这一个对话框，参数控件按注解里声明的类型自动渲染（单行文本 / 多行文本 / 数字 / 开关 / 下拉 / 联系人），新增任务只写声明，不写界面
- **Cron 表达式**：常用频率一键填充（每 5 分钟 / 每小时 / 每天 09:00 / 每周一 09:00），并实时预览下次执行时间
- **启用任务**：关闭后仅暂停调度，配置与历史日志仍保留

### 执行日志

![执行日志](docs/images/scheduled-task-log.png)

- 每次执行都会写入 `QUARTZ_JOB_LOG`（RUNNING → SUCCESS / FAIL），记录开始 / 结束时间、耗时、结果说明与异常堆栈
- 分页查看（每页 20 条），双击任意一行查看完整详情
- 任务配置持久化在 `scheduled_task` 表，重启后自动恢复；老库启动时会自动补上新增的 `params` 列

### 内置任务：定时发送消息

| 参数 | 说明 |
|------|------|
| 接收人备注名 | 优先按备注名匹配，未命中时用显示名（昵称 / 群名）兜底 |
| 消息内容 | 要发送的文本内容 |

### 扩展自己的任务

新增一个实现 `WechatJobTask` 的类并加上 `@WechatJob` 注解，启动后会自动出现在新建任务的下拉框里。参数用 `@WechatJob.JobParam` 声明类型和说明，界面由统一对话框按声明渲染：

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
        // 业务逻辑；抛出异常会在执行日志中记为失败并保存异常信息
    }
}
```

| 注解属性 | 说明 |
|----------|------|
| `name` | 任务名称，展示在页面与执行日志中 |
| `description` | 任务描述，新建任务时自动填入 |
| `cron` | 默认 Cron 表达式（秒 分 时 日 月 周） |
| `params` | 参数声明列表，数量与顺序需和 `execute(List<String> params)` 一致，决定页面上渲染哪些参数控件 |

| 参数属性 | 说明 |
|----------|------|
| `name` | 参数名称，同时作为界面字段标签 |
| `type` | 控件类型：`TEXT`（单行文本）、`MULTILINE`（多行文本）、`NUMBER`（数字）、`SWITCH`（开关，保存 `true` / `false`）、`SELECT`（下拉单选）、`CONTACT`（联系人备注名） |
| `required` | 是否必填，默认 `true`；`SWITCH` 忽略该项 |
| `description` | 参数说明，显示在输入框下方 |
| `defaultValue` | 默认值，新建任务时预填 |
| `options` | `SELECT` 的可选项，保存时会校验取值 |

> 💡 **为什么任务再多也只需要一套界面**：页面只认识「参数声明」这一份元数据，不认识具体任务。控件类型、必填校验、卡片上的参数摘要全部由声明推导，所以新增任务 = 新增一个类 + 一段声明，UI 一行都不用改。

---

## 📂 目录结构

```
Wechat-JAVA/
├── pom.xml                                    # Maven 配置
├── src/main/java/cn/shu/wechat/
│   ├── WeChatStater.java                      # 启动类
│   ├── api/                                   # 微信 API 工具层
│   │   ├── ContactsTools.java                 #   联系人 / 属性监测
│   │   ├── MessageTools.java                  #   消息发送工具
│   │   ├── DownloadTools.java                 #   文件下载
│   │   └── WeChatTool.java                    #   综合入口
│   ├── core/                                  # 微信核心
│   │   ├── Core.java                          #   登录 / 心跳
│   │   └── MsgCenter.java                     #   消息分派中心
│   ├── service/                               # 业务服务
│   │   ├── IMsgHandlerFaceImpl.java           #   ★ 消息处理器（自动回复/防撤回/欢迎）
│   │   ├── FunctionCallingService.java        #   ★ AI Function Calling 扩展功能
│   │   └── LoginServiceImpl.java              #   登录服务
│   ├── mcp/                                   # ★ MCP / AI 工具层
│   │   ├── WechatMessageTools.java            #   微信发送工具（Spring AI + LangChain4j 双注解）
│   │   └── McpServerConfiguration.java        #   MCP 工具注册
│   ├── task/                                  # 任务与调度
│   │   ├── job/                               #   内置任务（心跳、定时发送消息…）
│   │   └── schedule/                          #   ★ Quartz 调度（@WechatJob / 任务仓储 / 执行日志）
│   ├── configuration/                         # Spring 配置
│   ├── constant/                              # 常量 & 枚举
│   ├── dto/                                   # 请求/响应 DTO
│   ├── entity/                                # 数据库实体
│   ├── mapper/                                # MyBatis Mapper
│   └── swing/                                 # Swing UI
│       ├── frames/                            #   窗口（登录/主界面/轰炸/配置/定时任务对话框…）
│       ├── panels/                            #   页面（聊天/设置/定时任务…）
│       ├── components/                        #   自绘组件
│       ├── adapter/                           #   列表适配器
│       └── helper/                            #   UI 辅助
└── src/main/resources/
    ├── application.yml                       # 主配置
    ├── application-home.yml                  # 家用 Profile
    ├── application-company.yml               # 公司 Profile
    ├── wechat.bat / wechat.vbs               # 启动脚本
    ├── wechat.db                             # SQLite 数据库
    ├── mapper/**                             # MyBatis XML
    └── lib/**                                # 本地依赖 jar
```

---

## 🖥️ 新版界面预览

主界面（FlatLaf + 自绘气泡）：图中演示 @机器人 后由大模型直接回复并发送文件，文本末尾带 `【AI自动回复】` 标记。

![新版主界面](docs/images/main-window.png)

定时任务相关的三个页面见上文「定时任务中心」：[任务列表](docs/images/scheduled-task-page.png) · [新建任务](docs/images/scheduled-task-edit.png) · [执行日志](docs/images/scheduled-task-log.png)。

---

## 📱 旧版界面截图（历史参考）

<details>
<summary>点击展开截图墙</summary>

### 🛡️ 防撤回
![防撤回](https://github.com/youonly-once/itchat-gui/assets/67832925/9f0b3c3d-aa16-4ca4-9d64-8f3a7f4305ef)

### 🤖 自动回复
![自动回复](https://github.com/youonly-once/itchat-gui/assets/67832925/39ad8a0d-ebca-4746-adb3-7f11c018ecd4)

### 🔍 用户属性监测
![属性监测](https://user-images.githubusercontent.com/67832925/125041412-51c85b00-e0cb-11eb-9251-fc038bab3c2e.png)

### 📊 群成员统计
![群成员统计](https://github.com/youonly-once/itchat-gui/assets/67832925/31b7d2c8-f16e-4fe3-9c3b-a84cc7055a84)

### 💥 定时消息轰炸
![消息轰炸](https://github.com/youonly-once/itchat-gui/assets/67832925/4bb9dbe0-7081-4224-b73e-9b06f558ae7c)

### 🎉 群欢迎
![群欢迎](https://github.com/user-attachments/assets/b181d886-7a74-4c2b-b7f2-f425b58ba519)

</details>

---

## ❓ 常见问题

<details>
<summary>🔎 MCP 客户端连不上 `http://127.0.0.1:18080/sse`？</summary>

1. 确认程序已启动完成（日志中出现 `Tomcat started on port 18080` 与 `Registered tools: 3`）
2. 18080 被占用时会启动失败，可改 `application.yml` 中的 `server.port`
3. 服务只监听 `127.0.0.1`，只能本机访问；跨机器需要改 `server.address` 并注意安全风险
4. 调用工具前必须先登录微信，否则只会返回「发送失败：微信尚未登录」

</details>

<details>
<summary>🔎 定时任务到点了却没有执行？</summary>

- 检查任务卡片右上角的开关是否为「已启用」
- 检查 `scheduled_task` 表中该任务是否被标记为 `removed = 1`
- 执行失败时去「执行日志」看结果说明与异常堆栈，常见原因是接收人备注名填错、微信未登录
- 修改 Cron 后记得保存，页面上的「下次执行」时间会同步刷新

</details>

<details>
<summary>🔎 老版本数据库需要手动加 `params` 字段吗？</summary>

不需要。`scheduled_task` 的 `params` 列会在启动时自动检测并补齐；Quartz 相关表也会按内置 SQL 脚本自动创建。

</details>

<details>
<summary>🔎 如何切换使用本地 Ollama 或 DashScope？</summary>

程序会同时尝试两种模型。你可以在 `application.yml` 中删除或注释不想用的那套配置即可。如果两者都留着，`langchain4j.ollama` 优先。

</details>

<details>
<summary>🔎 启动程序提示 "找不到 wechat.db"？</summary>

1. 确认 `wechat.base-path` 指向的目录真实存在
2. 检查 `conf/` 下是否有 `wechat.db` 文件；没有就去 Release 包的 `conf/` 目录拷贝一份

</details>

<details>
<summary>🔎 程序自动退出 / 登录后闪退？</summary>

- 确认 JDK 版本为 **21**，过低或过高都可能有兼容性问题
- 查看控制台日志（用 `.bat` 启动），通常是数据库路径或端口冲突
- 不要手动修改 `conf/` 下的 `.db`、`.xml`、`.yml` 中的敏感字段

</details>

<details>
<summary>🔎 如何更新数据库？</summary>

本项目 SQLite 数据库无自动迁移机制。如果代码中新增了字段，请手动用 DB Browser for SQLite 等工具修改本地 `wechat.db`，或直接删除让程序重建（数据会丢失）。

</details>

<details>
<summary>🔎 支持 Linux / macOS 吗？</summary>

构建脚本和部分系统级依赖（Jintellitype、视频编码）是 Windows 专属的。UI 层面大部分可以跨平台运行，如有需求可自行适配。

</details>

---

## 🧾 开源协议

本项目基于 [MIT License](LICENSE) 开源。

---

## 🙋 联系 & 贡献

- 📝 [GitHub Issues](https://github.com/youonly-once/Wechat-JAVA/issues) — Bug 反馈 & 功能建议
- 💬 QQ 群：**682739021** — 实时讨论
- 🙌 欢迎 Fork → 提 PR

### 类似项目

- [itchat4j](https://github.com/YunzhiYike/itchat4j) — Java 版微信个人号 API，本项目的灵感来源

---

### ⭐ 如果本项目对你有帮助，欢迎给我点个 Star！PR 也随时欢迎～

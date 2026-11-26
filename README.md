# 🧡 Wechat-JAVA · 微信桌面端增强版

[![Stars](https://img.shields.io/github/stars/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/stargazers)
[![Forks](https://img.shields.io/github/forks/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/network/members)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://github.com/youonly-once/Wechat-JAVA/blob/swing/LICENSE)
[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/technologies/downloads/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.3-brightgreen)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-1.4.0-orange)](https://docs.langchain4j.dev/)

**基于微信 Web API + Java Swing 构建的桌面客户端**。保留微信核心收发消息能力的同时，提供 AI 自动回复、防撤回、好友属性监测、群成员分析、定时消息轰炸、群欢迎等多项增强功能。

> 💬 QQ 群讨论：**682739021** · 🌐 [English Version](README-en.md)

---

## ✨ 功能一览

| # | 功能 | 说明 |
|---|------|------|
| 🛡️ | **防撤回** | 拦截文字/图片/语音/视频/文件等消息撤回，支持延迟撤回 |
| 🤖 | **AI 自动回复** | 接入 Ollama / OpenAI / 阿里 DashScope / 通义 等大模型，支持个人 + 群聊 @触发 |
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
│  LangChain4j · Ollama · OpenAI / DashScope                 │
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

## 🤖 AI 自动回复使用说明

### 方式一：本地 Ollama（推荐，免费、离线）

1. 下载并安装 [Ollama](https://ollama.com/)
2. 拉取模型：
   ```bash
   ollama pull qwen3:8b        # 文字模型
   ollama pull llama3.1:8b     # 备选
   ollama pull llava           # 多模态（图片理解）
   ```
3. 确认 `application-*.yml` 中 `langchain4j.ollama.base-url` 指向正确地址
4. 启动 Wechat-JAVA 即可

### 方式二：阿里 DashScope（API 调用）

1. 前往 [DashScope 控制台](https://dashscope.console.aliyun.com/) 获取 API Key
2. 修改 `application.yml` 中 `langchain4j.open-ai.chat-model.api-key` 和 `model-name`
3. 支持模型：qwen3-max-preview / qwen-plus / qwen-turbo 等

### 触发 AI 回复

| 场景 | 触发方式 |
|------|----------|
| 个人聊天 | 对方发消息即触发（需开启自动回复） |
| 群聊 | 需要 @机器人 才触发，避免刷屏 |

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
│   ├── configuration/                         # Spring 配置
│   ├── constant/                              # 常量 & 枚举
│   ├── dto/                                   # 请求/响应 DTO
│   ├── entity/                                # 数据库实体
│   ├── mapper/                                # MyBatis Mapper
│   └── swing/                                 # Swing UI
│       ├── frames/                            #   窗口（登录/主界面/轰炸/配置…）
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

## 📱 部分功能截图（旧版界面）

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

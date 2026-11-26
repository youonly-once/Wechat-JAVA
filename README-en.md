# 🧡 Wechat-JAVA · WeChat Desktop Enhanced Version

[![Stars](https://img.shields.io/github/stars/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/stargazers)
[![Forks](https://img.shields.io/github/forks/youonly-once/Wechat-JAVA?style=social)](https://github.com/youonly-once/Wechat-JAVA/network/members)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](https://github.com/youonly-once/Wechat-JAVA/blob/swing/LICENSE)
[![Java](https://img.shields.io/badge/Java-21-blue)](https://www.oracle.com/java/technologies/downloads/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.3-brightgreen)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-1.4.0-orange)](https://docs.langchain4j.dev/)

**A desktop WeChat client built on the WeChat Web API + Java Swing.** In addition to basic messaging, it packs AI auto-reply, anti-recall, friend attribute monitoring, group member analytics, scheduled message bombing, group welcome, and more.

> 💬 QQ Group: **682739021** · 🇨🇳 [中文说明](README.md)

---

## ✨ Features at a Glance

| # | Feature | Description |
|---|---------|-------------|
| 🛡️ | **Anti-Recall** | Intercepts revoked text / image / voice / video / file messages; supports delayed recall |
| 🤖 | **AI Auto-Reply** | Ollama / OpenAI / DashScope / Tongyi integration, personal + group @mention trigger |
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
│  LangChain4j · Ollama · OpenAI / DashScope                 │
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

## 🤖 AI Auto-Reply Guide

### Option 1: Local Ollama (recommended, free, offline)

1. Install [Ollama](https://ollama.com/)
2. Pull models:
   ```bash
   ollama pull qwen3:8b        # Text model
   ollama pull llama3.1:8b     # Alternative
   ollama pull llava           # Multimodal (image understanding)
   ```
3. Verify `langchain4j.ollama.base-url` points to the right host
4. Start Wechat-JAVA

### Option 2: Alibaba DashScope (API)

1. Get an API Key from the [DashScope console](https://dashscope.console.aliyun.com/)
2. Fill in `langchain4j.open-ai.chat-model.api-key` and `model-name` in `application.yml`
3. Supported models: qwen3-max-preview / qwen-plus / qwen-turbo, etc.

### Trigger Rules

| Scope | How to Trigger |
|-------|----------------|
| 1-on-1 | Any incoming message triggers (auto-reply must be enabled) |
| Group | @mention the bot — prevents flooding the chat |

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
│   ├── configuration/                    # Spring config
│   ├── constant/                         # Constants & enums
│   ├── dto/                              # Request / response DTOs
│   ├── entity/                           # DB entities
│   ├── mapper/                           # MyBatis mappers
│   └── swing/                            # Swing UI
│       ├── frames/                       #   Windows (login / main / bomb / config …)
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

## 📱 Feature Screenshots (older UI)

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

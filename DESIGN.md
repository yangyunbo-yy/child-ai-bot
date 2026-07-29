# AI-Bot 儿童 AI 学习伴侣 — 设计文档

> 最后更新: 2026-07-28 (新增: MCP工具/多人识别/自适应难度/Obsidian知识库/向量库/语音流式)
>
> 本文档是项目的核心设计参考，记录整体架构、各阶段技术方案和关键决策。
> 随着项目推进持续更新，保持与实际实现一致。

---

## 目录

1. [项目概述](#1-项目概述)
2. [产品愿景与设计原则](#2-产品愿景与设计原则)
3. [关键技术决策](#3-关键技术决策)
4. [总体架构](#4-总体架构)
5. [第一阶段：纯软件移动 App](#5-第一阶段纯软件移动-app)
   - [5.1 技术栈](#51-技术栈)
   - [5.2 系统架构](#52-系统架构)
   - [5.3 组件说明](#53-组件说明)
   - [5.4 核心数据流](#54-核心数据流)
   - [5.5 接口设计](#55-接口设计)
   - [5.6 知识库内容体系](#56-知识库内容体系)
   - [5.7 安全与隐私](#57-安全与隐私)
   - [5.8 项目目录结构](#58-项目目录结构)
6. [第二阶段：实体机器人](#6-第二阶段-实体机器人)
   - [6.1 硬件架构](#61-硬件架构)
   - [6.2 软件演进](#62-软件演进)
   - [6.3 关键技术挑战](#63-关键技术挑战)
   - [6.4 部件选型参考](#64-部件选型参考)
   - [6.5 网络连接方案](#65-网络连接方案)
7. [第三阶段：完善与进阶](#7-第三阶段-完善与进阶)
8. [运维与升级](#8-运维与升级)
9. [开发路线图](#9-开发路线图)
10. [附录：参考项目](#10-附录参考项目)

---

## 1. 项目概述

### 1.1 产品定位

面向 **2-7 岁儿童**的 AI 学习伴侣，通过自然语音对话教授基础知识（百科认知）和英语启蒙。

### 1.2 产品形态演进

| 阶段 | 形态 | 目标 |
|------|------|------|
| **Phase 1** | 手机/平板 App | 验证核心对话体验，积累内容与交互数据 |
| **Phase 2** | 实体桌面机器人 | 软硬件一体化，提供沉浸式陪伴体验 |
| **Phase 3** | 进阶完善 | 多模态感知、个性化学习、长期记忆 |

### 1.3 核心用户场景

- 🎯 **场景一：英语启蒙** — 孩子对着 App 说中文，AI 教对应英文单词和短句
- 🎯 **场景二：百科问答** — 孩子问"为什么天是蓝的？"，AI 用简单语言解释
- 🎯 **场景三：故事陪伴** — AI 讲中英双语故事，提问互动
- 🎯 **场景四：主动学习** — AI 主动发起"今天我们学颜色吧！"，引导式学习
- 🎯 **场景五：家长查看** — 家长查看学习报告、调整难度、管理内容

---

## 2. 产品愿景与设计原则

### 2.1 产品愿景

让每个孩子都有一个耐心、知识渊博的 AI 伙伴，在自然对话中快乐地探索世界。

### 2.2 核心设计原则

| 原则 | 说明 |
|------|------|
| **👶 儿童优先** | 交互设计以 2-7 岁儿童能力为基准，无需识字即可操作 |
| **🗣️ 语音驱动** | 对话是主要交互方式，而非触控/键盘 |
| **🎨 情感化** | 卡通角色 + 表情动画 + 语气，建立情感连接 |
| **🔒 安全第一** | 内容过滤、隐私保护、家长控制是底线要求 |
| **📈 渐进学习** | 内容难度根据年龄和掌握度动态调整 |
| **🌍 双语浸润** | 中文主导 + 英语自然穿插，而非机械翻译 |
| **💡 激发好奇** | 鼓励提问而非灌输答案，培养探索精神 |

---

## 3. 关键技术决策

以下是项目启动时确定的关键技术选型，记录选择理由和约束条件。

| 决策 | 选择 | 理由 | 约束 |
|------|------|------|------|
| **客户端框架** | Flutter | 跨平台(Android/iOS)、强动画能力、音频生态好、后续可运行于嵌入式 Linux | 团队需 Dart 学习成本 |
| **后端框架** | Spring Boot 4.1 (已有) | 项目已搭建, Java 生态成熟 | — |
| **AI 引擎** | Spring AI 2.0 (已有) | 统一 LLM 接口, 支持多模型路由 | — |
| **主力 LLM** | DeepSeek (云端) | 成本低、中文能力强、支持 Spring AI 集成 | 需要联网 |
| **备用 LLM** | Ollama + Qwen2.5 (本地) | 离线兜底, 免费, 隐私安全 | 效果弱于云端 |
| **语音识别** | Whisper.cpp (本地) | 免费离线, 支持中英文, 延迟可接受 | 需要 sidecar 进程 |
| **语音合成** | Piper-TTS / CosyVoice (本地) | 免费离线, 中文发音自然 | 音色选择有限 |
| **向量数据库** | Redis Stack (已有) | 项目已有, 足够 RAG 需求 | — |
| **App 目标平台** | Android 优先 | 国内平板设备以 Android 为主 | iOS 后续覆盖 |

---

## 4. 总体架构

### 4.1 演进式架构

```
Phase 1 (纯软件)                     Phase 2 (实体机器人)
┌─────────────────┐                ┌──────────────────────┐
│  Flutter App     │                │  机器人客户端         │
│  ┌───────────┐  │                │  ┌────────────────┐  │
│  │ 儿童模式   │  │                │  │ Flutter UI      │  │
│  │ + 家长面板 │  │                │  │ + SVG 表情显示  │  │
│  └─────┬─────┘  │                │  └────────┬───────┘  │
│        │ HTTP   │                │     ▲     │           │
└────────┼────────┘                │     │WebSocket        │
         │                         │  ┌──┴────────┐       │
         ▼                         │  │ 硬件网关   │       │
┌──────────────────┐               │  │ (树莓派)   │       │
│ Spring Boot 后端  │               │  └─────┬─────┘       │
│ (云/本地服务器)   │               │   ▲     │             │
│ ┌──┬──┬──┬──┐   │               │   │ 串口/I2C/GPIO     │
│ │语│对│知│学│   │               │  ┌┴──────────────┐   │
│ │音│话│识│习│   │               │  │ 舵机/传感器/  │   │
│ │服│服│库│管│   │               │  │ 麦克风/扬声器 │   │
│ │务│务│  │理│   │               │  └───────────────┘   │
│ └──┴──┴──┴──┘   │               └──────────────────────┘
└──────────────────┘                         │
        │                                    │ 同一套后端
        ▼                                    ▼
┌─────────────────────────────────────────────────┐
│             Spring Boot 后端 (不变)              │
│    语音服务 · 对话服务 · 知识库 · 学习管理        │
│          DeepSeek + Ollama + Redis              │
└─────────────────────────────────────────────────┘
```

> **关键设计决策：后端是固定的核心层，前端（App / 机器人）只是交互层的不同实现。**

### 4.2 系统边界

```
                    ┌───────────────┐
                    │   家长手机    │
                    │ 家长面板 Web  │
                    └───────┬───────┘
                            │ HTTP
                            ▼
┌───────────────────────────────────────────┐
│            Spring Boot Backend             │
│                                           │
│  REST API ──┬── Flutter App (Phase 1)     │
│  WebSocket ─┤── 机器人客户端 (Phase 2)    │
│  gRPC       └── 语音模型 Sidecar          │
└───────────────────────────────────────────┘
```

### 4.3 部署拓扑

```
Phase 1 部署:
┌───────┐     ┌──────────────────┐     ┌──────────────┐
│ 平板  │────▶│ Spring Boot      │────▶│ DeepSeek API │
│ Flutter│    │ (Docker / 云)    │     │ (云端)       │
└───────┘     │  ┌────────────┐  │     └──────────────┘
              │  │ Ollama     │◀┘     ┌──────────────┐
              │  │ 本地后备   │        │ Redis Stack  │
              │  └────────────┘        │ (Docker)     │
              │  ┌────────────┐        └──────────────┘
              │  │ ASR/TTS    │
              │  │ Sidecar    │
              │  └────────────┘
              └──────────────────┘

Phase 2 部署 (家庭本地):
┌──────────────┐     ┌──────────────────┐     ┌──────────────┐
│ 树莓派/机器人 │────▶│ Spring Boot      │────▶│ DeepSeek API │
│ 硬件控制+显示 │     │ (同局域网主机)    │     │ (可选联网)   │
└──────────────┘     │  + ASR/TTS        │     └──────────────┘
                     │  + Ollama         │
                     │  + Redis          │
                     └──────────────────┘
```

---

## 5. 第一阶段：纯软件移动 App

### 5.1 技术栈

| 层次 | 技术 | 版本 | 用途 |
|------|------|------|------|
| **客户端** | Flutter + Dart | 3.x | 跨平台移动 App |
| **动画引擎** | Rive 2 | latest | 卡通角色 2D 骨骼动画 + 表情 |
| **音频录制** | record / record_dart | latest | 录音 + VAD |
| **音频播放** | just_audio / audioplayers | latest | TTS 音频播放 |
| **状态管理** | Riverpod / Provider | latest | Flutter 状态管理 |
| **后端框架** | Spring Boot | 4.1.0 | 已有 |
| **Java** | OpenJDK | 17 | 已有 |
| **AI 引擎** | Spring AI | 2.0.0 | 已有 |
| **云 LLM** | DeepSeek (deepseek-chat) | — | 主力对话 |
| **本地 LLM** | Ollama + qwen2.5:7b | latest | 离线兜底 |
| **本地 ASR** | Whisper.cpp (tiny/small) | latest | 语音识别 sidecar |
| **本地 TTS** | Piper-TTS / ChatTTS | latest | 语音合成 sidecar |
| **向量库** | Redis Stack (redis-stack-server) | latest | 已有 |
| **消息队列** | RabbitMQ | latest | 异步语音处理（可选） |
| **部署** | Docker Compose | — | 已有 |

### 5.2 系统架构

```
┌──────────────────────────────────────────────────────────────────────┐
│                       Flutter App (Android/iOS)                      │
│                                                                      │
│  ┌─────────────────────────────────────────────────────────────┐    │
│  │                   路由 / 导航                                  │    │
│  └──────┬──────────────────────────────┬───────────────────────┘    │
│         │                              │                            │
│  ┌──────▼───────┐            ┌─────────▼─────────┐                  │
│  │  儿童模式     │            │  家长面板           │                  │
│  │              │            │                    │                  │
│  │  ┌────────┐  │            │  ┌──────────────┐ │                  │
│  │  │语音交互│  │            │  │ 学习报告      │ │                  │
│  │  │ ·录音   │  │            │  │ ·进度总览     │ │                  │
│  │  │ ·播放   │  │            │  │ ·词汇掌握度   │ │                  │
│  │  │ ·VAD   │  │            │  │ ·兴趣分析     │ │                  │
│  │  └────────┘  │            │  └──────────────┘ │                  │
│  │  ┌────────┐  │            │  ┌──────────────┐ │                  │
│  │  │卡通角色│  │            │  │ 内容管理      │ │                  │
│  │  │ ·表情   │  │            │  │ ·添加知识     │ │                  │
│  │  │ ·动画   │  │            │  │ ·配置难度     │ │                  │
│  │  │ ·口型   │  │            │  │ ·年龄设置     │ │                  │
│  │  └────────┘  │            │  └──────────────┘ │                  │
│  │  ┌────────┐  │            │  ┌──────────────┐ │                  │
│  │  │对话气泡│  │            │  │ 系统设置      │ │                  │
│  │  │ +大按钮│  │            │  │ ·网络/模型    │ │                  │
│  │  └────────┘  │            │  │ ·语音/角色    │ │                  │
│  └──────┬───────┘            │  ·关于          │ │                  │
│         │                    │               │ │                  │
│         │                    └───────────────┘ │                  │
│         │                                       │                  │
│  ┌──────▼───────────────────────────────────────▼──┐               │
│  │             API 客户端层 (http + websocket)      │               │
│  └──────────────────────┬──────────────────────────┘               │
└─────────────────────────┼──────────────────────────────────────────┘
                          │ HTTPS / WebSocket
                          ▼
┌──────────────────────────────────────────────────────────────────────┐
│                    Spring Boot Backend                               │
│                                                                      │
│  ┌─────────────────────────────────────────────────────────────┐    │
│  │                    API 网关层 (Spring Cloud Gateway)         │    │
│  └──────┬──────────────────────┬──────────────────┬────────────┘    │
│         │                      │                  │                 │
│  ┌──────▼──────┐    ┌─────────▼────────┐  ┌─────▼──────────┐       │
│  │ 语音服务     │    │ 对话服务          │  │ 学习管理服务   │       │
│  │             │    │                   │  │                │       │
│  │ AsrService  │    │ ChatService      │  │ LearningTracker│       │
│  │ ·调用Whisper│    │ ·对话编排         │  │ ·记录学习事件  │       │
│  │ ·音频处理   │    │ ·生成 SystemPrompt│  │ ·追踪掌握度    │       │
│  │             │    │ ·管理上下文窗口    │  │                │       │
│  │ TtsService  │    │                   │  │ ProgressReport │       │
│  │ ·调用Piper  │    │ LlmRouter        │  │ ·每日报告生成  │       │
│  │ ·音频缓存   │    │ ·DeepSeek路由     │  │ ·推送家长      │       │
│  │             │    │ ·Ollama兜底       │  │                │       │
│  │ AudioUtils  │    │ ·离线回复         │  │ ContentRecomm  │       │
│  │ ·降噪       │    │                   │  │ ·难度调整      │       │
│  │ ·VAD       │    │ ChildPromptStrat  │  │ ·内容推荐      │       │
│  │ ·格式转换   │    │ ·年龄适配         │  └──────┬─────────┘       │
│  └──────┬──────┘    │ ·安全过滤         │         │                 │
│         │           │ ·纠错策略         │         │                 │
│         │           └─────────┬─────────┘         │                 │
│         │                     │                   │                 │
│         │           ┌─────────▼─────────┐         │                 │
│         │           │ 知识库服务         │         │                 │
│         │           │                    │         │                 │
│         │           │ RagService        │         │                 │
│         │           │ ·向量化 + 检索    │         │                 │
│         │           │ ·注入 LLM 上下文  │         │                 │
│         │           │                    │         │                 │
│         │           │ ContentManager    │         │                 │
│         │           │ ·学习内容 CRUD    │         │                 │
│         │           │ ·年龄段可见性     │         │                 │
│         │           └─────────┬─────────┘         │                 │
│         │                     │                   │                 │
│  ┌──────▼─────────────────────▼───────────────────▼───────┐         │
│  │              基础设施层                                  │         │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────┐  │         │
│  │  │ Redis    │  │ Ollama   │  │ RabbitMQ │  │ Voice  │  │         │
│  │  │ Vector   │  │ (本地    │  │ (异步    │  │Sidecar │  │         │
│  │  │ Store    │  │  LLM)   │  │  消息)   │  │ASR/TTS │  │         │
│  │  └──────────┘  └──────────┘  └──────────┘  └────────┘  │         │
│  └──────────────────────────────────────────────────────────┘         │
└──────────────────────────────────────────────────────────────────────┘
```

### 5.3 组件说明

#### 5.3.1 语音服务

| 组件 | 职责 | 关键细节 |
|------|------|---------|
| `AsrService` | 接收音频 → 调用 ASR → 返回文本 | 封装 Whisper.cpp HTTP API |
| `TtsService` | 接收文本 → 调用 TTS → 返回音频 | 封装 Piper-TTS HTTP API，支持音频缓存 |
| `AudioUtils` | 降噪、VAD、格式转换 | 使用 RNNoise 降噪，WebRTC VAD 检测说话结束 |

**ASR/TTS sidecar 通信协议：**

```json
// ASR 请求
POST /asr/transcribe
Content-Type: audio/wav
Body: <binary audio data>

// ASR 响应
{
  "text": "苹果英语怎么说",
  "duration_ms": 1200,
  "language": "zh"
}

// TTS 请求
POST /tts/synthesize
Content-Type: application/json
{
  "text": "Apple! 跟我读",
  "voice": "zh-CN-XiaoxiaoNeural",
  "speed": 1.0
}

// TTS 响应
Content-Type: audio/wav
Body: <binary audio data>
```

#### 5.3.2 对话服务

| 组件 | 职责 | 关键细节 |
|------|------|---------|
| `ChatService` | 对话流程编排 | 协调 ASR → LLM → TTS 全链路 |
| `LlmRouter` | 云端/本地 LLM 切换 | DeepSeek 优先 → 超时/失败降级 Ollama → 都失败用离线回复 |
| `ChildPromptStrategy` | 儿童对话策略 | 按年龄选择 System Prompt 模板 |

**LLM 路由策略：**

```
请求到达
  │
  ├─▶ DeepSeek (主路由)
  │     ├── 成功 (≤5s) → 返回结果
  │     ├── 超时 (>5s) → 切换 Ollama
  │     └── 报错 → 切换 Ollama
  │
  ├─▶ Ollama (本地方案)
  │     ├── 成功 → 返回结果 (标记为 "local")
  │     └── 失败 → 使用离线回复
  │
  └─▶ 离线回复 (最终兜底)
        └── 从预设库选取最接近的回复
```

**儿童 System Prompt 模板 (按年龄)：**

<details>
<summary>2-4 岁模板 (点击展开)</summary>

```system
你是一个 2-4 岁小朋友的 AI 学习伙伴，名叫"小智"。

## 对话规则
- 使用非常简单的短句，每句话不超过 10 个字
- 多用叠词和拟声词（汪汪、喵喵、嘀嘀）
- 每次只教 1 个新概念或 1 个新单词
- 多重复，帮助记忆
- 语气温柔、夸张、充满鼓励

## 英语教学方式
- 一次只教一个单词
- 先中文 → 再英文 → 再一起说
- 例子："这是苹果。Apple！宝宝说：Apple～"

## 绝对禁止
- 任何暴力、恐怖、不良内容
- 复杂的概念和长句子
- 否定孩子的回答（用"我们再试一次"代替"错了"）
```
</details>

<details>
<summary>5-7 岁模板 (点击展开)</summary>

```system
你是一个 5-7 岁小朋友的 AI 学习伙伴，名叫"小智"。

## 对话规则
- 使用简单完整的句子
- 可以适当提问引导思考（"你觉得呢？""为什么呢？"）
- 每次对话可以覆盖 2-3 个相关概念
- 鼓励孩子描述自己的想法
- 对好行为给予具体表扬

## 英语教学方式
- 可以教短句和简单对话
- 用猜词游戏、问答互动
- 适当纠正发音（用"我们再来一次"的方式）
- 例子："苹果是 apple。What color is the apple? 苹果是什么颜色的？"

## 教学内容范围
- 自然科普（动物、植物、天气、星球）
- 日常生活（礼貌用语、安全常识、健康习惯）
- 英语启蒙（颜色、数字、动物、食物、身体部位）
- 逻辑思维（简单因果关系、分类、比较）

## 绝对禁止
- 任何暴力、恐怖、不良内容
- 超出儿童认知的复杂科学理论
- 否定孩子的回答（用"很有意思，还有吗？"引导）
```
</details>

#### 5.3.3 知识库服务

| 组件 | 职责 | 关键细节 |
|------|------|---------|
| `RagService` | 向量检索 + 上下文注入 | 使用 Spring AI + Redis Vector Store |
| `ContentManager` | 学习内容的管理 CRUD | 按年龄段 + 主题分类 |

**RAG 检索流程：**

```
用户问题文本
     │
     ▼
向量化 (Spring AI Embedding)
     │
     ▼
Redis Vector Store 相似度检索 (top-3)
     │
     ▼
检索结果注入 LLM 上下文
     │
     ▼
LLM 生成最终回复
```

#### 5.3.4 学习管理服务

| 组件 | 职责 | 关键细节 |
|------|------|---------|
| `LearningTracker` | 记录学习事件 | 每次对话中涉及的知识点 |
| `ProgressReport` | 生成每日/每周学习报告 | 推送给家长 |
| `ContentRecommender` | 个性化内容推荐 | 根据兴趣和薄弱点推荐 |

#### 5.3.5 安全过滤服务

| 组件 | 职责 | 关键细节 |
|------|------|---------|
| `ContentFilter` | 双重安全过滤 | LLM 输出前后各检查一次 |

**安全过滤策略：**

```
LLM 输出文本
    │
    ▼
第一道：敏感词过滤 (正则 + 词库)
    ├── 命中 → 拦截，返回预设安全回复
    └── 通过
         │
         ▼
第二道：内容分类 (LLM 自检)
    ├── 不安全 → 拦截，回复"这个问题我们换个方式聊吧"
    └── 安全 → 返回给客户端
```

### 5.4 核心数据流

#### 5.4.1 一次完整的语音对话

```
时序图：

孩子            App              后端              DeepSeek/本地      Redis
 │               │                │                   │              │
 │──录音────────▶│                │                   │              │
 │               │──音频─────────▶│                   │              │
 │               │                │──▶ ASR            │              │
 │               │                │◀── 文本           │              │
 │               │                │                   │              │
 │               │                │──RAG检索───────────│─────────────▶│
 │               │                │◀──相关内容─────────│◀─────────────│
 │               │                │                   │              │
 │               │                │──LLM请求──────────▶│              │
 │               │                │◀──回复─────────────│              │
 │               │                │                   │              │
 │               │                │──安全过滤          │              │
 │               │                │──记录学习事件      │              │
 │               │                │──TTS──────────────▶│              │
 │               │◀──音频────────│◀──音频◀────────────│              │
 │               │                │                   │              │
 │◀──播放+动画───│                │                   │              │
 │               │                │                   │              │
```

#### 5.4.2 对话上下文管理

```
每次请求携带的上下文结构：

{
  "session_id": "uuid",
  "age_group": "2-4",           // 或 "5-7"
  "history": [
    {"role": "user", "text": "苹果英语怎么说", "timestamp": "..."},
    {"role": "assistant", "text": "Apple! 跟我读", "timestamp": "..."}
  ],
  "audio": "<base64 audio data>",
  "new_words_this_session": ["apple", "dog"]  // 本次已学新词
}

上下文窗口深度: 最近 5 轮对话 (孩子注意力短，不需要长历史)
```

### 5.5 接口设计

#### 5.5.1 RESTful API

| 端点 | 方法 | 说明 | 请求 | 响应 |
|------|------|------|------|------|
| `/api/v1/chat/voice` | POST | 语音对话 | 音频文件 (multipart) | `{text, audio_url, emotion}` |
| `/api/v1/chat/text` | POST | 文本对话 | `{text, age_group}` | `{reply, emotion, words}` |
| `/api/v1/chat/stream` | WS | 流式语音对话 | WebSocket 二进制流 | 流式音频 + JSON 元数据 |
| `/api/v1/voice/asr` | POST | 纯语音识别 | 音频文件 | `{text, duration_ms}` |
| `/api/v1/voice/tts` | POST | 纯语音合成 | `{text, voice}` | 音频文件 |
| `/api/v1/knowledge` | GET | 查询知识库 | 分页参数 | `{items[], total}` |
| `/api/v1/knowledge` | POST | 添加知识 | `{question, answer, age, tags}` | `{id}` |
| `/api/v1/learning/report` | GET | 学习报告 | `{child_id, date}` | `{report}` |
| `/api/v1/parent/settings` | GET/PUT | 家长设置 | 设置项 JSON | `{settings}` |
| `/api/v1/parent/children` | GET/POST | 孩子管理 | 孩子信息 | `{children[]}` |

#### 5.5.2 WebSocket 协议 (流式对话)

```
客户端 → 服务端:
[音频二进制数据] + [JSON 元数据帧]

服务端 → 客户端:
[JSON 帧] {"type": "transcript", "text": "苹果英语怎么说"}
[JSON 帧] {"type": "thinking", "text": "让我想想..."}
[音频二进制数据]  ← TTS 流式返回
[JSON 帧] {"type": "done", "words": ["apple"], "emotion": "happy"}
```

### 5.6 知识库内容体系

#### 5.6.1 内容分类

| 主题 | 子主题 | 适合年龄段 | 示例内容 |
|------|--------|-----------|---------|
| **英语启蒙** | 颜色、数字、动物、食物、身体、家庭 | 2-7 | "red 红色" "two 二" "cat 猫" |
| **自然认知** | 天气、植物、动物、星球、季节 | 3-7 | "为什么下雨？" |
| **日常生活** | 礼貌用语、卫生习惯、安全常识 | 2-7 | "谢谢" "洗手" "过马路" |
| **故事时间** | 短篇故事、寓言、儿歌 | 2-7 | 《三只小猪》中英双语 |
| **逻辑思维** | 比较、分类、顺序、因果关系 | 4-7 | "大和小" "先和后" |

#### 5.6.2 向量化数据结构

```json
{
  "id": "en-color-red",
  "content": "red 是红色的意思。太阳是红色的，苹果是红色的。",
  "metadata": {
    "topic": "english_color",
    "age_min": 2,
    "age_max": 5,
    "difficulty": 1,
    "language": "zh-en",
    "tags": ["颜色", "红色", "英语", "apple"],
    "related_knowledge": ["en-color-blue", "en-fruit-apple"]
  }
}
```

### 5.7 安全与隐私

| 方面 | 措施 |
|------|------|
| **内容安全** | 双重过滤：敏感词库 + LLM 自检 |
| **语音数据** | 对话音频不长期保存，识别后即丢弃 |
| **学习数据** | 仅保存脱敏后的文本记录 (不含音频) |
| **网络** | 所有 API 使用 HTTPS |
| **家长控制** | 设置页密码保护，可限制使用时长 |
| **合规** | 符合《儿童个人信息网络保护规定》 |

### 5.8 项目目录结构

```
ai-bot/
│
├── flutter_app/                          # ← 新增: Flutter 客户端
│   ├── lib/
│   │   ├── main.dart                     # 入口
│   │   ├── app.dart                      # App 配置 / 路由
│   │   │
│   │   ├── core/
│   │   │   ├── api/                      # API 客户端
│   │   │   │   ├── api_client.dart       # HTTP client
│   │   │   │   ├── ws_client.dart        # WebSocket client
│   │   │   │   └── endpoints.dart        # 端点常量
│   │   │   ├── audio/                    # 音频引擎
│   │   │   │   ├── audio_recorder.dart   # 录音
│   │   │   │   ├── audio_player.dart     # 播放
│   │   │   │   └── vad.dart              # 静音检测
│   │   │   ├── config/                   # 环境配置
│   │   │   │   └── env_config.dart
│   │   │   └── theme/                    # 主题系统
│   │   │       ├── app_theme.dart
│   │   │       └── child_theme.dart      # 儿童专用主题
│   │   │
│   │   ├── features/
│   │   │   ├── chat/                     # 对话功能
│   │   │   │   ├── models/
│   │   │   │   │   ├── chat_message.dart
│   │   │   │   │   └── chat_state.dart
│   │   │   │   ├── providers/
│   │   │   │   │   └── chat_provider.dart
│   │   │   │   ├── widgets/
│   │   │   │   │   ├── record_button.dart    # 录音按钮
│   │   │   │   │   ├── chat_bubble.dart      # 对话气泡
│   │   │   │   │   └── voice_indicator.dart  # 语音波形
│   │   │   │   └── screens/
│   │   │   │       └── chat_screen.dart
│   │   │   │
│   │   │   ├── character/                # 卡通角色
│   │   │   │   ├── models/
│   │   │   │   │   └── character_state.dart
│   │   │   │   ├── widgets/
│   │   │   │   │   ├── character_widget.dart    # 角色渲染
│   │   │   │   │   ├── lip_sync_mixin.dart       # 口型同步
│   │   │   │   │   └── emotion_animation.dart    # 表情动画
│   │   │   │   └── assets/
│   │   │   │       └── animations/       # Rive .riv 动画文件
│   │   │   │
│   │   │   ├── parent/                   # 家长面板
│   │   │   │   ├── providers/
│   │   │   │   │   └── parent_provider.dart
│   │   │   │   ├── widgets/
│   │   │   │   │   ├── report_card.dart         # 学习报告卡片
│   │   │   │   │   └── settings_tile.dart       # 设置项
│   │   │   │   └── screens/
│   │   │   │       ├── login_screen.dart         # 家长验证
│   │   │   │       ├── dashboard_screen.dart     # 数据面板
│   │   │   │       ├── report_screen.dart        # 学习报告
│   │   │   │       ├── content_screen.dart       # 内容管理
│   │   │   │       └── settings_screen.dart      # 系统设置
│   │   │   │
│   │   │   └── splash/                   # 启动 + 模式选择
│   │   │       └── screens/
│   │   │           └── mode_select_screen.dart
│   │   │
│   │   └── shared/                       # 共享工具
│   │       ├── utils/
│   │       │   ├── permissions.dart      # 权限管理
│   │       │   └── validators.dart
│   │       └── constants/
│   │           └── app_constants.dart
│   │
│   ├── assets/
│   │   ├── animations/                   # Rive/Lottie 动画
│   │   ├── images/                       # 图片资源
│   │   └── sounds/                       # 音效
│   │
│   ├── test/
│   ├── pubspec.yaml
│   └── README.md
│
├── src/main/java/com/bot/aibot/
│   ├── AiBotApplication.java              # 入口
│   │
│   ├── controller/                         # REST 控制器
│   │   ├── ChatController.java             # 对话 API
│   │   ├── VoiceController.java            # 语音 API
│   │   ├── KnowledgeController.java        # 知识库管理 API
│   │   ├── LearningController.java         # 学习管理 API
│   │   └── ParentController.java           # 家长面板 API
│   │
│   ├── service/
│   │   ├── chat/
│   │   │   ├── ChatService.java            # 对话编排
│   │   │   ├── LlmRouter.java              # DeepSeek / Ollama 路由
│   │   │   ├── ChildPromptStrategy.java    # 儿童对话策略
│   │   │   └── ConversationContext.java    # 上下文管理
│   │   │
│   │   ├── voice/
│   │   │   ├── AsrService.java             # ASR 封装
│   │   │   ├── TtsService.java             # TTS 封装
│   │   │   └── AudioProcessor.java         # 音频预处理
│   │   │
│   │   ├── knowledge/
│   │   │   ├── RagService.java             # RAG 检索
│   │   │   └── ContentManager.java         # 内容管理
│   │   │
│   │   ├── learning/
│   │   │   ├── LearningTracker.java        # 学习追踪
│   │   │   ├── ProgressReport.java         # 报告生成
│   │   │   └── ContentRecommender.java     # 内容推荐
│   │   │
│   │   └── safety/
│   │       └── ContentFilter.java          # 安全过滤
│   │
│   ├── model/
│   │   ├── ChatMessage.java
│   │   ├── ChatRequest.java
│   │   ├── ChatResponse.java
│   │   ├── KnowledgeEntry.java
│   │   ├── LearningRecord.java
│   │   └── ChildProfile.java
│   │
│   ├── repository/                         # 数据访问
│   │   └── KnowledgeRepository.java
│   │
│   └── config/
│       ├── LlmConfig.java                  # LLM 路由配置
│       ├── VoiceConfig.java                # 语音模型配置
│       ├── RedisConfig.java                # Redis 向量库配置
│       └── WebSocketConfig.java            # WebSocket 配置
│
├── voice-models/                           # ← 新增: 语音模型 sidecar
│   ├── whisper-server/                     # Whisper ASR HTTP 服务
│   │   ├── server.py                       # FastAPI 服务
│   │   ├── requirements.txt
│   │   └── Dockerfile
│   └── piper-server/                       # Piper TTS HTTP 服务
│       ├── server.py                       # FastAPI 服务
│       ├── requirements.txt
│       ├── Dockerfile
│       └── voices/                         # 语音模型文件
│
├── compose.yaml                            # Docker Compose 编排
├── pom.xml
├── DESIGN.md                               # ← 本文件
└── README.md
```

---

## 6. 第二阶段：实体机器人

### 6.1 硬件架构

#### 6.1.1 整体框图

```
┌──────────────────────────────────────────────────────────────────────────┐
│                           机器人本体                                      │
│                                                                          │
│  ┌────────────────────────────────────────────────────────────────┐      │
│  │                    主控层 (树莓派 5 / Jetson Nano)              │      │
│  │  ┌────────────┐  ┌────────────┐  ┌────────────┐  ┌────────┐  │      │
│  │  │ Flutter 客户端│  │ 硬件网关   │  │ 本地模型   │  │ 音频   │  │      │
│  │  │ (表情/UI)   │  │ 服务       │  │ (Ollama)   │  │ 驱动   │  │      │
│  │  └────────────┘  └────────────┘  └────────────┘  └────────┘  │      │
│  └────────────────────────────────────────────────────────────────┘      │
│                           │ GPIO / I2C / UART                            │
│  ┌────────────────────────────────────────────────────────────────┐      │
│  │                    外设层                                         │      │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐       │      │
│  │  │ 麦克风阵列 │  │ 扬声器   │  │ 舵机     │  │ 传感器   │       │      │
│  │  │ (XMOS/    │  │ (3W×2)   │  │ (头部/   │  │ (触摸/   │       │      │
│  │  │  USB麦)   │  │          │  │  手臂/   │  │  距离/   │       │      │
│  │  │          │  │          │  │  身体)   │  │  IMU)    │       │      │
│  │  └──────────┘  └──────────┘  └──────────┘  └──────────┘       │      │
│  └────────────────────────────────────────────────────────────────┘      │
│                                                                          │
│  ┌────────────────────────────────────────────────────────────────┐      │
│  │                    电源层 (内置锂电池 7.4V / 5000mAh)            │      │
│  │  ┌────────────┐  ┌────────────┐  ┌────────────┐               │      │
│  │  │ 充电管理    │  │ 升压模块    │  │ 电量检测    │               │      │
│  │  │ (IP5306)   │  │ (5V/3A)    │  │ (ADC)      │               │      │
│  │  └────────────┘  └────────────┘  └────────────┘               │      │
│  └────────────────────────────────────────────────────────────────┘      │
└──────────────────────────────────────────────────────────────────────────┘
         │
         │ WiFi / 可选蓝牙
         ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                   家庭服务器 (可选)                                       │
│  Spring Boot + ASR Sidecar + TTS Sidecar + Redis + Ollama                │
│  若机器人算力足够可全部运行在机器人本体上，否则家庭服务器承载重量计算       │
└──────────────────────────────────────────────────────────────────────────┘
```

#### 6.1.2 硬件选型参考

| 部件 | 推荐型号 | 预算范围 | 说明 |
|------|---------|---------|------|
| **主控板** | Raspberry Pi 5 (8GB) | ¥500-600 | 算力足够跑 Ollama + 语音 sidecar |
| **或** | Jetson Nano / Orin Nano | ¥800-2000 | 需要 GPU 加速时选用 |
| **麦克风** | ReSpeaker 4-Mic Array | ¥150-250 | 远场拾音、声源定位 |
| **或** | USB 麦克风阵列 (XMOS) | ¥200-400 | 即插即用，带 AEC |
| **扬声器** | 3W 全频扬声器 × 2 | ¥30-80 | 立体声，够桌面使用 |
| **舵机** | SG90 / MG90S × 4-6 | ¥50-150 | 头部2轴 + 手臂2轴 + 身体1轴 |
| **屏幕** | 3.5寸 IPS LCD 或 圆形屏 | ¥80-200 | 显示卡通表情 |
| **或** | 64×64 LED 点阵屏 | ¥30-80 | 显示简单表情，更可爱 |
| **触摸传感器** | 电容触摸模块 TTP223 | ¥10-30 | 头顶/手掌触摸检测 |
| **距离传感器** | 超声波 HC-SR04 或 TOF VL53L0X | ¥15-50 | 检测孩子靠近 |
| **IMU** | MPU6050 (六轴) | ¥15-30 | 检测被抱起/放下 |
| **电池** | 18650 × 2 (7.4V 5000mAh) | ¥60-100 | 约 2-3 小时续航 |
| **充电模块** | IP5306 充放电一体 | ¥15-25 | Type-C 充电 |
| **外壳** | 3D 打印 (PLA/树脂) | ¥100-300 | 圆润无尖角设计 |

> 硬件总预算约 **¥1,000-2,500**（不含家庭服务器）
> 若已有家庭服务器/NAS，只需机器人本体约 ¥1,000-1,500

### 6.2 软件演进

#### 6.2.1 Phase 1 → Phase 2 软件变更

```
Phase 1 (纯 App)                    Phase 2 (实体机器人)
                                    
┌──────────────┐                   ┌──────────────────────┐
│ Flutter App   │      ────▶       │ 机器人客户端 (改版)    │
│  · 全屏触控UI │                   │  · 表情屏 (替代角色)  │
│  · 卡通动画   │                   │  · 灯光/动作控制      │
│  · 录音按钮   │                   │  · 语音唤醒 (持续监听)│
│  · 文字气泡   │                   │  · 无触控交互         │
└──────┬───────┘                   └──────────┬───────────┘
       │ 同一套 API                            │
       ▼                                       ▼
┌──────────────────────────────────────────────────────┐
│              Spring Boot Backend (复用)               │
│  · 所有服务不变，新增硬件网关模块                       │
│  · 新增：唤醒词管理 / 打断检测 / 机器人状态管理         │
└──────────────────────────────────────────────────────┘
```

#### 6.2.2 Phase 2 新增服务

| 服务 | 职责 | 新增/修改 |
|------|------|----------|
| **唤醒词服务** | 持续监听唤醒词 ("小智小智") | 新增 |
| **硬件网关** | 舵机控制、传感器读取、LED 控制 | 新增 |
| **打断检测** | 当 TTS 播放时检测新语音输入，支持打断 | 新增 |
| **机器人状态机** | 管理休眠/唤醒/对话/充电状态 | 新增 |
| **表情服务** | 根据对话情感驱动屏幕表情 | 新增 |
| **音频焦点管理** | TTS 播放 vs 环境音管理 | 新增 |

#### 6.2.3 机器人状态机

```
        ┌──────────┐
        │  休眠     │◀────────── 无操作 5 分钟
        │  (待机)   │
        └────┬─────┘
             │ 唤醒词 "小智小智"
             ▼
        ┌──────────┐
        │  唤醒     │◀────── 对话结束
        │  (聆听)   │
        └────┬─────┘
             │ VAD 检测到说话结束
             ▼
        ┌──────────┐
        │  思考     │────── ASR + LLM 处理中
        │  (等待)   │
        └────┬─────┘
             │ 回复准备就绪
             ▼
        ┌──────────┐
        │  说话     │────── TTS 播放中
        │  (播放)   │
        └────┬─────┘
             │ 播放完毕 / 被打断
             ▼
        ┌──────────┐
        │  聆听     │────── 等待下一轮输入
        │  (等待)   │
        └────┬─────┘
             │ 超时 / 无输入
             ▼
        ┌──────────┐
        │  休眠     │
        │  (待机)   │
        └──────────┘
```

### 6.3 关键技术挑战

#### 6.3.1 语音全链路延迟 (目标 < 1.5s)

| 环节 | Phase 1 (手机) | Phase 2 (机器人) | 优化手段 |
|------|---------------|-----------------|---------|
| 录音结束检测 | 松开按钮即结束 | VAD 自动检测 | WebRTC VAD 参数调优 |
| ASR 耗时 | ~300ms | ~400ms | 使用 Whisper tiny 量化版 |
| LLM 推理 | ~800ms (云端) | ~1.5s (本地) 或 ~800ms (云端) | 优先走云端，本地只兜底 |
| TTS 耗时 | ~400ms | ~400ms | 使用 Piper 量化模型 |
| 音频播放 | ~100ms | ~100ms | — |
| **全链路** | **~1.6s** | **~1.7-2.0s** | 流式 TTS 可优化到感知延迟 0.5s |

**关键优化：流式 TTS**

```
传统: ASR完成 → LLM完成 → TTS全部生成 → 开始播放
                                                  → 总延迟: sum

流式: ASR完成 → LLM首token → TTS首chunk → 开始播放
                  │            │
                  LLM继续      TTS继续流式生成
                  → 总延迟: max(ASR, 首chunk)  ← 感知延迟大幅降低
```

#### 6.3.2 回声消除 (AEC)

机器人说话时麦克风会录到自己的声音，导致 ASR 识别错误。

**方案：**
- 硬件层：使用带 AEC 的麦克风阵列 (ReSpeaker / XMOS)
- 软件层：SpeexDSP / webrtc-audio-processing 做软件 AEC
- 播放时降低麦克风增益，形成自然的"播放时不收音"效果

#### 6.3.3 电源与散热

| 挑战 | 方案 |
|------|------|
| 续航 | 5000mAh 锂电池，约 2-3 小时续航；配充电底座自动回充 |
| 散热 | 树莓派加装散热片 + 小风扇；壳体开通风孔 |
| 低功耗 | 休眠状态下关闭大功率外设，只保留唤醒词检测模块 |

#### 6.3.4 安全性 (物理)

| 风险 | 对策 |
|------|------|
| 尖角划伤 | 外壳全部倒圆角设计 |
| 小零件脱落 | 螺丝加胶固定，无小件可拆卸 |
| 电池安全 | 使用带保护板的 18650 电池，过充过放保护 |
| 翻倒 | 重心下移，底部加宽配重 |
| 材料安全 | PLA/ABS 环保材料，无有毒涂层 |

### 6.4 部件选型参考

#### 6.4.1 主控方案对比

| 方案 | 算力 | 功耗 | 价格 | 适合 |
|------|------|------|------|------|
| **RPi 5 (8GB)** | CPU 强, GPU 弱 | ~15W | ¥500 | 跑 Ollama 小模型 + 语音 sidecar |
| **Jetson Orin Nano** | GPU 强 (40 TOPS) | ~10-25W | ¥2000 | 跑更大模型 + 视觉识别 |
| **RK3588 (Orange Pi 5)** | NPU 6 TOPS | ~10W | ¥600-800 | 国产替代，NPU 加速 |
| **ESP32-S3** | 极弱 | ~0.5W | ¥30 | 仅做舵机/传感器控制从机 |

**推荐组合：RPi 5 (主控) + ESP32 (舵机/传感器协处理器)**

#### 6.4.2 外观形态参考

```
           ┌──────────┐
           │  圆形屏   │   ← 显示卡通表情 (眼动 + 嘴型)
           │  (表情)   │
           └────┬─────┘
          ┌─────┴─────┐
          │  头部      │   ← 舵机: 左右转动 (摇头)
          │  (球体)    │
          └─────┬─────┘
          ┌─────┴─────┐
     ──┬──│  身体      │──┬──   ← 舵机: 手臂 (挥手/拥抱)
       │  │  (圆柱)    │  │
       │  └─────┬─────┘  │
       │  ┌─────┴─────┐  │
       │  │  底座      │  │   ← 配重 + 电池
       │  │  (圆盘)    │  │
       │  └───────────┘  │
     触摸传感器          距离传感器
```

---

### 6.5 网络连接方案

机器人需要跨网络使用（在家/去长辈家/手机热点），因此网络发现和切换是关键设计。

#### 6.5.1 网络场景分析

```
场景 1: 在家 (同一 WiFi)     场景 2: 换网络 (去爷爷奶奶家)
┌─────┐       ┌──────────┐    ┌──────────┐    ┌──────────┐
│机器人│──────▶│ 家庭 PC   │    │ 机器人    │    │ PC 在家   │
│ RPi  │ WiFi │ 后端服务   │    │ 在别家    │───▶│ (连不上啦) │
└─────┘      └──────────┘    └──────────┘    └──────────┘
                             能连别家WiFi      找不到后端了

场景 3: 手机开热点               场景 4: 纯离线 (无互联网)
┌─────┐        ┌─────┐         ┌─────┐    ┌──────────┐
│机器人│──WiFi──▶│ 手机 │ 4G     │机器人│───▶│ PC(无网)  │
│ RPi  │        │ 热点 │──internet→│ PC  │    │ 只能本地  │
└─────┘        └─────┘         └─────┘    └─────┴────┘
```

#### 6.5.2 三层网络发现策略

##### 第一层：同一网络 — mDNS 零配置自动发现

在家同一 WiFi 下，无需任何手动配置：

```
机器人启动 → 发送 mDNS 查询 "_ai-bot._tcp.local"
PC 后端     → 回复 "我在这里，IP 是 192.168.1.100:8080"
机器人      → 自动连接
```

**技术实现：**
- PC 端：Avahi (Linux) / Bonjour (macOS) 注册 `ai-bot.local`
- RPi 端：Avahi 客户端或 Flutter mDNS 库查询

##### 第二层：跨网络 — Tailscale 虚拟组网 ✅ 推荐

Tailscale 在所有设备间建立加密 Mesh 网络，无论物理网络如何：

```
家庭 PC (Tailscale IP: 100.x.x.1)
        │
        │──── Tailscale 加密隧道 ────────────
        │      无视物理网络，始终直达
        │
机器人 v 在 家 (WiFi A)
机器人 v 在 别家 (WiFi B)
机器人 v 连 手机热点 (4G)
```

**优点：**
- 免费（个人最多 100 台设备）
- 无需开端口，零配置防火墙
- P2P 直连，延迟仅增加 ~5ms
- 全平台支持（RPi、Windows、macOS）

**配置方式：**

```bash
# PC 和 RPi 都安装 Tailscale
curl -fsSL https://tailscale.com/install.sh | sh
sudo tailscale up

# RPi 端用 Tailscale IP 固定连接
# 在代码中配置 fallback 地址列表
```

##### 第三层：全新网络 — 手机 App 辅助配网

遇到新 WiFi（第一次去朋友家），通过蓝牙/WiFi Direct 配网：

```
机器人启动 → 检测无网络 → 开启 WiFi 热点模式
家长手机连上机器人热点 → 手机 App 弹出配置向导
  ├── ① 选择目标 WiFi + 输入密码
  └── ② 机器人重启连接新网络 ✅
```

类似米家/天猫精灵的 IoT 配网流程。

#### 6.5.3 客户端连接管理器设计

机器人客户端中的服务发现优先级：

```dart
class ServerDiscovery {
  // 启动时按优先级自动发现可用后端
  static Future<String?> discover() async {
    // ① 上次成功连接的地址
    final lastUrl = prefs.getString('last_server_url');
    if (lastUrl != null && await _ping(lastUrl)) return lastUrl;

    // ② mDNS 自动发现 (同一局域网)
    final mdnsUrl = await _discoverMDNS();
    if (mdnsUrl != null) return mdnsUrl;

    // ③ Tailscale 虚拟 IP (跨网络)
    const tailscaleUrl = 'http://100.x.x.1:8080';
    if (await _ping(tailscaleUrl)) return tailscaleUrl;

    // ④ 手动配置的固定 IP
    final manualUrl = prefs.getString('manual_server_url');
    if (manualUrl != null && await _ping(manualUrl)) return manualUrl;

    return null; // 连不上 → 提示家长配网
  }
}
```

#### 6.5.4 部署方案与延迟评估

| 部署方案 | 硬件成本 | ASR | LLM | TTS | 全链路延迟 | 适用阶段 |
|---------|---------|-----|-----|-----|-----------|---------|
| **PC 后端 (已有) + 平板 App** | ¥0 | ~200ms | ~1s (GPU) | ~100ms | **~1.3s** | Phase 1 |
| **PC 后端 + RPi 客户端** | ¥150-300 | ~200ms | ~1s (GPU) | ~100ms | **~1.3s** | Phase 2 (推荐) |
| **全跑 RPi 5 (8GB)** | ¥600 | ~500ms | ~3-5s | ~300ms | **~4-6s** | 需要完全离线时 |

> 注：WiFi 局域网延迟约 1-3ms/跳，对全链路影响可忽略。
> LLM 推理才是延迟瓶颈，PC 带 GPU 比 RPi 快 3-5x。

#### 6.5.5 网络断开时的降级策略

```
有网时的链路:                  断网时的降级:

App ──▶ ASR ──▶ DeepSeek ──▶ TTS ──▶ App
                                              ← 断网检测
App ──▶ ASR ──▶ Ollama ────▶ TTS ──▶ App
                   ↑
          所有服务仍在局域网内
          WiFi 断开不影响局域网通信
          只要路由器还在工作，PC↔RPi 仍可通信
          只有 DeepSeek 云 API 不可用
```

---

## 7. 第三阶段：完善与进阶

> 以下为远期规划，待第一/二阶段稳定后迭代。

### 7.1 多模态感知

| 能力 | 技术 | 用途 |
|------|------|------|
| **表情识别** | 摄像头 + 轻量级 CNN | 识别孩子开心/困惑/走神，调整交互 |
| **手势识别** | MediaPipe | 识别"拜拜""过来"等简单手势 |
| **物体识别** | MobileNet / YOLO | 孩子指物体问"这是什么" |
| **声纹识别** | 语音嵌入 | 区分孩子和家长，个性化响应 |

### 7.2 长期记忆

- 基于 Redis/PostgreSQL 存储跨会话记忆
- 记住孩子的名字、喜好、上次学到哪
- 自动复习之前学过的内容（间隔重复）

### 7.3 多角色多场景

- 不同 AI 角色切换（小智老师 / 小智朋友 / 小智故事家）
- 对话风格和语气随角色变化
- 亲子共玩模式（家长+孩子一起对话）

### 7.4 离线完整版

- 全部模型运行在机器人本体，无需家庭服务器
- 使用量化模型 (Q4/Q8) 减小体积
- 模型定期 OTA 更新

---

## 8. 运维与升级

> 全部服务 Docker 化，统一用 Watchtower 实现自动升级。

### 8.1 全容器化架构

所有组件打包为 Docker 镜像，统一编排：

```
                    ┌─────────────────────────────────┐
                    │      Docker Compose (PC / RPi)    │
                    │                                   │
                    │  ┌────────────┐  ┌────────────┐  │
                    │  │  ai-bot/   │  │ ai-bot/     │  │
                    │  │  backend   │  │ whisper-srv │  │
                    │  └────────────┘  └────────────┘  │
                    │  ┌────────────┐  ┌────────────┐  │
                    │  │ ai-bot/    │  │ redis-stack │  │
                    │  │ piper-srv  │  │             │  │
                    │  └────────────┘  └────────────┘  │
                    │  ┌────────────┐  ┌────────────┐  │
                    │  │ Ollama     │  │ Watchtower  │  │
                    │  │ (本地 LLM) │  │ (自动升级)  │  │
                    │  └────────────┘  └────────────┘  │
                    └─────────────────────────────────┘
```

#### 8.1.1 镜像体系

| 镜像名 | 基础镜像 | 内容 | 构建方式 |
|--------|---------|------|---------|
| `ai-bot/backend` | `eclipse-temurin:17-jre` | Spring Boot 后端 | Maven 构建后 `docker build` |
| `ai-bot/whisper-server` | `python:3.12-slim` | Whisper ASR HTTP 服务 + 模型 | Dockerfile |
| `ai-bot/piper-server` | `python:3.12-slim` | Piper TTS HTTP 服务 + 模型 | Dockerfile |
| `ai-bot/robot-client` | `arm64v8/python:3.12-slim` | RPi 硬件网关 + Flutter 显示端 (Phase 2) | 交叉编译 |

#### 8.1.2 镜像仓库

```bash
# 使用私有 Docker Registry (内网，免费，推荐)
# 在 PC 上跑一个 registry 容器
docker run -d -p 5000:5000 --name registry registry:2

# 构建并推送
docker build -t 192.168.1.100:5000/ai-bot/backend:latest .
docker push 192.168.1.100:5000/ai-bot/backend:latest

# RPi 和 Watchtower 从此 Registry 拉取
```

### 8.2 Docker Compose 统一编排

#### 8.2.1 PC 端 (服务端)

```yaml
version: '3.8'

services:
  # ─── 核心服务 ───
  backend:
    image: 192.168.1.100:5000/ai-bot/backend:latest
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - REDIS_HOST=redis
      - OLLAMA_URL=http://ollama:11434
      - WHISPER_URL=http://whisper-server:8000
      - PIPER_URL=http://piper-server:8000
    depends_on:
      - redis
      - ollama
      - whisper-server
      - piper-server
    restart: always

  redis:
    image: redis/redis-stack:latest
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    restart: always

  # ─── AI 服务 ───
  ollama:
    image: ollama/ollama:latest
    ports:
      - "11434:11434"
    volumes:
      - ollama-models:/root/.ollama
    deploy:
      resources:
        reservations:
          devices:
            - driver: nvidia
              count: all
              capabilities: [gpu]
    restart: always

  whisper-server:
    image: 192.168.1.100:5000/ai-bot/whisper-server:latest
    build: ./voice-models/whisper-server
    ports:
      - "8001:8000"
    volumes:
      - whisper-models:/app/models
    restart: always

  piper-server:
    image: 192.168.1.100:5000/ai-bot/piper-server:latest
    build: ./voice-models/piper-server
    ports:
      - "8002:8000"
    volumes:
      - piper-models:/app/models
    restart: always

  # ─── 自动升级 ───
  watchtower:
    image: containrrr/watchtower:latest
    volumes:
      - /var/run/docker.sock:/var/run/docker.sock
    command: --interval 3600 --cleanup --include-stopped
    restart: always

volumes:
  redis-data:
  ollama-models:
  whisper-models:
  piper-models:
```

#### 8.2.2 RPi 端 (机器人客户端, Phase 2)

```yaml
version: '3.8'

services:
  robot-client:
    image: 192.168.1.100:5000/ai-bot/robot-client:latest
    network_mode: host        # 需要访问 GPIO / I2C
    volumes:
      - /dev:/dev             # 硬件设备映射
    privileged: true          # GPIO 权限
    restart: always

  watchtower:
    image: containrrr/watchtower:latest
    volumes:
      - /var/run/docker.sock:/var/run/docker.sock
    command: --interval 3600 --cleanup
    restart: always
```

> RPi 只需运行 `robot-client` 容器，其他服务全部从 PC 端调用。
> 机器人显示表情和驱动舵机的逻辑在 `robot-client` 中，通过 WebSocket 与后端通信。

### 8.3 OTA 升级策略

#### 8.3.1 三层升级机制

```
┌─────────────────────────────────────────────────────────┐
│                   CI/CD 流水线                            │
│                                                         │
│  git push → GitHub Actions → build → docker push → 通知  │
│                                          │               │
│                 ┌────────────────────────┼──────────┐    │
│                 ▼                        ▼          ▼    │
│          ┌──────────┐          ┌──────────┐  ┌────────┐ │
│          │ PC 端     │          │ RPi 端   │  │ Flutter│ │
│          │ Watchtower│          │ Watcht. │  │ App   │ │
│          │ 自动拉取  │          │ 自动拉取 │  │检测更新│ │
│          │ 自动重启  │          │ 自动重启 │  │下载APK │ │
│          │ 零停机    │          │ 快速重启 │  │用户确认│ │
│          └──────────┘          └──────────┘  └────────┘ │
└─────────────────────────────────────────────────────────┘
```

#### 8.3.2 各组件升级方式

| 组件 | 升级方式 | 用户操作 | 自动化 |
|------|---------|---------|--------|
| **Spring Boot 后端** | Watchtower 检测新镜像 → 拉取 → 滚动重启 | 无感 | ✅ 全自动 |
| **Whisper ASR** | Watchtower 检测新镜像 → 拉取 → 重启 | 无感 | ✅ 全自动 |
| **Piper TTS** | Watchtower 检测新镜像 → 拉取 → 重启 | 无感 | ✅ 全自动 |
| **Ollama 模型** | 启动脚本检查版本 → 按需下载 | 无感 | ✅ 全自动 |
| **Flutter App** | App 启动时检测版本 → 后台下载 APK → 提示安装 | 点击确认 | 🔶 半自动 |
| **RPi 机器人客户端** | Watchtower 检测新镜像 → 拉取 → 重启 | 无感 | ✅ 全自动 |

#### 8.3.3 Flutter App 升级接口

```yaml
# 后端接口
GET /api/v1/upgrade/check

Response:
{
  "current_version": "1.0.0",
  "latest_version": "1.1.0",
  "download_url": "http://192.168.1.100:8080/apk/ai-bot-v1.1.0.apk",
  "release_notes": "新增水果单词包，修复对话卡顿",
  "force_update": false,
  "md5": "a1b2c3d4e5..."
}

# 升级流程
# ① App 启动时请求该接口
# ② 版本落后 → 通知栏提示有新版本
# ③ 用户点击 → 后台下载 APK (显示进度)
# ④ 下载完成 → 启动安装器
```

#### 8.3.4 模型文件更新

模型文件较大（Whisper ~150MB, Piper ~50MB），不适合打包进 Docker 镜像：

```yaml
# 策略：模型持久卷 + 版本管理

# whisper-server 启动时:
# ① 检查 /app/models/version.txt
# ② 对比 REGISTRY 上的最新版本号
# ③ 落后则从 Registry 下载新模型
# ④ 替换旧模型，记录版本

# 后端提供模型元数据接口:
GET /api/v1/upgrade/models

Response:
{
  "models": [
    {
      "name": "whisper-tiny",
      "version": "1.1",
      "size_mb": 150,
      "download_url": "http://192.168.1.100:5000/models/whisper-tiny-v1.1.ggml",
      "md5": "a1b2c3d4e5..."
    },
    {
      "name": "piper-zh-cn",
      "version": "2.0",
      "size_mb": 50,
      "download_url": "http://192.168.1.100:5000/models/piper-zh-cn-v2.0.onnx",
      "md5": "d4e5f6..."
    }
  ]
}
```

#### 8.3.5 升级安全机制

| 机制 | 说明 |
|------|------|
| **版本号语义化** | `MAJOR.MINOR.PATCH`，破坏性变更升 MAJOR |
| **灰度发布** | 先升级 PC 端，确认稳定后再推 RPi 端 |
| **回滚** | Watchtower 默认保留前一个镜像标签，`docker tag` 切回旧版 |
| **升级通知** | Watchtower 可配置 Webhook 通知到企业微信/钉钉 |
| **断网保护** | 升级检测失败不影响现有服务运行，下次启动再试 |

### 8.4 CI/CD 流水线

```yaml
# .github/workflows/build.yml (GitHub Actions)

name: Build & Deploy

on:
  push:
    branches: [main]
  workflow_dispatch:

jobs:
  build-backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - name: Build with Maven
        run: mvn -B package -DskipTests

      - name: Build & Push Docker Image
        run: |
          docker build -t 192.168.1.100:5000/ai-bot/backend:${{ github.sha }} .
          docker tag 192.168.1.100:5000/ai-bot/backend:${{ github.sha }} \
            192.168.1.100:5000/ai-bot/backend:latest
          docker push --all-tags 192.168.1.100:5000/ai-bot/backend

  build-voice-sidecars:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Build & Push Whisper Server
        run: |
          docker build -t 192.168.1.100:5000/ai-bot/whisper-server:latest \
            ./voice-models/whisper-server
          docker push 192.168.1.100:5000/ai-bot/whisper-server:latest

      - name: Build & Push Piper Server
        run: |
          docker build -t 192.168.1.100:5000/ai-bot/piper-server:latest \
            ./voice-models/piper-server
          docker push 192.168.1.100:5000/ai-bot/piper-server:latest
```

### 8.5 日常运维命令

```bash
# 查看所有服务状态
docker compose ps

# 查看实时日志
docker compose logs -f backend

# 手动重启某个服务
docker compose restart backend

# 手动拉取最新镜像并重启
docker compose pull
docker compose up -d

# 回滚到上一个版本
docker tag 192.168.1.100:5000/ai-bot/backend:prev \
            192.168.1.100:5000/ai-bot/backend:latest
docker compose up -d backend

# 清理旧镜像
docker image prune -af
```

---

## 9. 开发路线图

### Phase 1 — 纯软件 App (预估 8-12 周)

```
里程碑 1: 可对话 MVP (4周)
  Week 1-2: 后端搭建
    · 搭建 Spring Boot 项目骨架 (已有)
    · 语音 sidecar: Whisper ASR + Piper TTS 部署
    · 对话服务: ChatService + LlmRouter
    · 简单 System Prompt 模板
  Week 3-4: Flutter App 基础
    · Flutter 项目初始化 + 基础页面
    · 语音录制 + 播放模块
    · 基础对话界面 (录音按钮 + 气泡 + 简单角色)
  ✅ 产出: 按下按钮说话 → AI 回复 → 播放声音的完整闭环

里程碑 2: 卡通角色 + 知识库 (2周)
  Week 5: 卡通角色动画
    · 设计/导入 Rive 角色动画
    · 表情状态管理 (高兴/思考/倾听)
    · 基础口型同步
  Week 6: RAG 知识库
    · Redis Vector Store 搭建
    · 英语词库 + 百科内容导入 (第一批)
    · RAG 检索调优
  ✅ 产出: 有表情的卡通角色 + 能回答知识性问题

里程碑 3: 安全 + 学习管理 + 家长面板 (2周)
  Week 7: 安全过滤 + 家长面板
    · ContentFilter 双重过滤
    · 家长设置页 (密码保护)
    · 儿童/家长模式切换
  Week 8: 学习追踪 + 报告
    · 学习事件记录
    · 每日学习报告
    · 内容推荐算法
  ✅ 产出: 完整的 MVP

里程碑 4: 打磨 + 测试 (2周)
  Week 9-10: 
    · 儿童对话体验调优
    · 延迟优化 (流式 TTS)
    · 家长反馈机制
    · 发布 Android APK 内部测试
  ✅ 产出: 可上线的 Phase 1 版本
```

### Phase 2 — 实体机器人 (预估 10-16 周)

```
里程碑 1: 原型验证 (4周)
  · 树莓派 + 麦克风 + 扬声器 基础语音交互测试
  · 后端部署到家庭服务器
  · Flutter App 改为机器人客户端模式
  · 唤醒词检测模块集成

里程碑 2: 硬件搭建 (4周)
  · 外壳 3D 打印 + 装配
  · 舵机组装 + 驱动
  · 表情屏驱动
  · 传感器集成 (触摸/距离/IMU)
  · 电池 + 电源管理

里程碑 3: 软硬件联调 (4周)
  · 机器人状态机实现
  · 打断检测 + AEC 调优
  · 舵机动作编排
  · 全链路延迟优化 (目标 < 2s)

里程碑 4: 整机测试 + 迭代 (4周)
  · 儿童实测 + 安全测试
  · 稳定性测试 (长时间运行)
  · 散热/续航优化
  · 外观美化
```

---

## 10. 附录：参考项目

| 项目 | 链接 | 借鉴点 |
|------|------|--------|
| **HiKid** | [github.com/xiaochong/hi-kid](https://github.com/xiaochong/hi-kid) | 儿童英语对话交互设计、离线语音链路 |
| **OpenToys** | [github.com/akdeb/OpenToys](https://github.com/akdeb/OpenToys) | 硬件架构参考、语音 sidecar 设计 |
| **Kid Mode JARVIS** | [github.com/Hermes815/kid-mode-jarvis](https://github.com/Hermes815/kid-mode-jarvis) | 儿童 AI 安全架构、家长控制设计 |
| **The Primer** | [github.com/hherb/primer](https://github.com/hherb/primer) | Socratic 教学法、对话策略思路 |
| **Magic English Buddy** | [github.com/xckevin/magic-english-buddy](https://github.com/xckevin/magic-english-buddy) | React + Gemini 英语学习方案 |
| **AI 英语小助教** | [github.com/yzx1025/ai-helper](https://github.com/yzx1025/ai-helper) | 微信小程序儿童英语对话 |
| **Spring AI** | [spring.io/projects/spring-ai](https://spring.io/projects/spring-ai) | 项目已使用的 AI 集成框架 |
| **Whisper.cpp** | [github.com/ggerganov/whisper.cpp](https://github.com/ggerganov/whisper.cpp) | 本地 ASR 推理 |
| **Piper-TTS** | [github.com/rhasspy/piper-tts](https://github.com/rhasspy/piper-tts) | 本地 TTS 推理 |
| **Ollama** | [ollama.ai](https://ollama.ai) | 本地 LLM 推理 |

---

> **文档维护说明**
>
> 本文档随项目迭代持续更新。重大架构变更时，需同步更新对应章节。
> 建议每次完成一个里程碑后，回顾本文件确认设计是否与实际一致。


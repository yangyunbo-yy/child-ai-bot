# AI-Bot 本地开发环境搭建指南

## 前置要求

| 工具 | 版本 | 用途 |
|------|------|------|
| Java | 17+ | Spring Boot 后端 |
| Maven | 3.8+ | 构建后端 |
| Python | 3.10+ | 语音 sidecar |
| Flutter | 3.x | 移动 App (可选, 仅开发 UI 时需要) |
| Ollama | latest | 本地 LLM |
| Docker | latest | 容器化部署 (可选) |

## 快速开始 (本地开发模式)

### 1. 安装 Ollama 并拉取模型

```bash
# 安装 Ollama (Windows/macOS/Linux)
# 从 https://ollama.com 下载安装

# 拉取中文对话模型
ollama pull qwen2.5:7b

# 验证
ollama run qwen2.5:7b "你好"
```

### 2. 启动语音 sidecar

```bash
# 安装依赖
cd voice-models/whisper-server
pip install -r requirements.txt

# 启动 Whisper ASR (端口 8001)
python server.py
# 首次启动会自动下载 tiny 模型 (~150MB)

# 新开一个终端
cd voice-models/piper-server
pip install -r requirements.txt

# 下载 TTS 中文语音模型
# 从 https://huggingface.co/rhasspy/piper-voices/tree/main/zh
# 下载 zh_CN-xiaoxiao 系列的 .onnx 和 .json 文件
# 放入 voice-models/piper-server/voices/ 目录

# 启动 Piper TTS (端口 8002)
python server.py
```

### 3. 启动 Spring Boot 后端

```bash
# 编译
mvn clean package -DskipTests

# 启动
java -jar target/ai-bot-0.0.1-SNAPSHOT.jar

# 验证
curl http://localhost:8080/api/v1/chat/health
# 返回: OK
```

### 4. 测试对话

```bash
# 文本对话
curl -X POST http://localhost:8080/api/v1/chat/text \
  -H "Content-Type: application/json" \
  -d '{"text":"苹果英语怎么说","ageGroup":"5-7","sessionId":"test1"}'

# 语音识别
curl -X POST http://localhost:8001/asr/transcribe \
  -F "file=@test.wav"

# 语音合成
curl -X POST http://localhost:8002/tts/synthesize \
  -H "Content-Type: application/json" \
  -d '{"text":"Apple! 跟我读"}'

# 语音对话 (ASR → Chat → TTS 全链路)
# App 端: 录音 → ASR → Chat → TTS → 播放
```

## Docker 部署 (一键启动所有服务)

```bash
# 1. 构建后端
mvn clean package -DskipTests

# 2. 启动所有服务
docker compose up -d

# 3. 查看日志
docker compose logs -f

# 4. 停止
docker compose down
```

## 环境变量说明

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| `PORT` | `8080` | 后端服务端口 |
| `ASR_URL` | `http://localhost:8001` | Whisper ASR 地址 |
| `TTS_URL` | `http://localhost:8002` | Piper TTS 地址 |
| `OLLAMA_URL` | `http://localhost:11434` | Ollama 服务地址 |
| `LLM_OLLAMA_MODEL` | `qwen2.5:7b` | Ollama 模型名 |
| `LLM_STRATEGY` | `ollama_only` | LLM 路由策略 |
| `DEEPSEEK_API_KEY` | `` | DeepSeek API Key (可选) |
| `REDIS_HOST` | `localhost` | Redis 地址 |
| `TTS_VOICE` | `zh_CN-xiaoxiao` | TTS 音色 |

## 项目结构速览

```
ai-bot/
├── compose.yaml                  # Docker 编排 (所有服务)
├── Dockerfile                    # Spring Boot 镜像
├── pom.xml                       # Maven 构建
├── SETUP.md                      # ← 本文件
├── DESIGN.md                     # 设计文档
│
├── src/main/java/...             # Spring Boot 后端
│   ├── controller/
│   │   ├── ChatController.java   # 对话 API
│   │   └── VoiceController.java  # 语音 API
│   ├── service/
│   │   ├── chat/                 # 对话服务
│   │   ├── voice/                # 语音服务
│   │   └── ...
│   └── config/                   # 配置
│
├── voice-models/                 # 语音 sidecar
│   ├── whisper-server/           # ASR 服务
│   └── piper-server/             # TTS 服务
│
└── flutter_app/                  # 移动 App
    └── lib/
        ├── main.dart
        ├── app.dart
        ├── core/api/             # API 客户端
        ├── core/audio/           # 音频模块
        ├── features/chat/        # 聊天界面
        └── features/parent/      # 家长面板
```

## 常见问题

### Q: Whisper 模型下载慢？
首次运行会自动下载 tiny 模型 (~150MB)。可以手动下载放到缓存目录：
- Windows: `C:\Users\<用户名>\.cache\whisper`
- Linux/Mac: `~/.cache/whisper`

### Q: Piper TTS 语音模型在哪里下载？
从 HuggingFace 下载：https://huggingface.co/rhasspy/piper-voices/tree/main/zh
下载后放入 `voice-models/piper-server/voices/` 目录。

### Q: Flutter App 怎么编译？
```bash
cd flutter_app
flutter pub get
flutter run          # 运行在连接的设备上
flutter build apk    # 编译 APK
```

### Q: 如何切换到 2-4 岁模式？
在 App 聊天界面顶部的年龄段标签上点击，可在 "2-4岁" 和 "5-7岁" 之间切换。

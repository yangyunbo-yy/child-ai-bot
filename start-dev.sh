#!/bin/bash
# AI-Bot 本地开发一键启动脚本
# 用法: bash start-dev.sh
#
# 自动加载 .env 文件中的所有环境变量
set -a
source "$(dirname "$0")/.env" 2>/dev/null
set +a

echo "=========================================="
echo "  AI-Bot 开发环境启动"
echo "=========================================="

# 杀掉可能抢占端口的托盘程序，确保干净启动
taskkill //F //IM "ollama app.exe" 2>/dev/null
taskkill //F //IM "ollama.exe" 2>/dev/null
sleep 1
echo "[..] 启动 Ollama (16线程)..."
export PATH="$PATH:/c/Users/10081833/AppData/Local/Programs/Ollama"
export OLLAMA_NUM_THREADS=16
ollama serve > /tmp/ollama.log 2>&1 &
sleep 5
echo "[OK] Ollama 已启动"

# 启动 Whisper ASR
echo "[..] 启动 Whisper ASR..."
cd "D:/Git/ai-bot/ai-bot/voice-models/whisper-server"
PORT=8001 python server.py > /tmp/whisper.log 2>&1 &
sleep 4
if curl -s http://localhost:8001/health > /dev/null 2>&1; then
    echo "[OK] Whisper ASR (port 8001)"
else
    echo "[WAIT] Whisper 模型加载中..."
fi

# 启动 TTS
echo "[..] 启动 TTS..."
cd "D:/Git/ai-bot/ai-bot/voice-models/piper-server"
PORT=8002 python server.py > /tmp/tts.log 2>&1 &
sleep 2
if curl -s http://localhost:8002/health > /dev/null 2>&1; then
    echo "[OK] TTS (port 8002)"
fi

# 启动后端
echo "[..] 启动 Spring Boot 后端..."
cd "D:/Git/ai-bot/ai-bot"
JDK17="C:/Program Files/Eclipse Adoptium/jdk-17.0.17.10-hotspot/bin/java"
"$JDK17" -jar target/ai-bot-0.0.1-SNAPSHOT.jar \
  --server.port=8080 \
  --voice.asr-url=http://localhost:8001 \
  --voice.tts-url=http://localhost:8002 \
  --spring.ai.ollama.base-url=http://localhost:11434 \
  --spring.cloud.config.enabled=false \
  > /tmp/backend.log 2>&1 &
sleep 12
if curl -s http://localhost:8080/api/v1/chat/health > /dev/null 2>&1; then
    echo "[OK] Spring Boot 后端 (port 8080)"
else
    echo "[FAIL] 后端启动失败，查看: cat /tmp/backend.log"
fi

echo ""
echo "=========================================="
echo "  所有服务启动完毕！"
echo "  Backend: http://localhost:8080"
echo "  Whisper: http://localhost:8001"
echo "  TTS:     http://localhost:8002"
echo "  Ollama:  http://localhost:11434"
echo "=========================================="
echo ""
echo "测试对话:"
echo 'curl -X POST http://localhost:8080/api/v1/chat/text -H "Content-Type: application/json" -d "{\"text\":\"你好\",\"ageGroup\":\"5-7\"}"'

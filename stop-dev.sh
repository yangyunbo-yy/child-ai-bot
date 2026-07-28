#!/bin/bash
# AI-Bot 一键停止所有服务
# 用法: bash stop-dev.sh

echo "=========================================="
echo "  AI-Bot 停止服务"
echo "=========================================="

# 停止 Java 后端
echo "[..] 停止 Spring Boot 后端..."
taskkill //F //IM java.exe 2>/dev/null && echo "[OK] 后端已停止" || echo "[..] 无运行中的 Java 进程"

# 停止 Whisper ASR
echo "[..] 停止 Whisper ASR..."
taskkill //F //FI "IMAGENAME eq python.exe" //FI "WINDOWTITLE eq whisper*" 2>/dev/null
# 更精确的方式：通过端口 kill
for pid in $(netstat -ano | grep ":8001 " | grep "LISTENING" | awk '{print $5}'); do
  taskkill //F //PID $pid 2>/dev/null
done
echo "[OK] Whisper ASR 已停止"

# 停止 TTS
echo "[..] 停止 TTS..."
for pid in $(netstat -ano | grep ":8002 " | grep "LISTENING" | awk '{print $5}'); do
  taskkill //F //PID $pid 2>/dev/null
done
echo "[OK] TTS 已停止"

# 停止 Ollama（可选，默认不停止，因为 Ollama 是系统服务）
echo ""
echo "=========================================="
echo "  Ollama 保留运行（系统服务）"
echo "  如需停止 Ollama，请运行:"
echo "  taskkill //F //IM ollama.exe"
echo "=========================================="
echo ""
echo "所有服务已停止。"

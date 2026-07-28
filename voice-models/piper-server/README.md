# Piper TTS HTTP Server

基于 piper-tts 的本地语音合成服务，通过 HTTP API 提供文本转语音功能。

## 启动

```bash
# 安装依赖
pip install -r requirements.txt

# 下载语音模型 (中文)
# 从 https://huggingface.co/rhasspy/piper-voices/tree/main/zh 下载
# 放入 voices/ 目录

# 启动服务
python server.py

# 或使用 uvicorn
uvicorn server:app --host 0.0.0.0 --port 8000
```

## API

### POST /tts/synthesize

将文本转换为语音。

**请求：** `application/json`
```json
{
  "text": "Apple！跟我读",
  "voice": "zh-CN-XiaoxiaoNeural",
  "speed": 1.0
}
```

**响应：** `audio/wav` 二进制音频数据

### GET /health

健康检查。

**响应：**
```json
{"status": "ok", "voices_loaded": 5, "default_voice": "zh-CN-XiaoxiaoNeural"}
```

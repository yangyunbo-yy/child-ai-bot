# Whisper ASR HTTP Server

基于 faster-whisper 的本地语音识别服务，通过 HTTP API 提供语音转文字功能。

## 启动

```bash
# 安装依赖
pip install -r requirements.txt

# 启动服务
python server.py

# 或使用 uvicorn
uvicorn server:app --host 0.0.0.0 --port 8000
```

## API

### POST /asr/transcribe

将音频文件转换为文本。

**请求：** `multipart/form-data`，字段 `file` 为音频文件

**响应：**
```json
{
  "text": "苹果英语怎么说",
  "language": "zh",
  "duration_ms": 1200,
  "segments": [
    {"start": 0, "end": 1.2, "text": "苹果英语怎么说"}
  ]
}
```

### GET /health

健康检查。

**响应：**
```json
{"status": "ok", "model": "tiny", "loaded": true}
```

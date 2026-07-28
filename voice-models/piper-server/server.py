"""
TTS Server

基于 edge-tts 的语音合成 HTTP 服务。
支持中英文，多种自然语音，通过 Microsoft Edge 在线 TTS 引擎。
"""

import asyncio
import os
import time
import logging
import io
from contextlib import asynccontextmanager
from typing import Optional

import edge_tts
from fastapi import FastAPI, HTTPException
from fastapi.responses import Response, StreamingResponse
from pydantic import BaseModel

# 配置日志
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("tts-server")

@asynccontextmanager
async def lifespan(app):
    logger.info("Starting TTS Server (edge-tts)...")
    await get_voices()
    logger.info(f"Default voice: {_default_voice}")
    yield
    logger.info("Shutting down...")

# 创建 FastAPI 应用
app = FastAPI(
    title="TTS Server",
    description="语音合成服务，基于 edge-tts",
    version="1.0.0",
    lifespan=lifespan,
)

# 可用语音列表缓存
_voices_cache = None
_default_voice = os.getenv("TTS_DEFAULT_VOICE", "zh-CN-XiaoxiaoNeural")


class TTSRequest(BaseModel):
    """TTS 合成请求"""
    text: str
    voice: Optional[str] = None
    speed: float = 1.0


async def get_voices():
    """获取可用语音列表（缓存）"""
    global _voices_cache
    if _voices_cache is None:
        _voices_cache = await edge_tts.list_voices()
    return _voices_cache


@app.get("/health")
async def health():
    """健康检查"""
    return {
        "status": "ok",
        "engine": "edge-tts",
        "voices_loaded": len(_voices_cache) if _voices_cache else 0,
        "default_voice": _default_voice,
    }


@app.get("/voices")
async def list_voices():
    """列出所有可用语音"""
    voices = await get_voices()
    zh_voices = [
        {
            "name": v["ShortName"],
            "gender": v["Gender"],
            "locale": v["Locale"],
        }
        for v in voices if "CN" in v.get("Locale", "")
    ]
    return {"voices": zh_voices, "total": len(zh_voices)}


@app.post("/tts/synthesize")
async def synthesize(request: TTSRequest):
    """
    文本转语音接口

    输入文本，返回 WAV 音频数据。
    """
    if not request.text or not request.text.strip():
        raise HTTPException(status_code=400, detail="Text is required")

    text = request.text.strip()
    voice = request.voice or _default_voice
    speed = f"+{int((request.speed - 1.0) * 100)}%" if request.speed >= 1.0 else f"-{int((1.0 - request.speed) * 100)}%"

    logger.info(f"Synthesizing: '{text[:50]}' (voice={voice}, rate={speed})")

    try:
        start_time = time.time()

        # 使用 edge-tts 合成
        communicate = edge_tts.Communicate(text, voice, rate=speed)
        audio_data = io.BytesIO()

        async for chunk in communicate.stream():
            if chunk["type"] == "audio":
                audio_data.write(chunk["data"])

        audio_bytes = audio_data.getvalue()
        elapsed = int((time.time() - start_time) * 1000)

        logger.info(f"Synthesized in {elapsed}ms, audio size: {len(audio_bytes)} bytes")

        # 返回音频
        return Response(
            content=audio_bytes,
            media_type="audio/mpeg",
            headers={
                "X-Duration-Ms": str(elapsed),
                "X-Audio-Size": str(len(audio_bytes)),
                "X-Voice": voice,
            },
        )

    except Exception as e:
        logger.error(f"Synthesis failed: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


@app.post("/tts/stream")
async def synthesize_stream(request: TTSRequest):
    """流式 TTS — SSE 格式返回音频块，边生成边播放"""
    if not request.text or not request.text.strip():
        raise HTTPException(status_code=400, detail="Text is required")

    text = request.text.strip()
    voice = request.voice or _default_voice
    speed = f"+{int((request.speed - 1.0) * 100)}%" if request.speed >= 1.0 else f"-{int((1.0 - request.speed) * 100)}%"

    logger.info(f"Streaming TTS: '{text[:50]}' (voice={voice})")

    async def event_generator():
        start = time.time()
        communicate = edge_tts.Communicate(text, voice, rate=speed)
        async for chunk in communicate.stream():
            if chunk["type"] == "audio":
                # 每块以 base64 编码发送
                import base64
                data = base64.b64encode(chunk["data"]).decode()
                yield f"data: {data}\n\n"
        elapsed = int((time.time() - start) * 1000)
        yield f"event: done\ndata: {elapsed}\n\n"

    return StreamingResponse(
        event_generator(),
        media_type="text/event-stream",
        headers={"X-Accel-Buffering": "no", "Cache-Control": "no-cache"}
    )


if __name__ == "__main__":
    import uvicorn, sys
    host = os.getenv("HOST", "0.0.0.0")
    port = int(os.getenv("PORT", "8002"))
    if len(sys.argv) > 1:
        port = int(sys.argv[1])
    uvicorn.run(app, host=host, port=port, log_level="info")

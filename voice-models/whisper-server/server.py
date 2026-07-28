"""
Whisper ASR Server

基于 faster-whisper 的本地语音识别 HTTP 服务。
支持中英文，自动检测语言，CPU 上实时率约 0.3x (tiny 模型)。
"""

import io
import os
import time
from contextlib import asynccontextmanager
import logging
from pathlib import Path

from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.responses import JSONResponse

# 配置日志
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("whisper-server")

@asynccontextmanager
async def lifespan(app):
    logger.info("Starting Whisper ASR Server...")
    import threading
    threading.Thread(target=get_model, daemon=True).start()
    yield
    logger.info("Shutting down...")

# 创建 FastAPI 应用
app = FastAPI(title="Whisper ASR Server", description="本地语音识别服务，基于 faster-whisper", version="1.0.0", lifespan=lifespan)

# 全局模型实例
_model = None
_model_name = os.getenv("WHISPER_MODEL", "tiny")
_model_loaded = False


def get_model():
    """延迟加载模型，首次请求时初始化"""
    global _model, _model_loaded, _model_name
    if not _model_loaded:
        logger.info(f"Loading Whisper model: {_model_name} ...")
        from faster_whisper import WhisperModel

        # CPU 上使用 int8 量化，速度更快
        compute_type = os.getenv("WHISPER_COMPUTE_TYPE", "int8")
        device = os.getenv("WHISPER_DEVICE", "cpu")

        _model = WhisperModel(
            model_size_or_path=_model_name,
            device=device,
            compute_type=compute_type,
            cpu_threads=int(os.getenv("WHISPER_CPU_THREADS", "4")),
            num_workers=int(os.getenv("WHISPER_NUM_WORKERS", "1")),
        )
        _model_loaded = True
        logger.info(f"Whisper model '{_model_name}' loaded successfully on {device}")
    return _model


@app.get("/health")
async def health():
    """健康检查接口"""
    return {
        "status": "ok",
        "model": _model_name,
        "loaded": _model_loaded,
    }


@app.post("/asr/transcribe")
async def transcribe(file: UploadFile = File(...)):
    """
    语音识别接口

    接收音频文件 (wav/mp3/ogg 等)，返回识别文本。
    推荐输入: 16kHz 单声道 WAV。
    """
    if not file.filename:
        raise HTTPException(status_code=400, detail="No file provided")

    logger.info(f"Received audio: {file.filename}, size: {file.size} bytes")

    try:
        # 读取音频数据
        audio_bytes = await file.read()

        # 调用 Whisper 识别
        model = get_model()
        start_time = time.time()

        # 将音频字节流传入 Whisper
        # faster-whisper 支持从内存读取
        segments, info = model.transcribe(
            io.BytesIO(audio_bytes),
            beam_size=5,
            best_of=5,
            vad_filter=True,  # 启用 VAD 过滤静音
            vad_parameters=dict(
                min_silence_duration_ms=500,
                threshold=0.5,
            ),
            language=os.getenv("WHISPER_LANGUAGE", None),  # None = 自动检测
        )

        # 收集结果
        result_segments = []
        full_text = ""
        for seg in segments:
            result_segments.append({
                "start": round(seg.start, 2),
                "end": round(seg.end, 2),
                "text": seg.text.strip(),
            })
            full_text += seg.text.strip() + " "

        elapsed = int((time.time() - start_time) * 1000)
        full_text = full_text.strip()

        logger.info(
            f"Transcribed in {elapsed}ms: "
            f"lang={info.language}, prob={info.language_probability:.2f}, "
            f"text='{full_text[:50]}...'"
        )

        return {
            "text": full_text,
            "language": info.language,
            "language_probability": round(info.language_probability, 3),
            "duration_ms": elapsed,
            "segments": result_segments,
        }

    except Exception as e:
        logger.error(f"Transcription failed: {e}", exc_info=True)
        raise HTTPException(status_code=500, detail=str(e))


if __name__ == "__main__":
    import uvicorn, sys
    host = os.getenv("HOST", "0.0.0.0")
    port = int(os.getenv("PORT", "8000"))
    # 支持命令行传参: python server.py 8001
    if len(sys.argv) > 1:
        port = int(sys.argv[1])
    uvicorn.run(app, host=host, port=port, log_level="info")

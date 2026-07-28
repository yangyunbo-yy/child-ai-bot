#!/usr/bin/env python3
"""WebSocket 交互式测试 — 支持模式切换"""

import asyncio, websockets, json

MODES = {"1": "free", "2": "story", "3": "game", "4": "riddle", "5": "quiz"}
MODE_NAMES = {"free": "自由聊天", "story": "讲故事", "game": "单词游戏",
              "riddle": "猜谜语", "quiz": "英语问答"}

async def chat():
    uri = 'ws://localhost:8080/ws/chat'
    session = input('sessionId (直接回车=随机): ').strip()
    if not session:
        import time
        session = f'session_{int(time.time())}'
    mode = "free"

    print(f'连接 {uri} ...')
    async with websockets.connect(uri) as ws:
        print(f'已连接 (mode={MODE_NAMES[mode]})')
        print('模式: 1=聊天 2=故事 3=游戏 4=谜语 5=问答 | Ctrl+C 退出\n')
        while True:
            text = input('>>> ').strip()
            if not text: continue

            # 模式切换命令
            if text in MODES:
                mode = MODES[text]
                print(f'切换到: {MODE_NAMES[mode]}')
                continue
            if text == "?":
                for k, v in MODES.items():
                    print(f"  {k}=>{MODE_NAMES[v]}")
                continue

            msg = json.dumps({'text': text, 'sessionId': session, 'mode': mode}, ensure_ascii=False)
            await ws.send(msg)
            resp = await asyncio.wait_for(ws.recv(), timeout=30)
            data = json.loads(resp, strict=False)
            print(f'AI: {data.get("reply", data.get("error", "?"))}')
            print()

if __name__ == '__main__':
    try:
        asyncio.run(chat())
    except KeyboardInterrupt:
        print('\nbye!')

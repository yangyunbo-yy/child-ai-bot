import 'dart:async';
import 'package:flutter/material.dart';
import '../../../core/api/api_client.dart';
import '../../../core/theme/child_theme.dart';
import '../models/chat_message_ui.dart';
import '../widgets/chat_bubble.dart';
import '../widgets/record_button.dart';

/// 交互状态
enum ChatState {
  idle,        // 初始状态
  listening,   // 录音中
  processing,  // 后端处理中
  speaking,    // TTS 播放中
  waiting,     // 等待孩子回应
  proactive,   // AI 主动引导中
}

/// 儿童聊天主页面 — 完整交互状态机
class ChatScreen extends StatefulWidget {
  const ChatScreen({super.key});

  @override
  State<ChatScreen> createState() => _ChatScreenState();
}

class _ChatScreenState extends State<ChatScreen> {
  // ─── 核心服务 ───
  final ApiClient _api = ApiClient();
  final ScrollController _scrollController = ScrollController();
  final TextEditingController _textController = TextEditingController();

  // ─── 状态 ───
  ChatState _chatState = ChatState.idle;
  List<ChatMessageUi> _messages = [];
  String _sessionId = '';
  String _ageGroup = '5-7';
  String _mode = 'free'; // free/story/game/riddle/quiz

  static const Map<String, String> _modeNames = {
    'free': '自由聊', 'story': '讲故事',
    'game': '玩游戏', 'riddle': '猜谜语', 'quiz': '问答',
  };
  static const Map<String, String> _modeEmojis = {
    'free': '💬', 'story': '📖', 'game': '🎮', 'riddle': '💡', 'quiz': '✅',
  };

  // ─── 定时器 ───
  Timer? _silenceTimer;      // 静音检测（1.5s 不说话 = 发送）
  Timer? _proactiveTimer;    // 主动引导轮询（每 5s）
  int _proactiveRound = 0;   // 当前引导轮次

  @override
  void initState() {
    super.initState();
    _sessionId = DateTime.now().millisecondsSinceEpoch.toString();

    // 欢迎语
    _addAIMessage('你好呀！我是小智，今天我们学什么呀？', emotion: 'happy');
  }

  @override
  void dispose() {
    _cancelAllTimers();
    _scrollController.dispose();
    _textController.dispose();
    _api.dispose();
    super.dispose();
  }

  // ════════════════════════════════════════════════════════
  //  核心状态机
  // ════════════════════════════════════════════════════════

  void _setState(ChatState newState) {
    if (_chatState == newState) return;
    setState(() => _chatState = newState);

    // 状态变化时管理定时器
    switch (newState) {
      case ChatState.listening:
        _cancelProactiveTimer();
        _startSilenceTimer();
        break;

      case ChatState.waiting:
        _startProactiveTimer();
        break;

      case ChatState.proactive:
        _cancelProactiveTimer();
        break;

      case ChatState.idle:
      case ChatState.processing:
      case ChatState.speaking:
        _cancelProactiveTimer();
        _cancelSilenceTimer();
        break;
    }
  }

  // ════════════════════════════════════════════════════════
  //  静音检测
  // ════════════════════════════════════════════════════════

  void _startSilenceTimer() {
    _cancelSilenceTimer();
    _silenceTimer = Timer(const Duration(milliseconds: 1500), () {
      // 1.5 秒没说话 → 把孩子前面录的音频发送出去
      _setState(ChatState.processing);
    });
  }

  void _cancelSilenceTimer() {
    _silenceTimer?.cancel();
    _silenceTimer = null;
  }

  // ════════════════════════════════════════════════════════
  //  主动引导轮询
  // ════════════════════════════════════════════════════════

  void _startProactiveTimer() {
    _cancelProactiveTimer();
    _proactiveTimer = Timer.periodic(const Duration(seconds: 5), (_) async {
      final result = await _api.checkProactive(
        sessionId: _sessionId,
        ageGroup: _ageGroup,
      );
      if (result != null && mounted) {
        _proactiveRound++;
        _setState(ChatState.proactive);
        _addAIMessage(result.reply, emotion: result.emotion);
        _setState(ChatState.waiting);
      }
    });
  }

  void _cancelProactiveTimer() {
    _proactiveTimer?.cancel();
    _proactiveTimer = null;
  }

  void _cancelAllTimers() {
    _cancelSilenceTimer();
    _cancelProactiveTimer();
  }

  // ════════════════════════════════════════════════════════
  //  打断处理
  // ════════════════════════════════════════════════════════

  /// 孩子开始说话（打断任何正在播放的 TTS）
  void _onChildStartedSpeaking() {
    if (_chatState == ChatState.speaking) {
      _cancelAllTimers();
      _setState(ChatState.listening);
    } else if (_chatState == ChatState.waiting) {
      _setState(ChatState.listening);
    }
  }

  /// 孩子停止说话（VAD 检测到说话结束）
  Future<void> _onChildFinishedSpeaking() async {
    if (_chatState != ChatState.listening) return;

    // 启动静音计时器：1.5s 后发送
    _startSilenceTimer();
  }

  /// 发送文本消息（模拟语音识别后的文本）
  Future<void> _sendTextMessage(String text) async {
    if (text.trim().isEmpty) return;

    _cancelAllTimers();
    _proactiveRound = 0;

    setState(() {
      _messages.add(ChatMessageUi(text: text, isUser: true));
      _chatState = ChatState.processing;
    });
    _scrollToBottom();

    try {
      final response = await _api.textChat(
        text: text,
        ageGroup: _ageGroup,
        sessionId: _sessionId,
        mode: _mode,
      );
      if (!mounted) return;

      _addAIMessage(response.reply, emotion: response.emotion);
      _setState(ChatState.speaking);

      // 模拟 TTS 播放时长后进入等待状态
      Future.delayed(const Duration(seconds: 2), () {
        if (mounted) {
          _setState(ChatState.waiting);
          _startListening();
        }
      });
    } catch (e) {
      if (!mounted) return;
      _addAIMessage('哎呀，我走神了，能再说一遍吗？',
          emotion: 'surprised');
      _setState(ChatState.waiting);
    }
  }

  // ════════════════════════════════════════════════════════
  //  UI 辅助方法
  // ════════════════════════════════════════════════════════

  void _addAIMessage(String text, {String emotion = 'happy'}) {
    setState(() {
      _messages.add(ChatMessageUi(
        text: text,
        isUser: false,
        emotion: emotion,
      ));
    });
    _scrollToBottom();
  }

  void _startListening() {
    // 实际集成录音时在此启动麦克风
    _setState(ChatState.waiting);
  }

  void _scrollToBottom() {
    Future.delayed(const Duration(milliseconds: 100), () {
      if (_scrollController.hasClients) {
        _scrollController.animateTo(
          _scrollController.position.maxScrollExtent,
          duration: const Duration(milliseconds: 300),
          curve: Curves.easeOut,
        );
      }
    });
  }

  String _getStateHint() {
    switch (_chatState) {
      case ChatState.idle:
        return '按住按钮和我说说话吧！';
      case ChatState.listening:
        return '我在听呢...';
      case ChatState.processing:
        return '让我想想...';
      case ChatState.speaking:
        return '正在播放...';
      case ChatState.waiting:
        return _proactiveRound > 0 ? '宝宝？' : '继续说呀！';
      case ChatState.proactive:
        return '我来想个话题！';
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Column(
          children: [
            _buildTopBar(),
            _buildCharacterArea(),
            _buildModeSelector(),
            Expanded(child: _buildMessageList()),
            _buildInputArea(),
          ],
        ),
      ),
    );
  }

  Widget _buildModeSelector() {
    final modes = ['free', 'story', 'game', 'riddle', 'quiz'];
    return Container(
      height: 44,
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: ListView.builder(
        scrollDirection: Axis.horizontal,
        padding: const EdgeInsets.symmetric(horizontal: 12),
        itemCount: modes.length,
        itemBuilder: (context, index) {
          final m = modes[index];
          final isActive = _mode == m;
          return Padding(
            padding: const EdgeInsets.symmetric(horizontal: 4),
            child: GestureDetector(
              onTap: () => setState(() => _mode = m),
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 200),
                padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
                decoration: BoxDecoration(
                  color: isActive ? ChildTheme.primaryColor : ChildTheme.backgroundLight,
                  borderRadius: BorderRadius.circular(20),
                  boxShadow: isActive
                      ? [BoxShadow(color: ChildTheme.primaryColor.withValues(alpha: 0.3), blurRadius: 8, offset: const Offset(0, 2))]
                      : null,
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(_modeEmojis[m]!, style: const TextStyle(fontSize: 14)),
                    const SizedBox(width: 4),
                    Text(
                      _modeNames[m]!,
                      style: TextStyle(
                        fontSize: 13,
                        fontWeight: isActive ? FontWeight.bold : FontWeight.normal,
                        color: isActive ? Colors.white : ChildTheme.textSecondary,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          );
        },
      ),
    );
  }

  Widget _buildTopBar() {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      child: Row(
        children: [
          GestureDetector(
            onLongPress: () => Navigator.pushNamed(context, '/parent'),
            child: Container(
              padding: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(12),
              ),
              child: const Icon(Icons.settings_outlined, size: 24),
            ),
          ),
          const Spacer(),
          Text(
            '小智伴学',
            style: TextStyle(
              fontSize: ChildTheme.headlineMedium,
              fontWeight: FontWeight.bold,
              color: ChildTheme.primaryColor,
            ),
          ),
          const Spacer(),
          GestureDetector(
            onTap: () {
              setState(() {
                _ageGroup = _ageGroup == '5-7' ? '2-4' : '5-7';
              });
            },
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              decoration: BoxDecoration(
                color: ChildTheme.secondaryColor.withValues(alpha: 0.2),
                borderRadius: BorderRadius.circular(16),
              ),
              child: Text(
                _ageGroup == '5-7' ? '5-7岁' : '2-4岁',
                style: TextStyle(
                  fontSize: 14,
                  color: ChildTheme.secondaryColor,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildCharacterArea() {
    return Container(
      height: 120,
      margin: const EdgeInsets.symmetric(horizontal: 16),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(ChildTheme.radiusLarge),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.05),
            blurRadius: 15,
            offset: const Offset(0, 4),
          ),
        ],
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Container(
            width: 80,
            height: 80,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              gradient: LinearGradient(
                colors: [
                  ChildTheme.secondaryColor,
                  ChildTheme.secondaryColor.withValues(alpha: 0.7),
                ],
              ),
            ),
            child: Center(
              child: Text(_getStateEmoji(), style: const TextStyle(fontSize: 40)),
            ),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  _getStateHint(),
                  style: const TextStyle(
                    fontSize: 18,
                    color: ChildTheme.textPrimary,
                    height: 1.4,
                  ),
                ),
                if (_chatState == ChatState.processing)
                  Padding(
                    padding: const EdgeInsets.only(top: 8),
                    child: Row(
                      children: [
                        _buildDot(0),
                        _buildDot(200),
                        _buildDot(400),
                      ],
                    ),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildDot(int delayMs) {
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: 0.3, end: 1.0),
      duration: Duration(milliseconds: 600),
      builder: (context, value, child) {
        return Padding(
          padding: const EdgeInsets.only(right: 4),
          child: Container(
            width: 8,
            height: 8,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: ChildTheme.primaryColor.withValues(alpha: value),
            ),
          ),
        );
      },
    );
  }

  Widget _buildMessageList() {
    if (_messages.length <= 1) {
      return Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Text(
              '按住下面的按钮，\n和我说说话吧！',
              textAlign: TextAlign.center,
              style: TextStyle(
                fontSize: 18,
                color: ChildTheme.textSecondary.withValues(alpha: 0.7),
                height: 1.5,
              ),
            ),
          ],
        ),
      );
    }

    return ListView.builder(
      controller: _scrollController,
      padding: const EdgeInsets.only(top: 8, bottom: 16),
      itemCount: _messages.length,
      itemBuilder: (context, index) {
        final msg = _messages[index];
        return ChatBubble(
          text: msg.text,
          isUser: msg.isUser,
          emotion: msg.emotion,
        );
      },
    );
  }

  Widget _buildInputArea() {
    return Container(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
      decoration: BoxDecoration(
        color: Colors.white,
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.05),
            blurRadius: 10,
            offset: const Offset(0, -2),
          ),
        ],
      ),
      child: Row(
        children: [
          Expanded(
            child: Container(
              decoration: BoxDecoration(
                color: ChildTheme.backgroundLight,
                borderRadius: BorderRadius.circular(ChildTheme.radiusLarge),
              ),
              child: TextField(
                controller: _textController,
                decoration: InputDecoration(
                  hintText: '打字和我说...',
                  hintStyle: TextStyle(
                    color: ChildTheme.textSecondary.withValues(alpha: 0.5),
                  ),
                  border: InputBorder.none,
                  contentPadding: const EdgeInsets.symmetric(
                    horizontal: 20,
                    vertical: 14,
                  ),
                ),
                style: const TextStyle(fontSize: 16),
                textInputAction: TextInputAction.send,
                onSubmitted: _sendTextMessage,
              ),
            ),
          ),
          const SizedBox(width: 12),
          GestureDetector(
            onTap: () => _sendTextMessage(_textController.text),
            child: Container(
              width: 48,
              height: 48,
              decoration: BoxDecoration(
                color: ChildTheme.primaryColor,
                borderRadius: BorderRadius.circular(16),
              ),
              child: const Icon(Icons.send_rounded, color: Colors.white, size: 22),
            ),
          ),
          const SizedBox(width: 8),
          RecordButton(
            onRecordStart: _onChildStartedSpeaking,
            onRecordEnd: _onChildFinishedSpeaking,
          ),
        ],
      ),
    );
  }

  String _getStateEmoji() {
    switch (_chatState) {
      case ChatState.idle:
        return '😊';
      case ChatState.listening:
        return '👂';
      case ChatState.processing:
        return '🤔';
      case ChatState.speaking:
        return '🗣️';
      case ChatState.waiting:
        return _proactiveRound > 0 ? '🤨' : '😊';
      case ChatState.proactive:
        return '💡';
    }
  }
}

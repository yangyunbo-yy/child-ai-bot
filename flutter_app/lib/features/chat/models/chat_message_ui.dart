/// 聊天消息 UI 模型
class ChatMessageUi {
  final String text;
  final bool isUser; // true=孩子, false=AI
  final DateTime timestamp;
  final String emotion; // ai 消息的表情状态

  ChatMessageUi({
    required this.text,
    required this.isUser,
    DateTime? timestamp,
    this.emotion = 'happy',
  }) : timestamp = timestamp ?? DateTime.now();
}

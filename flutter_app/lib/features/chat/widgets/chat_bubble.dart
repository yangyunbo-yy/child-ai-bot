import 'package:flutter/material.dart';
import '../../../core/theme/child_theme.dart';

/// 对话气泡
class ChatBubble extends StatelessWidget {
  final String text;
  final bool isUser;
  final String emotion;

  const ChatBubble({
    super.key,
    required this.text,
    required this.isUser,
    this.emotion = 'happy',
  });

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
      child: Row(
        mainAxisAlignment: isUser ? MainAxisAlignment.end : MainAxisAlignment.start,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          // AI 头像
          if (!isUser) _buildAvatar(),
          const SizedBox(width: 8),

          // 气泡
          Flexible(
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
              decoration: BoxDecoration(
                color: isUser ? ChildTheme.bubbleChild : ChildTheme.bubbleBot,
                borderRadius: BorderRadius.only(
                  topLeft: const Radius.circular(ChildTheme.radiusMedium),
                  topRight: const Radius.circular(ChildTheme.radiusMedium),
                  bottomLeft: Radius.circular(
                    isUser ? ChildTheme.radiusMedium : ChildTheme.radiusSmall,
                  ),
                  bottomRight: Radius.circular(
                    isUser ? ChildTheme.radiusSmall : ChildTheme.radiusMedium,
                  ),
                ),
                boxShadow: [
                  BoxShadow(
                    color: Colors.black.withValues(alpha: 0.05),
                    blurRadius: 8,
                    offset: const Offset(0, 2),
                  ),
                ],
              ),
              child: Text(
                text,
                style: TextStyle(
                  fontSize: isUser ? ChildTheme.bodyLarge : ChildTheme.bodyMedium,
                  color: ChildTheme.textPrimary,
                  height: 1.4,
                ),
              ),
            ),
          ),
          const SizedBox(width: 8),

          // 用户头像
          if (isUser) _buildAvatar(isUser: true),
        ],
      ),
    );
  }

  Widget _buildAvatar({bool isUser = false}) {
    return Container(
      width: 36,
      height: 36,
      decoration: BoxDecoration(
        shape: BoxShape.circle,
        color: isUser
            ? ChildTheme.primaryLight
            : ChildTheme.secondaryColor,
      ),
      child: Icon(
        isUser ? Icons.child_care : Icons.smart_toy,
        color: Colors.white,
        size: 20,
      ),
    );
  }
}

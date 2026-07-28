import 'package:flutter/material.dart';
import '../../../core/theme/child_theme.dart';

/// 录音按钮 — 按住说话，松开发送
class RecordButton extends StatefulWidget {
  final VoidCallback? onRecordStart;
  final VoidCallback? onRecordEnd;

  const RecordButton({
    super.key,
    this.onRecordStart,
    this.onRecordEnd,
  });

  @override
  State<RecordButton> createState() => _RecordButtonState();
}

class _RecordButtonState extends State<RecordButton> {
  bool _isPressed = false;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTapDown: (_) {
        setState(() => _isPressed = true);
        widget.onRecordStart?.call();
      },
      onTapUp: (_) {
        setState(() => _isPressed = false);
        widget.onRecordEnd?.call();
      },
      onTapCancel: () {
        setState(() => _isPressed = false);
        widget.onRecordEnd?.call();
      },
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 150),
        width: _isPressed ? 90 : 80,
        height: _isPressed ? 90 : 80,
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          gradient: _isPressed
              ? const LinearGradient(
                  colors: [ChildTheme.primaryDark, ChildTheme.primaryColor],
                )
              : const LinearGradient(
                  colors: [ChildTheme.primaryColor, ChildTheme.primaryLight],
                ),
          boxShadow: [
            BoxShadow(
              color: ChildTheme.primaryColor.withValues(alpha: _isPressed ? 0.6 : 0.3),
              blurRadius: _isPressed ? 20 : 12,
              offset: const Offset(0, 4),
            ),
          ],
        ),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(
              _isPressed ? Icons.mic : Icons.mic_none,
              color: Colors.white,
              size: _isPressed ? 36 : 32,
            ),
            if (!_isPressed)
              Text(
                '按住说',
                style: TextStyle(
                  color: Colors.white.withValues(alpha: 0.9),
                  fontSize: 10,
                  fontWeight: FontWeight.w500,
                ),
              ),
          ],
        ),
      ),
    );
  }
}

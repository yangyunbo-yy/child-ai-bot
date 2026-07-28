import 'package:flutter/material.dart';
import '../../../core/theme/child_theme.dart';

/// 模式选择页面 — 点击进入儿童模式，长按齿轮进入家长面板
class ModeSelectScreen extends StatelessWidget {
  const ModeSelectScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              const Spacer(flex: 2),

              // 角色大图标
              Container(
                width: 160,
                height: 160,
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  gradient: const LinearGradient(
                    colors: [ChildTheme.secondaryColor, ChildTheme.primaryColor],
                    begin: Alignment.topLeft,
                    end: Alignment.bottomRight,
                  ),
                  boxShadow: [
                    BoxShadow(
                      color: ChildTheme.primaryColor.withValues(alpha: 0.3),
                      blurRadius: 30,
                      offset: const Offset(0, 10),
                    ),
                  ],
                ),
                child: const Center(
                  child: Text('🤖', style: TextStyle(fontSize: 72)),
                ),
              ),

              const SizedBox(height: 24),

              // 标题
              const Text(
                '小智伴学',
                style: TextStyle(
                  fontSize: 40,
                  fontWeight: FontWeight.bold,
                  color: ChildTheme.primaryColor,
                ),
              ),

              const SizedBox(height: 8),

              Text(
                '你的 AI 学习小伙伴',
                style: TextStyle(
                  fontSize: 18,
                  color: ChildTheme.textSecondary,
                ),
              ),

              const Spacer(),

              // 开始按钮
              GestureDetector(
                onTap: () {
                  Navigator.pushReplacementNamed(context, '/chat');
                },
                child: Container(
                  width: 200,
                  height: 60,
                  decoration: BoxDecoration(
                    gradient: const LinearGradient(
                      colors: [ChildTheme.primaryColor, ChildTheme.primaryLight],
                    ),
                    borderRadius: BorderRadius.circular(ChildTheme.radiusXLarge),
                    boxShadow: [
                      BoxShadow(
                        color: ChildTheme.primaryColor.withValues(alpha: 0.4),
                        blurRadius: 20,
                        offset: const Offset(0, 8),
                      ),
                    ],
                  ),
                  child: const Center(
                    child: Text(
                      '开始学习 🎉',
                      style: TextStyle(
                        fontSize: 22,
                        fontWeight: FontWeight.bold,
                        color: Colors.white,
                      ),
                    ),
                  ),
                ),
              ),

              const SizedBox(height: 16),

              // 家长入口
              GestureDetector(
                onLongPress: () {
                  Navigator.pushNamed(context, '/parent');
                },
                child: Text(
                  '长按进入家长设置',
                  style: TextStyle(
                    fontSize: 14,
                    color: ChildTheme.textSecondary.withValues(alpha: 0.5),
                  ),
                ),
              ),

              const Spacer(flex: 2),
            ],
          ),
        ),
      ),
    );
  }
}

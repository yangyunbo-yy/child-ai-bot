import 'package:flutter/material.dart';
import 'core/theme/child_theme.dart';
import 'core/theme/parent_theme.dart';
import 'features/splash/screens/mode_select_screen.dart';
import 'features/chat/screens/chat_screen.dart';
import 'features/parent/screens/settings_screen.dart';

/// AI 儿童学习伴侣 — 应用入口路由
class AiBotApp extends StatelessWidget {
  const AiBotApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '小智伴学',
      debugShowCheckedModeBanner: false,

      // 儿童模式主题（默认）
      theme: ChildTheme.themeData,

      // 家长面板主题
      darkTheme: ParentTheme.themeData,
      themeMode: ThemeMode.light,

      // 路由
      initialRoute: '/',
      routes: {
        '/': (_) => const ModeSelectScreen(),
        '/chat': (_) => const ChatScreen(),
        '/parent': (_) => const SettingsScreen(),
      },
    );
  }
}

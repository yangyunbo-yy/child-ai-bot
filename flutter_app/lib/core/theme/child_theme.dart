import 'package:flutter/material.dart';

/// 儿童模式主题 — 明亮、圆润、多彩
class ChildTheme {
  ChildTheme._();

  // 主色调 — 温暖活泼的橙色系
  static const Color primaryColor = Color(0xFFFF8C42);
  static const Color primaryLight = Color(0xFFFFB07A);
  static const Color primaryDark = Color(0xFFE07020);

  // 辅助色
  static const Color secondaryColor = Color(0xFF4FC3F7); // 天蓝
  static const Color accentGreen = Color(0xFF66BB6A); // 草绿
  static const Color accentPurple = Color(0xFFAB47BC); // 紫
  static const Color accentPink = Color(0xFFEC407A); // 粉

  // 背景色
  static const Color backgroundLight = Color(0xFFFFF8F0);
  static const Color backgroundCard = Colors.white;

  // 气泡色
  static const Color bubbleChild = Color(0xFFFFF3E0);
  static const Color bubbleBot = Colors.white;

  // 文字色
  static const Color textPrimary = Color(0xFF333333);
  static const Color textSecondary = Color(0xFF888888);
  static const Color textOnPrimary = Colors.white;

  // 字号 — 儿童友好的大号字体
  static const double displayLarge = 48;
  static const double displayMedium = 36;
  static const double headlineLarge = 28;
  static const double headlineMedium = 24;
  static const double bodyLarge = 20;
  static const double bodyMedium = 18;
  static const double bodySmall = 16;

  // 圆角 — 超圆润
  static const double radiusSmall = 12;
  static const double radiusMedium = 20;
  static const double radiusLarge = 28;
  static const double radiusXLarge = 40;

  static ThemeData get themeData {
    return ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.light(
        primary: primaryColor,
        secondary: secondaryColor,
        surface: backgroundLight,
      ),
      scaffoldBackgroundColor: backgroundLight,
      fontFamily: 'Roboto',
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: primaryColor,
          foregroundColor: textOnPrimary,
          textStyle: const TextStyle(
            fontSize: bodyLarge,
            fontWeight: FontWeight.bold,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(radiusLarge),
          ),
          padding: const EdgeInsets.symmetric(horizontal: 32, vertical: 16),
        ),
      ),
    );
  }
}

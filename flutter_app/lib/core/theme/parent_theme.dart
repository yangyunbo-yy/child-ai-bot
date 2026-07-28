import 'package:flutter/material.dart';
import 'child_theme.dart';

/// 家长面板主题 — 简约清晰
class ParentTheme {
  ParentTheme._();

  static const Color primaryColor = Color(0xFF37474F);
  static const Color accentColor = Color(0xFF42A5F5);

  static ThemeData get themeData {
    return ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.light(
        primary: primaryColor,
        secondary: accentColor,
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: primaryColor,
        foregroundColor: Colors.white,
        elevation: 0,
      ),
      fontFamily: 'Roboto',
    );
  }
}

import 'package:shared_preferences/shared_preferences.dart';
import '../../shared/constants/app_constants.dart';

/// 环境配置 — 从 SharedPreferences 读取
class EnvConfig {
  static EnvConfig? _instance;
  late SharedPreferences _prefs;

  EnvConfig._();

  static Future<EnvConfig> getInstance() async {
    if (_instance == null) {
      _instance = EnvConfig._();
      _instance!._prefs = await SharedPreferences.getInstance();
    }
    return _instance!;
  }

  // === API ===
  String get baseUrl =>
      _prefs.getString(AppConstants.prefBaseUrl) ?? AppConstants.defaultBaseUrl;

  Future<void> setBaseUrl(String url) =>
      _prefs.setString(AppConstants.prefBaseUrl, url);

  String get chatUrl => '$baseUrl${AppConstants.apiPrefix}/chat/voice';
  String get textChatUrl => '$baseUrl${AppConstants.apiPrefix}/chat/text';
  String get wsChatUrl => '$baseUrl${AppConstants.apiPrefix}/chat/stream';

  // === 孩子信息 ===
  String get childName =>
      _prefs.getString(AppConstants.prefChildName) ?? '宝宝';

  Future<void> setChildName(String name) =>
      _prefs.setString(AppConstants.prefChildName, name);

  String get ageGroup => _prefs.getString(AppConstants.prefAgeGroup) ?? '2-4';

  Future<void> setAgeGroup(String age) =>
      _prefs.setString(AppConstants.prefAgeGroup, age);

  // === 家长模式 ===
  bool get isParentMode =>
      _prefs.getBool(AppConstants.prefIsParentMode) ?? false;

  Future<void> setIsParentMode(bool value) =>
      _prefs.setBool(AppConstants.prefIsParentMode, value);

  String get parentPassword =>
      _prefs.getString(AppConstants.prefParentPassword) ?? '1234';

  Future<void> setParentPassword(String pw) =>
      _prefs.setString(AppConstants.prefParentPassword, pw);
}

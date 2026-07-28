/// 应用配置常量
class AppConstants {
  AppConstants._();

  static const String appName = '小智伴学';
  static const String appVersion = '1.0.0';

  // API 配置
  static const String defaultBaseUrl = 'http://10.0.2.2:8080'; // Android 模拟器访问宿主机
  static const String apiPrefix = '/api/v1';
  static const Duration requestTimeout = Duration(seconds: 30);

  // 音频配置
  static const int sampleRate = 16000;
  static const int maxRecordingDuration = 30; // 秒

  // 对话配置
  static const int maxHistoryLength = 10;
  static const int silenceTimeoutMs = 1500;

  // 存储 Key
  static const String prefBaseUrl = 'base_url';
  static const String prefAgeGroup = 'age_group';
  static const String prefChildName = 'child_name';
  static const String prefIsParentMode = 'is_parent_mode';
  static const String prefParentPassword = 'parent_password';
}

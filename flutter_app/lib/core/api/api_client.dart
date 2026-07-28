import 'dart:async';
import 'dart:convert';
import 'package:http/http.dart' as http;
import '../../shared/constants/app_constants.dart';

/// 后端 API 客户端
class ApiClient {
  http.Client _client = http.Client();
  String _baseUrl;

  ApiClient({String? baseUrl})
      : _baseUrl = baseUrl ?? AppConstants.defaultBaseUrl;

  // ==================== 文本对话 ====================

  /// 发送文本消息进行对话
  Future<ChatResponse> textChat({
    required String text,
    String ageGroup = '5-7',
    String? sessionId,
    List<String>? newWords,
    String? childName,
    String? mode,
  }) async {
    final url = Uri.parse('$_baseUrl/api/v1/chat/text');
    final body = {
      'text': text,
      'ageGroup': ageGroup,
      if (sessionId != null) 'sessionId': sessionId,
      if (childName != null) 'childName': childName,
      if (mode != null) 'mode': mode,
    };

    final response = await _client.post(
      url,
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode(body),
    );

    if (response.statusCode == 200) {
      return ChatResponse.fromJson(jsonDecode(response.body));
    }
    throw ApiException(response.statusCode, response.body);
  }

  /// 语音识别: 音频 → 文本 (直接调 ASR sidecar)
  Future<AsrResult> transcribe(http.MultipartFile audioFile) async {
    final url = Uri.parse('${_getAsrUrl()}/asr/transcribe');
    final request = http.MultipartRequest('POST', url);
    request.files.add(audioFile);

    final streamed = await request.send();
    final response = await http.Response.fromStream(streamed);

    if (response.statusCode == 200) {
      return AsrResult.fromJson(jsonDecode(response.body));
    }
    throw ApiException(response.statusCode, response.body);
  }

  /// 语音合成: 文本 → 音频 (直接调 TTS sidecar)
  Future<List<int>> synthesize(String text) async {
    final url = Uri.parse('${_getTtsUrl()}/tts/synthesize');
    final response = await _client.post(
      url,
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({'text': text}),
    );

    if (response.statusCode == 200) {
      return response.bodyBytes.toList();
    }
    throw ApiException(response.statusCode, response.body);
  }

  // ==================== 主动引导 ====================

  /// 检查是否需要主动引导
  /// 返回 null 表示不需要引导
  Future<ChatResponse?> checkProactive({
    required String sessionId,
    String ageGroup = '5-7',
  }) async {
    final url = Uri.parse(
      '$_baseUrl/api/v1/chat/proactive'
      '?sessionId=${Uri.encodeComponent(sessionId)}'
      '&ageGroup=${Uri.encodeComponent(ageGroup)}',
    );

    try {
      final response = await _client.get(url);
      if (response.statusCode == 200) {
        final result = ChatResponse.fromJson(jsonDecode(response.body));
        return result.proactive ? result : null;
      }
    } catch (_) {
      // 静默失败，下次再试
    }
    return null;
  }

  // ==================== 健康检查 ====================

  /// 检查后端连通性
  Future<bool> healthCheck() async {
    try {
      final url = Uri.parse('$_baseUrl/api/v1/chat/health');
      final response = await _client.get(url).timeout(const Duration(seconds: 3));
      return response.statusCode == 200;
    } catch (_) {
      return false;
    }
  }

  // ==================== 内部 ====================

  String _getAsrUrl() {
    // 默认 ASR sidecar 地址
    return 'http://localhost:8001';
  }

  String _getTtsUrl() {
    // 默认 TTS sidecar 地址
    return 'http://localhost:8002';
  }

  void dispose() {
    _client.close();
  }
}

// ==================== 数据模型 ====================

class ChatResponse {
  final String reply;
  final String emotion;
  final List<String> words;
  final String modelSource;
  final bool proactive;

  ChatResponse({
    required this.reply,
    this.emotion = 'happy',
    this.words = const [],
    this.modelSource = 'ollama',
    this.proactive = false,
  });

  factory ChatResponse.fromJson(Map<String, dynamic> json) {
    return ChatResponse(
      reply: json['reply'] as String? ?? '',
      emotion: json['emotion'] as String? ?? 'happy',
      words: (json['words'] as List?)?.map((e) => e.toString()).toList() ?? [],
      modelSource: json['modelSource'] as String? ?? 'ollama',
      proactive: json['proactive'] as bool? ?? false,
    );
  }
}

class AsrResult {
  final String text;
  final String language;
  final int durationMs;

  AsrResult({
    required this.text,
    this.language = 'zh',
    this.durationMs = 0,
  });

  factory AsrResult.fromJson(Map<String, dynamic> json) {
    return AsrResult(
      text: json['text'] as String? ?? '',
      language: json['language'] as String? ?? 'zh',
      durationMs: json['durationMs'] as int? ?? 0,
    );
  }
}

class ApiException implements Exception {
  final int statusCode;
  final String body;

  ApiException(this.statusCode, this.body);

  @override
  String toString() => 'ApiException($statusCode): $body';
}

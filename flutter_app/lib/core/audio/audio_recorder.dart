import 'dart:io';
import 'dart:typed_data';
import 'package:record/record.dart';
import 'package:permission_handler/permission_handler.dart';

/// 音频录制服务
class AudioRecorderService {
  final AudioRecorder _recorder = AudioRecorder();
  bool _isRecording = false;

  bool get isRecording => _isRecording;

  /// 请求麦克风权限
  Future<bool> requestPermission() async {
    final status = await Permission.microphone.request();
    return status.isGranted;
  }

  /// 开始录音
  Future<void> startRecording() async {
    if (_isRecording) return;

    final hasPermission = await requestPermission();
    if (!hasPermission) {
      throw Exception('麦克风权限被拒绝');
    }

    await _recorder.start(const RecordConfig(
      encoder: AudioEncoder.wav,
      numChannels: 1,     // 单声道
      sampleRate: 16000,  // 16kHz，Whisper 推荐
      bitRate: 256000,
    ));

    _isRecording = true;
  }

  /// 停止录音并返回音频字节
  Future<Uint8List?> stopRecording() async {
    if (!_isRecording) return null;
    _isRecording = false;

    final path = await _recorder.stop();
    if (path == null) return null;

    final file = File(path);
    if (!await file.exists()) return null;

    return await file.readAsBytes();
  }

  /// 获取录音文件路径
  Future<String?> stopAndGetPath() async {
    if (!_isRecording) return null;
    _isRecording = false;
    return await _recorder.stop();
  }

  /// 是否有麦克风权限
  Future<bool> hasPermission() async {
    return await Permission.microphone.isGranted;
  }

  void dispose() {
    _recorder.dispose();
  }
}

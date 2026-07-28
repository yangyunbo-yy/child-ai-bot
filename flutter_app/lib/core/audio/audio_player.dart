import 'dart:typed_data';
import 'package:audioplayers/audioplayers.dart';

/// 音频播放服务
class AudioPlayerService {
  final AudioPlayer _player = AudioPlayer();
  bool _isPlaying = false;
  VoidCallback? onPlayComplete;

  bool get isPlaying => _isPlaying;

  /// 播放 WAV 音频字节
  Future<void> playBytes(Uint8List audioData) async {
    await stop();

    // 将字节写入临时文件
    final tempDir = await _getTempDir();
    final tempFile = java.io.File('${tempDir.path}/temp_audio_${DateTime.now().millisecondsSinceEpoch}.wav');
    await tempFile.writeAsBytes(audioData);

    _isPlaying = true;
    await _player.play(DeviceFileSource(tempFile.path));

    _player.onPlayerComplete.listen((_) {
      _isPlaying = false;
      // 清理临时文件
      tempFile.delete();
      onPlayComplete?.call();
    });
  }

  /// 播放 URL 音频
  Future<void> playUrl(String url) async {
    await stop();
    _isPlaying = true;
    await _player.play(UrlSource(url));

    _player.onPlayerComplete.listen((_) {
      _isPlaying = false;
      onPlayComplete?.call();
    });
  }

  /// 停止播放
  Future<void> stop() async {
    _isPlaying = false;
    await _player.stop();
  }

  Future<Directory> _getTempDir() async {
    // 实际实现使用 path_provider
    throw UnimplementedError('Use path_provider.getTemporaryDirectory()');
  }

  void dispose() {
    _player.dispose();
  }
}

// 占位类型
class VoidCallback = void Function();
class Directory {
  String path;
}

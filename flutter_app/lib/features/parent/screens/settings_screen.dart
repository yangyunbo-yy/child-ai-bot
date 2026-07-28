import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../../../core/api/api_client.dart';
import '../../../core/theme/child_theme.dart';

/// 家长设置页面
class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  final _api = ApiClient();
  final _urlController = TextEditingController();
  String _statusText = '检查中...';
  bool _isConnected = false;

  @override
  void initState() {
    super.initState();
    _urlController.text = _api.baseUrl;
    _checkConnection();
  }

  @override
  void dispose() {
    _urlController.dispose();
    _api.dispose();
    super.dispose();
  }

  Future<void> _checkConnection() async {
    setState(() => _statusText = '检查中...');
    final ok = await _api.healthCheck();
    setState(() {
      _isConnected = ok;
      _statusText = ok ? '✅ 已连接' : '❌ 无法连接';
    });
  }

  Future<void> _saveUrl() async {
    await _api.setBaseUrl(_urlController.text.trim());
    _checkConnection();
    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('服务器地址已保存')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('家长设置'),
        backgroundColor: Colors.white,
        foregroundColor: ChildTheme.textPrimary,
        elevation: 0,
      ),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          // ─── 服务器连接 ───
          _buildSectionTitle('服务器连接'),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  TextField(
                    controller: _urlController,
                    decoration: const InputDecoration(
                      labelText: '服务器地址',
                      hintText: 'http://192.168.1.100:8080',
                      border: OutlineInputBorder(),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      Text(_statusText),
                      const Spacer(),
                      TextButton(
                        onPressed: _checkConnection,
                        child: const Text('测试连接'),
                      ),
                      FilledButton(
                        onPressed: _saveUrl,
                        child: const Text('保存'),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          ),

          const SizedBox(height: 24),

          // ─── 孩子信息 ───
          _buildSectionTitle('孩子信息'),
          Card(
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                children: [
                  ListTile(
                    title: const Text('年龄段'),
                    subtitle: Text('5-7岁'),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: () {},
                  ),
                  const Divider(),
                  ListTile(
                    title: const Text('孩子姓名'),
                    subtitle: const Text('未设置'),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: () {},
                  ),
                ],
              ),
            ),
          ),

          const SizedBox(height: 24),

          // ─── 关于 ───
          _buildSectionTitle('关于'),
          Card(
            child: Column(
              children: [
                const ListTile(
                  leading: Icon(Icons.info_outline),
                  title: Text('版本'),
                  subtitle: Text('v1.0.0'),
                ),
                const Divider(),
                ListTile(
                  leading: const Icon(Icons.memory),
                  title: const Text('AI 模型'),
                  subtitle: Text('Ollama + Qwen2.5'),
                ),
              ],
            ),
          ),

          const SizedBox(height: 24),

          // ─── 其他 ───
          Card(
            child: Column(
              children: [
                ListTile(
                  leading: const Icon(Icons.delete_outline, color: Colors.red),
                  title: const Text('清除对话记录'),
                  onTap: () {},
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildSectionTitle(String title) {
    return Padding(
      padding: const EdgeInsets.only(left: 4, bottom: 8),
      child: Text(
        title,
        style: const TextStyle(
          fontSize: 16,
          fontWeight: FontWeight.bold,
          color: ChildTheme.textSecondary,
        ),
      ),
    );
  }
}

import 'package:flutter/foundation.dart';
// Flutter 3.50's bundled Material library has an upstream deprecation annotation,
// but its suggested `material_ui` package is not included in this SDK yet.
// ignore: deprecated_member_use
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() => runApp(const KeySathiApp());

const ink = Color(0xFF10211C);
const muted = Color(0xFF75817B);
const mint = Color(0xFFB8F36B);
const canvas = Color(0xFFF5F7F2);

class KeySathiApp extends StatelessWidget {
  const KeySathiApp({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'KeySathi AI',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      useMaterial3: true,
      scaffoldBackgroundColor: canvas,
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF3E755B)),
      fontFamily: 'Roboto',
    ),
    home: const HomeScreen(),
  );
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> with WidgetsBindingObserver {
  static const _keyboardChannel = MethodChannel(
    'com.keshab1997.keysathi_ai/keyboard',
  );
  int selectedAction = 0;
  bool keyboardEnabled = false;
  bool keyboardSelected = false;
  final actions = const ['Reply', 'Rewrite', 'Fix', 'Translate'];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _refreshKeyboardStatus();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _refreshKeyboardStatus();
  }

  Future<void> _refreshKeyboardStatus() async {
    if (defaultTargetPlatform != TargetPlatform.android) return;
    try {
      final status = await _keyboardChannel.invokeMapMethod<String, bool>(
        'status',
      );
      if (!mounted || status == null) return;
      setState(() {
        keyboardEnabled = status['enabled'] ?? false;
        keyboardSelected = status['selected'] ?? false;
      });
    } on PlatformException {
      // Keep the setup checklist safely incomplete if Android cannot report state.
    } on MissingPluginException {
      // Web preview and tests do not provide the Android keyboard channel.
    }
  }

  Future<void> _openKeyboardSettings() async {
    if (defaultTargetPlatform != TargetPlatform.android) {
      _showSetupPreviewMessage();
      return;
    }
    try {
      await _keyboardChannel.invokeMethod<void>('openSettings');
    } on PlatformException {
      _showSetupPreviewMessage();
    } on MissingPluginException {
      _showSetupPreviewMessage();
    }
  }

  Future<void> _chooseKeyboard() async {
    if (defaultTargetPlatform != TargetPlatform.android) {
      _showSetupPreviewMessage();
      return;
    }
    await _refreshKeyboardStatus();
    if (!keyboardEnabled) {
      await _openKeyboardSettings();
      return;
    }
    try {
      await _keyboardChannel.invokeMethod<void>('showPicker');
    } on PlatformException {
      _showSetupPreviewMessage();
    } on MissingPluginException {
      _showSetupPreviewMessage();
    }
  }

  void _showSetupPreviewMessage() {
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('Keyboard setup is available in the Android app.'),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.fromLTRB(22, 14, 22, 32),
          children: [
            Row(
              children: [
                Container(
                  width: 44,
                  height: 44,
                  decoration: BoxDecoration(
                    color: ink,
                    borderRadius: BorderRadius.circular(15),
                  ),
                  child: const Icon(
                    Icons.keyboard_alt_rounded,
                    color: mint,
                    size: 24,
                  ),
                ),
                const SizedBox(width: 11),
                const Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'KeySathi',
                      style: TextStyle(
                        fontSize: 19,
                        fontWeight: FontWeight.w800,
                        color: ink,
                        letterSpacing: -.5,
                      ),
                    ),
                    Text(
                      'AI KEYBOARD',
                      style: TextStyle(
                        fontSize: 9,
                        letterSpacing: 2.1,
                        fontWeight: FontWeight.w700,
                        color: muted,
                      ),
                    ),
                  ],
                ),
                const Spacer(),
                IconButton.filledTonal(
                  tooltip: 'Settings',
                  onPressed: () => _showSettings(context),
                  icon: const Icon(Icons.tune_rounded),
                  style: IconButton.styleFrom(
                    backgroundColor: Colors.white,
                    foregroundColor: ink,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 25),
            Container(
              padding: const EdgeInsets.all(23),
              decoration: BoxDecoration(
                color: ink,
                borderRadius: BorderRadius.circular(28),
                gradient: const LinearGradient(
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                  colors: [Color(0xFF18352B), Color(0xFF0C1916)],
                ),
                boxShadow: [
                  BoxShadow(
                    color: ink.withValues(alpha: .14),
                    blurRadius: 28,
                    offset: const Offset(0, 14),
                  ),
                ],
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Container(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 10,
                          vertical: 6,
                        ),
                        decoration: BoxDecoration(
                          color: mint.withValues(alpha: .13),
                          borderRadius: BorderRadius.circular(20),
                        ),
                        child: const Row(
                          children: [
                            Icon(Icons.auto_awesome, size: 13, color: mint),
                            SizedBox(width: 5),
                            Text(
                              'YOUR AI WRITING SIDEKICK',
                              style: TextStyle(
                                color: mint,
                                fontSize: 9,
                                letterSpacing: 1.1,
                                fontWeight: FontWeight.w800,
                              ),
                            ),
                          ],
                        ),
                      ),
                      const Spacer(),
                      const Icon(Icons.circle, size: 8, color: mint),
                      const SizedBox(width: 6),
                      const Text(
                        'READY',
                        style: TextStyle(
                          color: Colors.white60,
                          fontSize: 9,
                          letterSpacing: 1.2,
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 23),
                  const Text(
                    'Your words.\nA little more you.',
                    style: TextStyle(
                      color: Colors.white,
                      fontSize: 31,
                      height: 1.08,
                      letterSpacing: -1.1,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
                  const SizedBox(height: 11),
                  const Text(
                    'Write naturally. Let AI help with the hard part.',
                    style: TextStyle(
                      color: Colors.white60,
                      fontSize: 13,
                      height: 1.45,
                    ),
                  ),
                  const SizedBox(height: 23),
                  _KeyboardPreview(action: actions[selectedAction]),
                ],
              ),
            ),
            const SizedBox(height: 25),
            Row(
              children: [
                const Expanded(
                  child: Text(
                    'Made for the moment',
                    style: TextStyle(
                      color: ink,
                      fontSize: 18,
                      fontWeight: FontWeight.w800,
                      letterSpacing: -.4,
                    ),
                  ),
                ),
                Text(
                  '4 QUICK TOOLS',
                  style: TextStyle(
                    color: muted.withValues(alpha: .85),
                    fontSize: 9,
                    fontWeight: FontWeight.w800,
                    letterSpacing: 1.1,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 13),
            Wrap(
              spacing: 9,
              runSpacing: 9,
              children: List.generate(
                actions.length,
                (i) => _ActionChip(
                  label: actions[i],
                  icon: [
                    Icons.reply_rounded,
                    Icons.auto_fix_high_rounded,
                    Icons.spellcheck_rounded,
                    Icons.translate_rounded,
                  ][i],
                  selected: selectedAction == i,
                  onTap: () => setState(() => selectedAction = i),
                ),
              ),
            ),
            const SizedBox(height: 24),
            Container(
              padding: const EdgeInsets.all(17),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(22),
                border: Border.all(color: const Color(0xFFE9EDE6)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Container(
                        width: 36,
                        height: 36,
                        decoration: BoxDecoration(
                          color: const Color(0xFFF0F5E9),
                          borderRadius: BorderRadius.circular(12),
                        ),
                        child: const Icon(
                          Icons.keyboard_rounded,
                          color: Color(0xFF47684C),
                          size: 19,
                        ),
                      ),
                      const SizedBox(width: 11),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Text(
                              'Your keyboard, ready when you are',
                              style: TextStyle(
                                color: ink,
                                fontSize: 13,
                                fontWeight: FontWeight.w800,
                              ),
                            ),
                            SizedBox(height: 3),
                            Text(
                              keyboardSelected
                                  ? 'KeySathi is your current keyboard'
                                  : 'Two quick steps to turn on KeySathi',
                              style: TextStyle(color: muted, fontSize: 11),
                            ),
                          ],
                        ),
                      ),
                      Icon(
                        keyboardSelected
                            ? Icons.check_circle_rounded
                            : Icons.arrow_forward_ios_rounded,
                        size: 16,
                        color: keyboardSelected
                            ? const Color(0xFF54964D)
                            : muted,
                      ),
                    ],
                  ),
                  const SizedBox(height: 15),
                  _SetupStep(
                    number: '1',
                    title: 'Enable KeySathi keyboard',
                    done: keyboardEnabled,
                    onTap: _openKeyboardSettings,
                  ),
                  const SizedBox(height: 8),
                  _SetupStep(
                    number: '2',
                    title: 'Choose it as your default',
                    done: keyboardSelected,
                    onTap: _chooseKeyboard,
                  ),
                ],
              ),
            ),
            const SizedBox(height: 15),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
              decoration: BoxDecoration(
                color: const Color(0xFFEAF2E4),
                borderRadius: BorderRadius.circular(16),
              ),
              child: const Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Icon(
                    Icons.shield_outlined,
                    color: Color(0xFF4D754B),
                    size: 17,
                  ),
                  SizedBox(width: 9),
                  Expanded(
                    child: Text(
                      'Your typing stays yours. AI only sees text when you choose an AI action.',
                      style: TextStyle(
                        color: Color(0xFF486246),
                        height: 1.35,
                        fontSize: 11,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 22),
            Center(
              child: Text(
                'BUILT FOR BETTER CONVERSATIONS  ·  BETA',
                style: TextStyle(
                  color: muted.withValues(alpha: .8),
                  fontSize: 8,
                  letterSpacing: 1.15,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
      ),
      bottomNavigationBar: NavigationBar(
        height: 66,
        backgroundColor: Colors.white,
        indicatorColor: const Color(0xFFEAF3DE),
        selectedIndex: 0,
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_rounded), label: 'Home'),
          NavigationDestination(
            icon: Icon(Icons.history_rounded),
            label: 'History',
          ),
          NavigationDestination(
            icon: Icon(Icons.person_outline_rounded),
            label: 'You',
          ),
        ],
        onDestinationSelected: (i) {
          if (i != 0) _showComingSoon(context);
        },
      ),
    );
  }

  void _showSettings(BuildContext context) => showModalBottomSheet<void>(
    context: context,
    showDragHandle: true,
    builder: (context) => SafeArea(
      child: Padding(
        padding: EdgeInsets.fromLTRB(24, 4, 24, 28),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Preferences',
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800),
            ),
            SizedBox(height: 18),
            ListTile(
              leading: Icon(Icons.language_rounded),
              title: Text('Languages'),
              subtitle: Text('English · বাংলা'),
            ),
            ListTile(
              leading: const Icon(Icons.auto_awesome),
              title: const Text('Connect AI Key Hub'),
              subtitle: const Text(
                'Store a revocable app token on this device',
              ),
              trailing: const Icon(Icons.chevron_right_rounded),
              onTap: () {
                Navigator.of(context).pop();
                Navigator.of(this.context).push(
                  MaterialPageRoute<void>(
                    builder: (_) => const HubSettingsScreen(),
                  ),
                );
              },
            ),
            const ListTile(
              leading: Icon(Icons.privacy_tip_outlined),
              title: Text('Privacy & AI'),
              subtitle: Text('AI runs only after you tap an action'),
            ),
          ],
        ),
      ),
    ),
  );

  void _showComingSoon(BuildContext context) => ScaffoldMessenger.of(context)
      .showSnackBar(
        const SnackBar(
          content: Text('Coming soon — this is an early preview.'),
        ),
      );
}

class HubSettingsScreen extends StatefulWidget {
  const HubSettingsScreen({super.key});

  @override
  State<HubSettingsScreen> createState() => _HubSettingsScreenState();
}

class _HubSettingsScreenState extends State<HubSettingsScreen> {
  static const _channel = MethodChannel('com.keshab1997.keysathi_ai/keyboard');
  final _hubUrl = TextEditingController(
    text: 'https://ai-key-hub-pi.vercel.app',
  );
  final _appId = TextEditingController(text: 'keysathi');
  final _appToken = TextEditingController();
  bool _configured = false;
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    _loadStatus();
  }

  @override
  void dispose() {
    _hubUrl.dispose();
    _appId.dispose();
    _appToken.dispose();
    super.dispose();
  }

  Future<void> _loadStatus() async {
    if (defaultTargetPlatform != TargetPlatform.android) return;
    try {
      final status = await _channel.invokeMapMethod<String, dynamic>(
        'hubConfigStatus',
      );
      if (!mounted || status == null) return;
      setState(() {
        _configured = status['configured'] == true;
        if (_configured) {
          _hubUrl.text = status['hubUrl'] as String? ?? _hubUrl.text;
          _appId.text = status['appId'] as String? ?? _appId.text;
        }
      });
    } on PlatformException {
      _showMessage('Could not read the secure Hub configuration.');
    } on MissingPluginException {
      // The browser preview has no Android Keystore bridge.
    }
  }

  Future<void> _save() async {
    if (defaultTargetPlatform != TargetPlatform.android) {
      _showMessage('Secure Hub setup is available in the Android app.');
      return;
    }
    if (_hubUrl.text.trim().isEmpty ||
        _appId.text.trim().isEmpty ||
        _appToken.text.trim().isEmpty) {
      _showMessage('Enter the Hub URL, app ID and a newly rotated app token.');
      return;
    }
    setState(() => _busy = true);
    try {
      await _channel.invokeMethod<void>('saveHubConfig', {
        'hubUrl': _hubUrl.text.trim(),
        'appId': _appId.text.trim(),
        'appToken': _appToken.text.trim(),
      });
      if (!mounted) return;
      _appToken.clear();
      setState(() => _configured = true);
      _showMessage(
        'Saved encrypted on this device. The token is not shown again.',
      );
    } on PlatformException catch (error) {
      _showMessage(error.message ?? 'Could not save Hub configuration.');
    } on MissingPluginException {
      _showMessage('Android secure storage is unavailable in this preview.');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _clear() async {
    if (defaultTargetPlatform != TargetPlatform.android) {
      _showMessage('Secure Hub setup is available in the Android app.');
      return;
    }
    setState(() => _busy = true);
    try {
      await _channel.invokeMethod<void>('clearHubConfig');
      if (!mounted) return;
      _appToken.clear();
      setState(() => _configured = false);
      _showMessage('Hub credentials removed from this device.');
    } on PlatformException {
      _showMessage('Could not clear Hub configuration.');
    } on MissingPluginException {
      _showMessage('Android secure storage is unavailable in this preview.');
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  void _showMessage(String message) {
    if (!mounted) return;
    ScaffoldMessenger.of(context)
        .showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) => Scaffold(
    appBar: AppBar(title: const Text('AI Key Hub')),
    body: ListView(
      padding: const EdgeInsets.all(20),
      children: [
        Container(
          padding: const EdgeInsets.all(17),
          decoration: BoxDecoration(
            color: const Color(0xFFEAF2E4),
            borderRadius: BorderRadius.circular(18),
          ),
          child: const Text(
            'Provider API keys stay in your AI Key Hub vault. KeySathi sends text only after you tap an AI action. The app token is encrypted with Android Keystore on this device.',
            style: TextStyle(color: Color(0xFF3E5E41), height: 1.45),
          ),
        ),
        const SizedBox(height: 19),
        TextField(
          controller: _hubUrl,
          keyboardType: TextInputType.url,
          decoration: const InputDecoration(
            labelText: 'Hub URL',
            hintText: 'https://your-hub.example',
            border: OutlineInputBorder(),
          ),
        ),
        const SizedBox(height: 13),
        TextField(
          controller: _appId,
          decoration: const InputDecoration(
            labelText: 'Connected App ID',
            border: OutlineInputBorder(),
          ),
        ),
        const SizedBox(height: 13),
        TextField(
          controller: _appToken,
          obscureText: true,
          autocorrect: false,
          enableSuggestions: false,
          decoration: InputDecoration(
            labelText: _configured ? 'Replace app token' : 'New app token',
            hintText: 'Paste a freshly rotated Hub app token',
            border: const OutlineInputBorder(),
            helperText: _configured
                ? 'A token is already saved; leave blank unless replacing it.'
                : 'Create this credential in AI Key Hub → Connected Apps.',
          ),
        ),
        const SizedBox(height: 17),
        FilledButton.icon(
          onPressed: _busy ? null : _save,
          icon: _busy
              ? const SizedBox.square(
                  dimension: 17,
                  child: CircularProgressIndicator(strokeWidth: 2),
                )
              : const Icon(Icons.lock_outline_rounded),
          label: Text(_configured ? 'Replace & save token' : 'Save securely'),
        ),
        if (_configured) ...[
          const SizedBox(height: 8),
          TextButton.icon(
            onPressed: _busy ? null : _clear,
            icon: const Icon(Icons.delete_outline_rounded),
            label: const Text('Remove Hub credentials'),
          ),
        ],
        const SizedBox(height: 14),
        const Text(
          'Security note: never put a provider key in this screen. Rotate any app token shared in chat before using it here. A client app token is revocable and quota-limited, but may still be extracted from a compromised device.',
          style: TextStyle(color: muted, fontSize: 12, height: 1.45),
        ),
      ],
    ),
  );
}

class _KeyboardPreview extends StatelessWidget {
  const _KeyboardPreview({required this.action});
  final String action;
  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.fromLTRB(10, 10, 10, 9),
    decoration: BoxDecoration(
      color: const Color(0xFFF4F6F1),
      borderRadius: BorderRadius.circular(19),
    ),
    child: Column(
      children: [
        Row(
          children: [
            const Icon(Icons.auto_awesome, color: Color(0xFF53834D), size: 15),
            const SizedBox(width: 6),
            Text(
              '$action with AI',
              style: const TextStyle(
                color: ink,
                fontWeight: FontWeight.w800,
                fontSize: 11,
              ),
            ),
            const Spacer(),
            const Text(
              'Friendly  ▾',
              style: TextStyle(color: muted, fontSize: 10),
            ),
            const SizedBox(width: 6),
            const Icon(Icons.tune_rounded, size: 14, color: muted),
          ],
        ),
        const SizedBox(height: 9),
        _letterRow('QWERTYUIOP'),
        _letterRow('ASDFGHJKL'),
        _letterRow('⇧ZXCVBNM⌫'),
        const SizedBox(height: 3),
        Row(
          children: [
            const Expanded(child: _Keycap(label: '?123')),
            const Expanded(flex: 4, child: _Keycap(label: 'English · বাংলা')),
            const Expanded(flex: 3, child: _Keycap(label: 'space')),
            const Expanded(child: _Keycap(label: '↵')),
          ],
        ),
      ],
    ),
  );

  Widget _letterRow(String letters) => Row(
    children: letters
        .split('')
        .map(
          (letter) => Expanded(
            child: Container(
              margin: const EdgeInsets.all(1.2),
              height: 27,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(5),
              ),
              child: Text(
                letter,
                style: const TextStyle(
                  color: ink,
                  fontSize: 8,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
          ),
        )
        .toList(),
  );
}

class _Keycap extends StatelessWidget {
  const _Keycap({required this.label});
  final String label;
  @override
  Widget build(BuildContext context) => Container(
    margin: const EdgeInsets.all(1.2),
    height: 25,
    alignment: Alignment.center,
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(5),
    ),
    child: Text(
      label,
      style: const TextStyle(
        color: muted,
        fontSize: 7,
        fontWeight: FontWeight.w600,
      ),
    ),
  );
}

class _ActionChip extends StatelessWidget {
  const _ActionChip({
    required this.label,
    required this.icon,
    required this.selected,
    required this.onTap,
  });
  final String label;
  final IconData icon;
  final bool selected;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => InkWell(
    onTap: onTap,
    borderRadius: BorderRadius.circular(14),
    child: AnimatedContainer(
      duration: const Duration(milliseconds: 180),
      padding: const EdgeInsets.symmetric(horizontal: 13, vertical: 11),
      decoration: BoxDecoration(
        color: selected ? ink : Colors.white,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: selected ? ink : const Color(0xFFE8ECE5)),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(
            icon,
            size: 15,
            color: selected ? mint : const Color(0xFF55705B),
          ),
          const SizedBox(width: 7),
          Text(
            label,
            style: TextStyle(
              color: selected ? Colors.white : ink,
              fontSize: 11,
              fontWeight: FontWeight.w700,
            ),
          ),
        ],
      ),
    ),
  );
}

class _SetupStep extends StatelessWidget {
  const _SetupStep({
    required this.number,
    required this.title,
    required this.done,
    required this.onTap,
  });
  final String number;
  final String title;
  final bool done;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => InkWell(
    onTap: onTap,
    borderRadius: BorderRadius.circular(13),
    child: Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 11),
      decoration: BoxDecoration(
        color: const Color(0xFFF7F8F5),
        borderRadius: BorderRadius.circular(13),
      ),
      child: Row(
        children: [
          Container(
            width: 22,
            height: 22,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              color: done ? const Color(0xFF5D8D50) : const Color(0xFFE6EBE3),
              shape: BoxShape.circle,
            ),
            child: done
                ? const Icon(Icons.check, color: Colors.white, size: 14)
                : Text(
                    number,
                    style: const TextStyle(
                      color: muted,
                      fontSize: 10,
                      fontWeight: FontWeight.w800,
                    ),
                  ),
          ),
          const SizedBox(width: 10),
          Expanded(
            child: Text(
              title,
              style: const TextStyle(
                color: ink,
                fontSize: 11,
                fontWeight: FontWeight.w700,
              ),
            ),
          ),
          Icon(
            done ? Icons.check_rounded : Icons.arrow_forward_rounded,
            size: 15,
            color: done ? const Color(0xFF5D8D50) : muted,
          ),
        ],
      ),
    ),
  );
}

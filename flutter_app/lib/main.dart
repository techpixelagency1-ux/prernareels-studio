import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';

import 'models/studio_models.dart';
import 'services/quote_repository.dart';
import 'services/storage_service.dart';
import 'widgets/accounts_sheet.dart';
import 'widgets/app_lock_sheet.dart';
import 'widgets/lock_screen.dart';
import 'widgets/post_editor_sheet.dart';
import 'widgets/quote_card_view.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(
      statusBarColor: Colors.transparent,
      statusBarIconBrightness: Brightness.dark,
      systemNavigationBarColor: Color(0xFFFCFAF6),
      systemNavigationBarIconBrightness: Brightness.dark,
    ),
  );
  final prefs = await SharedPreferences.getInstance();
  final storage = StorageService(prefs);
  final repo = QuoteRepository();
  await repo.loadBundled();
  runApp(PrernaReelsApp(storage: storage, repo: repo));
}

class PrernaReelsApp extends StatelessWidget {
  final StorageService storage;
  final QuoteRepository repo;

  const PrernaReelsApp({super.key, required this.storage, required this.repo});

  @override
  Widget build(BuildContext context) {
    final baseTheme = ThemeData(
      useMaterial3: true,
      colorScheme: ColorScheme.fromSeed(
        seedColor: const Color(0xFFA6412F),
        primary: const Color(0xFF141210),
        secondary: const Color(0xFFA6412F),
        surface: const Color(0xFFFCFAF6),
      ),
      scaffoldBackgroundColor: const Color(0xFFF4F1EB),
      fontFamily: GoogleFonts.plusJakartaSans().fontFamily,
    );

    return MaterialApp(
      title: 'PrernaReels Studio',
      debugShowCheckedModeBanner: false,
      theme: baseTheme,
      home: StudioHomePage(storage: storage, repo: repo),
    );
  }
}

class StudioHomePage extends StatefulWidget {
  final StorageService storage;
  final QuoteRepository repo;

  const StudioHomePage({super.key, required this.storage, required this.repo});

  @override
  State<StudioHomePage> createState() => _StudioHomePageState();
}

class _StudioHomePageState extends State<StudioHomePage> with WidgetsBindingObserver {
  int _tabIndex = 0; // 0 = Create, 1 = IG Grid, 2 = Pages, 3 = Library
  late List<InstagramAccount> _accounts;
  late String _activeId;
  late List<PostCardData> _batch;
  late List<PostCardData> _library;
  late List<String> _usedIds;
  late int _streak;
  late LockSettings _lockSettings;
  bool _isLocked = false;
  DateTime? _bgTime;
  DateTime? _lastUnlockedAt;
  bool _suppressAutoLock = false;
  bool _syncing = false;
  String? _sharingId;

  // Offscreen keys for instant one-tap card sharing
  final Map<String, GlobalKey> _cardKeys = {};

  InstagramAccount get _active =>
      _accounts.firstWhere((a) => a.id == _activeId, orElse: () => _accounts.first);

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _accounts = widget.storage.loadAccounts();
    _activeId = widget.storage.loadActiveAccountId(_accounts);
    _lockSettings = widget.storage.loadLockSettings();
    _isLocked = _lockSettings.enabled;
    _loadAccountWorkspace(_active);
    _silentSync();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (!_lockSettings.enabled) return;

    // Never record or re-trigger lock while already on the lock screen or during BiometricPrompt / Share sheet
    if (_isLocked || _suppressAutoLock) {
      _bgTime = null;
      return;
    }

    // Only react to genuine app minimization (paused), NOT transient 'inactive'
    // (Android fires 'inactive' for BiometricPrompt dialogs, notification shade, keyboard popups, etc.)
    if (state == AppLifecycleState.paused) {
      _bgTime = DateTime.now();
    } else if (state == AppLifecycleState.resumed && _bgTime != null) {
      final elapsed = DateTime.now().difference(_bgTime!).inSeconds;
      _bgTime = null;

      // Grace cooldown right after unlocking so closing BiometricPrompt never re-locks immediately
      if (_lastUnlockedAt != null &&
          DateTime.now().difference(_lastUnlockedAt!).inSeconds < 4) {
        return;
      }

      // Require at least 2 seconds genuinely in background even on "Immediately"
      final minWait = _lockSettings.timeoutSec <= 0 ? 2 : _lockSettings.timeoutSec;
      if (elapsed >= minWait) {
        setState(() => _isLocked = true);
      }
    }
  }

  void _loadAccountWorkspace(InstagramAccount acc) {
    final today = StorageService.todayIST();
    _library = widget.storage.loadLibrary(acc.id);
    _usedIds = widget.storage.loadUsedIds(acc.id);
    _streak = widget.storage.loadStreak(acc.id);

    final existing = widget.storage.loadBatch(acc.id);
    if (existing.isNotEmpty && acc.lastAutoBatchDate == today) {
      _batch = existing;
    } else {
      _batch = _buildBatch(acc, acc.dailyCount, acc.defaultCategory);
      widget.storage.saveBatch(acc.id, _batch);
      widget.storage.saveUsedIds(acc.id, _usedIds);
      _updateAccount(acc.copyWith(lastAutoBatchDate: today));
    }
  }

  List<PostCardData> _buildBatch(InstagramAccount acc, int count, String category) {
    final items = widget.repo.pickDailyQuotes(
      count: count,
      category: category,
      usedIds: _usedIds,
    );
    final used = Set<String>.from(_usedIds);
    final result = <PostCardData>[];
    for (var i = 0; i < items.length; i++) {
      final q = items[i];
      used.add(q.id);
      final slot = (count == 4 && i < kDailySlots.length) ? kDailySlots[i] : null;
      result.add(
        PostCardData(
          id: '${q.id}-${DateTime.now().microsecondsSinceEpoch}-$i',
          quoteId: q.id,
          category: q.category,
          text: q.text,
          caption: q.caption.isNotEmpty
              ? q.caption
              : widget.repo.generateCaptionVariant(q.text, q.category, i % 4, acc.handle),
          hashtags: widget.repo.rotateHashtags(q.category, acc.handle, i),
          topLabel: acc.displayName,
          templateId: acc.lockDesign ? acc.lockedTemplateId : q.suggestedTemplate,
          fontId: acc.fontId,
          format: acc.format,
          slotTime: slot?.time ?? '',
          slotLabel: slot?.label ?? '',
          hashtagSeed: i,
          createdAt: DateTime.now().toIso8601String(),
        ),
      );
    }
    _usedIds = used.toList();
    return result;
  }

  void _updateAccount(InstagramAccount updated) {
    final idx = _accounts.indexWhere((a) => a.id == updated.id);
    if (idx != -1) {
      _accounts[idx] = updated;
      widget.storage.saveAccounts(_accounts);
    }
  }

  Future<void> _silentSync() async {
    final added = await widget.repo.syncRemoteQuotes();
    if (added > 0 && mounted) {
      _snack('$added fresh Hindi quotes synced online!');
    }
  }

  Future<void> _manualUpdateCheck() async {
    setState(() => _syncing = true);
    final added = await widget.repo.syncRemoteQuotes();
    final info = await widget.repo.checkForUpdate();
    if (!mounted) return;
    setState(() => _syncing = false);

    if (info.available) {
      showModalBottomSheet(
        context: context,
        backgroundColor: Colors.white,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(top: Radius.circular(22)),
        ),
        builder: (ctx) => Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text('Update v${info.latestVersion} Ready!',
                  style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w800)),
              const SizedBox(height: 8),
              Text(info.notes.isNotEmpty ? info.notes : 'A newer version of PrernaReels Studio is ready.'),
              const SizedBox(height: 18),
              FilledButton.icon(
                onPressed: () {
                  Navigator.pop(ctx);
                  launchUrl(Uri.parse(info.apkUrl), mode: LaunchMode.externalApplication);
                },
                style: FilledButton.styleFrom(backgroundColor: const Color(0xFF141210)),
                icon: const Icon(Icons.download_rounded),
                label: const Text('Download Update APK'),
              ),
            ],
          ),
        ),
      );
    } else {
      _snack(added > 0
          ? 'Synced $added new quotes! App is up to date (v$kAppVersion)'
          : 'Up to date (v$kAppVersion) · ${widget.repo.quotes.length} quotes ready');
    }
  }

  void _regenerateBatch() {
    setState(() {
      _batch = _buildBatch(_active, _active.dailyCount, _active.defaultCategory);
      _updateAccount(_active.copyWith(lastAutoBatchDate: StorageService.todayIST()));
    });
    widget.storage.saveBatch(_active.id, _batch);
    widget.storage.saveUsedIds(_active.id, _usedIds);
    HapticFeedback.mediumImpact();
    _snack('Generated ${_batch.length} fresh posts with captions & tags ✓');
  }

  void _regenerateOne(PostCardData post) {
    final nextQ = widget.repo.pickReplacement(post.quoteId, post.category);
    if (nextQ == null) return;
    final nextSeed = post.hashtagSeed + 1;
    final nextStyle = (post.captionStyleIdx + 1) % 4;
    final updated = post.copyWith(
      quoteId: nextQ.id,
      category: nextQ.category,
      text: nextQ.text,
      caption: widget.repo.generateCaptionVariant(nextQ.text, nextQ.category, nextStyle, _active.handle),
      hashtags: widget.repo.rotateHashtags(nextQ.category, _active.handle, nextSeed),
      captionStyleIdx: nextStyle,
      hashtagSeed: nextSeed,
    );
    _applyPostUpdate(updated);
    HapticFeedback.lightImpact();
    _snack('Regenerated quote, caption & tags ✓');
  }

  void _applyPostUpdate(PostCardData updated) {
    setState(() {
      final bi = _batch.indexWhere((p) => p.id == updated.id);
      if (bi != -1) _batch[bi] = updated;
      final li = _library.indexWhere((p) => p.id == updated.id);
      if (li != -1) _library[li] = updated;
    });
    widget.storage.saveBatch(_active.id, _batch);
    widget.storage.saveLibrary(_active.id, _library);
  }

  Future<void> _togglePosted(PostCardData post) async {
    final updated = post.copyWith(isPosted: !post.isPosted);
    setState(() {
      final bi = _batch.indexWhere((p) => p.id == post.id);
      if (bi != -1) _batch[bi] = updated;
      final li = _library.indexWhere((p) => p.id == post.id);
      if (li != -1) {
        _library[li] = updated;
      } else if (updated.isPosted) {
        _library.insert(0, updated);
      }
    });
    widget.storage.saveBatch(_active.id, _batch);
    widget.storage.saveLibrary(_active.id, _library);
    if (updated.isPosted) {
      final s = await widget.storage.recordPostedStreak(_active.id);
      if (mounted) setState(() => _streak = s);
      _snack('Marked as Posted ✓ · ${s}d streak!');
    }
  }

  Future<void> _quickShare(PostCardData post) async {
    final key = _cardKeys[post.id];
    if (key == null) return;
    _suppressAutoLock = true;
    setState(() => _sharingId = post.id);
    try {
      final fullCaption = '${post.caption.trim()}\n\n${post.hashtags.trim()}'.trim();
      await Clipboard.setData(ClipboardData(text: fullCaption));
      final png = await captureBoundaryToPng(key, pixelRatio: 3.2);
      if (png == null) return;
      final dir = await getTemporaryDirectory();
      final slug = _active.handle.replaceAll(RegExp(r'[^a-zA-Z0-9_]'), '').toLowerCase();
      final file = File('${dir.path}/${slug}_${DateTime.now().millisecondsSinceEpoch}.png');
      await file.writeAsBytes(png);
      await SharePlus.instance.share(
        ShareParams(
          files: [XFile(file.path, mimeType: 'image/png')],
          text: fullCaption,
        ),
      );
      _snack('Caption copied! Choose Instagram');
    } catch (_) {
      _snack('Could not share right now');
    } finally {
      _bgTime = null;
      Future.delayed(const Duration(seconds: 2), () {
        _suppressAutoLock = false;
      });
      if (mounted) setState(() => _sharingId = null);
    }
  }

  void _openEditor(PostCardData post) {
    Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => PostEditorSheet(
          post: post,
          account: _active,
          repo: widget.repo,
          onChanged: _applyPostUpdate,
          onTogglePosted: () => _togglePosted(post),
          onSaveToLibrary: () {
            setState(() {
              if (!_library.any((p) => p.id == post.id)) {
                _library.insert(0, post);
              }
            });
            widget.storage.saveLibrary(_active.id, _library);
          },
          onDelete: () {
            setState(() => _batch.removeWhere((p) => p.id == post.id));
            widget.storage.saveBatch(_active.id, _batch);
            _snack('Post removed');
          },
        ),
      ),
    );
  }

  void _openCustomQuoteDialog() {
    final textCtrl = TextEditingController();
    final capCtrl = TextEditingController();
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(22)),
      ),
      builder: (ctx) => Padding(
        padding: EdgeInsets.fromLTRB(20, 18, 20, MediaQuery.of(ctx).viewInsets.bottom + 20),
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const Text('Add Custom Hindi Quote',
                  style: TextStyle(fontSize: 19, fontWeight: FontWeight.w800)),
              const SizedBox(height: 14),
              TextField(
                controller: textCtrl,
                maxLines: 4,
                decoration: const InputDecoration(
                  labelText: 'Quote / Shayari',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: capCtrl,
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'Caption (leave blank for auto-write)',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 16),
              FilledButton.icon(
                onPressed: () {
                  final t = textCtrl.text.trim();
                  if (t.isEmpty) return;
                  final cap = capCtrl.text.trim().isNotEmpty
                      ? capCtrl.text.trim()
                      : widget.repo.generateCaptionVariant(t, 'dil', 0, _active.handle);
                  final newPost = PostCardData(
                    id: 'custom-${DateTime.now().millisecondsSinceEpoch}',
                    quoteId: 'custom',
                    category: 'dil',
                    text: t,
                    caption: cap,
                    hashtags: widget.repo.rotateHashtags('dil', _active.handle, 0),
                    topLabel: _active.displayName,
                    templateId: _active.lockedTemplateId,
                    fontId: _active.fontId,
                    format: _active.format,
                    createdAt: DateTime.now().toIso8601String(),
                  );
                  setState(() => _batch.insert(0, newPost));
                  widget.storage.saveBatch(_active.id, _batch);
                  Navigator.pop(ctx);
                  _snack('Custom quote added ✓');
                },
                style: FilledButton.styleFrom(
                  backgroundColor: const Color(0xFF141210),
                  padding: const EdgeInsets.symmetric(vertical: 14),
                ),
                icon: const Icon(Icons.add_rounded),
                label: const Text('Add to Batch'),
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _openAccountsSheet() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(22)),
      ),
      builder: (_) => AccountsSheet(
        accounts: _accounts,
        activeAccountId: _activeId,
        onSwitch: (id) {
          final target = _accounts.firstWhere((a) => a.id == id);
          setState(() {
            _activeId = id;
            _loadAccountWorkspace(target);
          });
          widget.storage.saveActiveAccountId(id);
          _snack('Switched to ${target.handle}');
        },
        onAdd: (acc) {
          setState(() {
            _accounts.add(acc);
            _activeId = acc.id;
            _usedIds = [];
            _library = [];
            _streak = 0;
            _batch = _buildBatch(acc, acc.dailyCount, acc.defaultCategory);
          });
          widget.storage.saveAccounts(_accounts);
          widget.storage.saveActiveAccountId(acc.id);
          widget.storage.saveBatch(acc.id, _batch);
          _snack('Added ${acc.handle} ✓');
        },
        onUpdate: (id, updated) {
          setState(() => _updateAccount(updated));
        },
        onDelete: (id) {
          if (_accounts.length <= 1) return;
          widget.storage.deleteAccountSlices(id);
          setState(() {
            _accounts.removeWhere((a) => a.id == id);
            if (_activeId == id) {
              _activeId = _accounts.first.id;
              _loadAccountWorkspace(_active);
            }
          });
          widget.storage.saveAccounts(_accounts);
          widget.storage.saveActiveAccountId(_activeId);
        },
      ),
    );
  }

  void _openLockSheet() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.white,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(22)),
      ),
      builder: (_) => AppLockSheet(
        initial: _lockSettings,
        onSave: (next) {
          setState(() {
            _lockSettings = next;
            _bgTime = null;
            _lastUnlockedAt = DateTime.now();
            if (!next.enabled) _isLocked = false;
          });
          widget.storage.saveLockSettings(next);
          _snack(next.enabled ? 'Biometric App Lock active ✓' : 'App Lock disabled');
        },
        onLockNow: () => setState(() => _isLocked = true),
      ),
    );
  }

  void _setTemplateLock(String templateId) {
    final updated = _active.copyWith(lockedTemplateId: templateId);
    setState(() {
      _updateAccount(updated);
      if (updated.lockDesign) {
        _batch = _batch.map((p) => p.copyWith(templateId: templateId)).toList();
      }
    });
    widget.storage.saveBatch(_active.id, _batch);
  }

  void _snack(String msg) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).clearSnackBars();
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(msg, style: const TextStyle(fontWeight: FontWeight.w600)),
        behavior: SnackBarBehavior.floating,
        backgroundColor: const Color(0xFF141210),
        duration: const Duration(seconds: 2),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (_isLocked && _lockSettings.enabled) {
      return NativeLockScreen(
        settings: _lockSettings,
        onUnlocked: () => setState(() {
          _isLocked = false;
          _bgTime = null;
          _lastUnlockedAt = DateTime.now();
        }),
      );
    }

    return Scaffold(
      appBar: AppBar(
        backgroundColor: const Color(0xFFFCFAF6),
        surfaceTintColor: Colors.transparent,
        elevation: 0,
        titleSpacing: 14,
        title: GestureDetector(
          onTap: _openAccountsSheet,
          child: Row(
            children: [
              Container(
                padding: const EdgeInsets.all(2),
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  border: Border.all(color: const Color(0xFFE4B653), width: 1.8),
                ),
                child: ClipOval(
                  child: _active.isPrimaryPrerna
                      ? Image.asset('assets/images/logo.png', width: 34, height: 34, fit: BoxFit.cover)
                      : Container(
                          width: 34,
                          height: 34,
                          color: Color(_active.avatarColorValue),
                          alignment: Alignment.center,
                          child: Text(
                            _active.displayName.characters.first,
                            style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700),
                          ),
                        ),
                ),
              ),
              const SizedBox(width: 10),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Flexible(
                          child: Text(
                            'PrernaReels',
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(
                              fontSize: 16.5,
                              fontWeight: FontWeight.w800,
                              color: Color(0xFF141210),
                              height: 1.05,
                            ),
                          ),
                        ),
                        const Icon(Icons.keyboard_arrow_down_rounded, size: 18, color: Color(0xFF786E63)),
                      ],
                    ),
                    Text(
                      _active.handle,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontSize: 11.5, color: Color(0xFF786E63), fontWeight: FontWeight.w600),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
        actions: [
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
            margin: const EdgeInsets.only(right: 4),
            decoration: BoxDecoration(
              color: const Color(0xFFF9ECDF),
              borderRadius: BorderRadius.circular(99),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(Icons.local_fire_department_rounded, size: 14, color: Color(0xFFA6412F)),
                Text(
                  '${_streak}d',
                  style: const TextStyle(fontSize: 11.5, fontWeight: FontWeight.w800, color: Color(0xFFA6412F)),
                ),
              ],
            ),
          ),
          IconButton(
            tooltip: _lockSettings.enabled ? 'Lock App Now' : 'Setup Biometric Lock',
            onPressed: _lockSettings.enabled ? () => setState(() => _isLocked = true) : _openLockSheet,
            icon: Icon(
              _lockSettings.enabled ? Icons.verified_user_rounded : Icons.shield_outlined,
              color: _lockSettings.enabled ? const Color(0xFF1F7A53) : const Color(0xFF4A423A),
            ),
          ),
          IconButton(
            tooltip: 'Sync Quotes / Check Update',
            onPressed: _syncing ? null : _manualUpdateCheck,
            icon: _syncing
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.sync_rounded, color: Color(0xFF4A423A)),
          ),
        ],
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(1),
          child: Container(height: 1, color: const Color(0x14000000)),
        ),
      ),
      body: IndexedStack(
        index: _tabIndex,
        children: [
          _buildCreateTab(),
          _buildGridTab(),
          _buildPagesTab(),
          _buildLibraryTab(),
        ],
      ),
      floatingActionButton: _tabIndex == 0
          ? FloatingActionButton.extended(
              onPressed: _openCustomQuoteDialog,
              backgroundColor: const Color(0xFF141210),
              foregroundColor: const Color(0xFFE4B653),
              icon: const Icon(Icons.add_rounded),
              label: const Text('Custom', style: TextStyle(fontWeight: FontWeight.w700)),
            )
          : null,
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tabIndex,
        backgroundColor: const Color(0xFFFCFAF6),
        indicatorColor: const Color(0xFFEDE4D4),
        onDestinationSelected: (i) => setState(() => _tabIndex = i),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.dashboard_outlined),
            selectedIcon: Icon(Icons.dashboard_rounded),
            label: 'Create',
          ),
          NavigationDestination(
            icon: Icon(Icons.grid_on_outlined),
            selectedIcon: Icon(Icons.grid_on_rounded),
            label: 'IG Grid',
          ),
          NavigationDestination(
            icon: Icon(Icons.switch_account_outlined),
            selectedIcon: Icon(Icons.switch_account_rounded),
            label: 'Pages',
          ),
          NavigationDestination(
            icon: Icon(Icons.bookmarks_outlined),
            selectedIcon: Icon(Icons.bookmarks_rounded),
            label: 'Library',
          ),
        ],
      ),
    );
  }

  Widget _buildCreateTab() {
    final posted = _batch.where((p) => p.isPosted).length;
    final pct = _batch.isEmpty ? 0.0 : posted / _batch.length;

    return RefreshIndicator(
      onRefresh: _manualUpdateCheck,
      color: const Color(0xFFA6412F),
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 14, 14, 96),
        children: [
          // Today's 4-Post Plan Header Card
          Container(
            padding: const EdgeInsets.all(16),
            decoration: BoxDecoration(
              color: const Color(0xFF141210),
              borderRadius: BorderRadius.circular(18),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            "TODAY'S ${_batch.length}-POST PLAN",
                            style: const TextStyle(
                              color: Color(0xFFE4B653),
                              fontSize: 10.5,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 1.4,
                            ),
                          ),
                          const SizedBox(height: 3),
                          Text(
                            '$posted of ${_batch.length} posted',
                            style: const TextStyle(
                              color: Colors.white,
                              fontSize: 20,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                        ],
                      ),
                    ),
                    FilledButton.icon(
                      onPressed: _regenerateBatch,
                      style: FilledButton.styleFrom(
                        backgroundColor: const Color(0xFFE4B653),
                        foregroundColor: const Color(0xFF141210),
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                      ),
                      icon: const Icon(Icons.auto_awesome_rounded, size: 17),
                      label: Text('New ${_active.dailyCount}', style: const TextStyle(fontWeight: FontWeight.w800)),
                    ),
                  ],
                ),
                const SizedBox(height: 12),
                ClipRRect(
                  borderRadius: BorderRadius.circular(99),
                  child: LinearProgressIndicator(
                    value: pct,
                    minHeight: 6,
                    backgroundColor: Colors.white.withValues(alpha: 0.14),
                    valueColor: const AlwaysStoppedAnimation(Color(0xFF2DA46F)),
                  ),
                ),
                const SizedBox(height: 12),
                // Quick Daily Count Selector
                Row(
                  children: [
                    Text(
                      'Daily count:',
                      style: TextStyle(color: Colors.white.withValues(alpha: 0.65), fontSize: 12),
                    ),
                    const SizedBox(width: 8),
                    for (final c in [1, 2, 4, 6, 10])
                      Padding(
                        padding: const EdgeInsets.only(right: 6),
                        child: GestureDetector(
                          onTap: () {
                            setState(() => _updateAccount(_active.copyWith(dailyCount: c)));
                          },
                          child: Container(
                            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                            decoration: BoxDecoration(
                              color: _active.dailyCount == c
                                  ? const Color(0xFFE4B653)
                                  : Colors.white.withValues(alpha: 0.1),
                              borderRadius: BorderRadius.circular(99),
                            ),
                            child: Text(
                              '$c',
                              style: TextStyle(
                                fontSize: 12,
                                fontWeight: FontWeight.w800,
                                color: _active.dailyCount == c ? const Color(0xFF141210) : Colors.white,
                              ),
                            ),
                          ),
                        ),
                      ),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(height: 14),

          // Fixed Signature Template Strip (100% Native Bundled Images!)
          SizedBox(
            height: 50,
            child: ListView(
              scrollDirection: Axis.horizontal,
              children: [
                GestureDetector(
                  onTap: () {
                    setState(() => _updateAccount(_active.copyWith(lockDesign: !_active.lockDesign)));
                  },
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 12),
                    margin: const EdgeInsets.only(right: 8),
                    decoration: BoxDecoration(
                      color: _active.lockDesign ? const Color(0xFF141210) : Colors.white,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: Colors.black12),
                    ),
                    child: Row(
                      children: [
                        Icon(
                          _active.lockDesign ? Icons.lock_rounded : Icons.lock_open_rounded,
                          size: 15,
                          color: _active.lockDesign ? const Color(0xFFE4B653) : Colors.black54,
                        ),
                        const SizedBox(width: 5),
                        Text(
                          _active.lockDesign ? 'Locked' : 'Mixed',
                          style: TextStyle(
                            fontSize: 12.5,
                            fontWeight: FontWeight.w700,
                            color: _active.lockDesign ? const Color(0xFFE4B653) : Colors.black87,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
                for (final tpl in kTemplates)
                  GestureDetector(
                    onTap: () => _setTemplateLock(tpl.id),
                    child: Container(
                      margin: const EdgeInsets.only(right: 8),
                      padding: const EdgeInsets.fromLTRB(5, 5, 11, 5),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(12),
                        border: Border.all(
                          color: _active.lockedTemplateId == tpl.id
                              ? const Color(0xFF141210)
                              : Colors.black12,
                          width: _active.lockedTemplateId == tpl.id ? 1.8 : 1,
                        ),
                      ),
                      child: Row(
                        children: [
                          ClipRRect(
                            borderRadius: BorderRadius.circular(7),
                            child: Image.asset(tpl.assetPath, width: 34, height: 34, fit: BoxFit.cover),
                          ),
                          const SizedBox(width: 7),
                          Text(
                            tpl.name,
                            style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700),
                          ),
                        ],
                      ),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 16),

          // Full-Width Native Post Cards
          for (var i = 0; i < _batch.length; i++) ...[
            _buildPostCard(_batch[i], i),
            const SizedBox(height: 16),
          ],
        ],
      ),
    );
  }

  Widget _buildPostCard(PostCardData post, int index) {
    final key = _cardKeys.putIfAbsent(post.id, () => GlobalKey());
    final tagChips = post.hashtags
        .split(RegExp(r'\s+'))
        .where((e) => e.startsWith('#'))
        .take(3)
        .toList();

    return Container(
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(
          color: post.isPosted ? const Color(0x661F7A53) : const Color(0x16000000),
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.05),
            blurRadius: 16,
            offset: const Offset(0, 6),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          // Top Slot Header Row
          Padding(
            padding: const EdgeInsets.fromLTRB(14, 12, 10, 8),
            child: Row(
              children: [
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                  decoration: BoxDecoration(
                    color: const Color(0xFF141210),
                    borderRadius: BorderRadius.circular(99),
                  ),
                  child: Text(
                    post.slotTime.isNotEmpty ? post.slotTime : '#${index + 1}',
                    style: const TextStyle(color: Colors.white, fontSize: 11, fontWeight: FontWeight.w700),
                  ),
                ),
                if (post.slotLabel.isNotEmpty) ...[
                  const SizedBox(width: 7),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 4),
                    decoration: BoxDecoration(
                      color: const Color(0xFFF6E7E2),
                      borderRadius: BorderRadius.circular(99),
                    ),
                    child: Text(
                      post.slotLabel,
                      style: const TextStyle(color: Color(0xFFA6412F), fontSize: 11, fontWeight: FontWeight.w700),
                    ),
                  ),
                ],
                const Spacer(),
                if (post.isPosted)
                  const Chip(
                    label: Text('Posted ✓', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: Color(0xFF1F7A53))),
                    backgroundColor: Color(0xFFE7F4ED),
                    visualDensity: VisualDensity.compact,
                    side: BorderSide.none,
                  ),
              ],
            ),
          ),

          // Full-Width Sharp Quote Card Artwork
          GestureDetector(
            onTap: () => _openEditor(post),
            child: Padding(
              padding: const EdgeInsets.symmetric(horizontal: 10),
              child: RepaintBoundary(
                key: key,
                child: QuoteCardView(post: post, account: _active, borderRadius: 14),
              ),
            ),
          ),

          // Caption & Hashtag Chips
          Padding(
            padding: const EdgeInsets.fromLTRB(14, 12, 14, 8),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  post.caption,
                  maxLines: 3,
                  overflow: TextOverflow.ellipsis,
                  style: GoogleFonts.notoSerifDevanagari(
                    fontSize: 13.5,
                    height: 1.5,
                    color: const Color(0xFF3A322B),
                  ),
                ),
                if (tagChips.isNotEmpty) ...[
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 6,
                    runSpacing: 4,
                    children: [
                      for (final t in tagChips)
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                          decoration: BoxDecoration(
                            color: const Color(0xFFF3EEE6),
                            borderRadius: BorderRadius.circular(6),
                          ),
                          child: Text(
                            t,
                            style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: Color(0xFF4A423A)),
                          ),
                        ),
                    ],
                  ),
                ],
              ],
            ),
          ),

          // Native Action Bar (Spacious, ZERO Overlap!)
          Container(
            padding: const EdgeInsets.fromLTRB(12, 8, 12, 12),
            decoration: const BoxDecoration(
              border: Border(top: BorderSide(color: Color(0x10000000))),
            ),
            child: Row(
              children: [
                OutlinedButton.icon(
                  onPressed: () => _openEditor(post),
                  style: OutlinedButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(horizontal: 10),
                  ),
                  icon: const Icon(Icons.edit_rounded, size: 15),
                  label: const Text('Edit', style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700)),
                ),
                const SizedBox(width: 6),
                FilledButton.icon(
                  onPressed: _sharingId == post.id ? null : () => _quickShare(post),
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFFA6412F),
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.symmetric(horizontal: 12),
                  ),
                  icon: const Icon(Icons.share_rounded, size: 15),
                  label: Text(
                    _sharingId == post.id ? '...' : 'Share',
                    style: const TextStyle(fontSize: 12.5, fontWeight: FontWeight.w700),
                  ),
                ),
                const Spacer(),
                IconButton(
                  tooltip: 'Copy Caption + Tags',
                  visualDensity: VisualDensity.compact,
                  onPressed: () {
                    final full = '${post.caption.trim()}\n\n${post.hashtags.trim()}'.trim();
                    Clipboard.setData(ClipboardData(text: full));
                    _snack('Caption & hashtags copied ✓');
                  },
                  icon: const Icon(Icons.copy_rounded, size: 19),
                ),
                IconButton(
                  tooltip: 'Regenerate Quote + Caption',
                  visualDensity: VisualDensity.compact,
                  onPressed: () => _regenerateOne(post),
                  icon: const Icon(Icons.refresh_rounded, size: 20),
                ),
                IconButton(
                  tooltip: post.isPosted ? 'Mark Draft' : 'Mark Posted',
                  visualDensity: VisualDensity.compact,
                  onPressed: () => _togglePosted(post),
                  icon: Icon(
                    post.isPosted ? Icons.check_circle_rounded : Icons.check_circle_outline_rounded,
                    color: post.isPosted ? const Color(0xFF1F7A53) : const Color(0xFF786E63),
                    size: 21,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildGridTab() {
    final all = <PostCardData>[..._batch];
    for (final p in _library) {
      if (!all.any((b) => b.id == p.id)) all.add(p);
    }
    final postedTotal = _active.basePostCount + _library.where((p) => p.isPosted).length;

    return Container(
      color: const Color(0xFF12100E),
      child: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.all(3),
                decoration: BoxDecoration(
                  shape: BoxShape.circle,
                  border: Border.all(color: const Color(0xFFE4B653), width: 2),
                ),
                child: ClipOval(
                  child: _active.isPrimaryPrerna
                      ? Image.asset('assets/images/logo.png', width: 72, height: 72, fit: BoxFit.cover)
                      : Container(
                          width: 72,
                          height: 72,
                          color: Color(_active.avatarColorValue),
                          alignment: Alignment.center,
                          child: Text(
                            _active.displayName.characters.first,
                            style: const TextStyle(color: Colors.white, fontSize: 30, fontWeight: FontWeight.w700),
                          ),
                        ),
                ),
              ),
              const SizedBox(width: 22),
              Expanded(
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: [
                    _igStat('$postedTotal', 'posts'),
                    _igStat('${_active.followersCount}', 'followers'),
                    _igStat('${_active.followingCount}', 'following'),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 12),
          Text(_active.displayName, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 15)),
          const SizedBox(height: 4),
          Text(_active.bio, style: const TextStyle(color: Color(0xFFD6CFC6), fontSize: 13, height: 1.45)),
          const SizedBox(height: 18),
          const Divider(color: Color(0xFF2B2622)),
          const SizedBox(height: 8),
          GridView.builder(
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            itemCount: all.length,
            gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
              crossAxisCount: 3,
              crossAxisSpacing: 3,
              mainAxisSpacing: 3,
            ),
            itemBuilder: (_, i) => GestureDetector(
              onTap: () => _openEditor(all[i]),
              child: QuoteCardView(
                post: all[i].copyWith(format: '1:1'),
                account: _active,
              ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _igStat(String num, String label) => Column(
        children: [
          Text(num, style: const TextStyle(color: Colors.white, fontSize: 17, fontWeight: FontWeight.w800)),
          Text(label, style: const TextStyle(color: Color(0xFFB8B0A6), fontSize: 12)),
        ],
      );

  Widget _buildPagesTab() {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        const Text('Your Instagram Pages', style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800)),
        const SizedBox(height: 4),
        Text(
          'Manage multiple pages with isolated daily batches, fixed designs & Meta Graph API login.',
          style: TextStyle(color: Colors.grey.shade600, fontSize: 13),
        ),
        const SizedBox(height: 16),
        for (final acc in _accounts)
          Card(
            color: Colors.white,
            elevation: 0,
            margin: const EdgeInsets.only(bottom: 10),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: BorderSide(
                color: acc.id == _activeId ? const Color(0xFFA6412F) : Colors.black12,
                width: acc.id == _activeId ? 1.6 : 1,
              ),
            ),
            child: ListTile(
              contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
              leading: ClipOval(
                child: acc.isPrimaryPrerna
                    ? Image.asset('assets/images/logo.png', width: 46, height: 46, fit: BoxFit.cover)
                    : Container(
                        width: 46,
                        height: 46,
                        color: Color(acc.avatarColorValue),
                        alignment: Alignment.center,
                        child: Text(
                          acc.displayName.characters.first,
                          style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 18),
                        ),
                      ),
              ),
              title: Text(acc.displayName, style: const TextStyle(fontWeight: FontWeight.w700)),
              subtitle: Text('${acc.handle} · ${templateById(acc.lockedTemplateId).name}'),
              trailing: acc.id == _activeId
                  ? const Chip(
                      label: Text('Active', style: TextStyle(color: Color(0xFF1F7A53), fontWeight: FontWeight.w700, fontSize: 11.5)),
                      backgroundColor: Color(0xFFE7F4ED),
                      side: BorderSide.none,
                    )
                  : OutlinedButton(
                      onPressed: () {
                        setState(() {
                          _activeId = acc.id;
                          _loadAccountWorkspace(acc);
                        });
                        widget.storage.saveActiveAccountId(acc.id);
                        _snack('Switched to ${acc.handle}');
                      },
                      child: const Text('Switch'),
                    ),
            ),
          ),
        const SizedBox(height: 8),
        FilledButton.icon(
          onPressed: _openAccountsSheet,
          style: FilledButton.styleFrom(
            backgroundColor: const Color(0xFF141210),
            padding: const EdgeInsets.symmetric(vertical: 14),
          ),
          icon: const Icon(Icons.add_rounded),
          label: const Text('Add Page / Official Meta Login'),
        ),
        const SizedBox(height: 16),
        Card(
          color: Colors.white,
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
            side: const BorderSide(color: Colors.black12),
          ),
          child: ListTile(
            leading: Icon(
              Icons.fingerprint_rounded,
              color: _lockSettings.enabled ? const Color(0xFF1F7A53) : const Color(0xFF4A423A),
              size: 28,
            ),
            title: const Text('Biometric App Lock', style: TextStyle(fontWeight: FontWeight.w700)),
            subtitle: Text(_lockSettings.enabled ? 'Fingerprint / PIN protection ON' : 'Tap to secure your app'),
            trailing: const Icon(Icons.chevron_right_rounded),
            onTap: _openLockSheet,
          ),
        ),
        const SizedBox(height: 8),
        Card(
          color: Colors.white,
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
            side: const BorderSide(color: Colors.black12),
          ),
          child: ListTile(
            leading: const Icon(Icons.sync_rounded, color: Color(0xFFA6412F)),
            title: Text('App Version v$kAppVersion', style: const TextStyle(fontWeight: FontWeight.w700)),
            subtitle: const Text('Tap to sync new quotes & check for updates'),
            trailing: const Icon(Icons.chevron_right_rounded),
            onTap: _manualUpdateCheck,
          ),
        ),
      ],
    );
  }

  Widget _buildLibraryTab() {
    if (_library.isEmpty) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(32),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(Icons.bookmarks_outlined, size: 48, color: Colors.grey.shade400),
              const SizedBox(height: 12),
              const Text('No saved or posted cards yet', style: TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
              const SizedBox(height: 6),
              Text(
                'Mark any post Posted ✓ or tap Save inside the editor to keep your archive here.',
                textAlign: TextAlign.center,
                style: TextStyle(color: Colors.grey.shade600, fontSize: 13),
              ),
            ],
          ),
        ),
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.all(14),
      itemCount: _library.length,
      separatorBuilder: (_, _) => const SizedBox(height: 14),
      itemBuilder: (_, i) => _buildPostCard(_library[i], i),
    );
  }
}

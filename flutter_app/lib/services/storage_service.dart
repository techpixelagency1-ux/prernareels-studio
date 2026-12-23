import 'dart:convert';
import 'package:crypto/crypto.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/studio_models.dart';

class StorageService {
  static const _kAccounts = 'pr_accounts_v4';
  static const _kActiveId = 'pr_active_id_v4';
  static const _kLock = 'pr_lock_v4';

  final SharedPreferences _prefs;
  StorageService(this._prefs);

  static String hashPin(String pin) {
    final bytes = utf8.encode('prernareels::${pin.trim()}::native_v4');
    return sha256.convert(bytes).toString();
  }

  List<InstagramAccount> loadAccounts() {
    final raw = _prefs.getString(_kAccounts);
    if (raw != null && raw.isNotEmpty) {
      try {
        final list = (jsonDecode(raw) as List)
            .map((e) => InstagramAccount.fromJson(Map<String, dynamic>.from(e as Map)))
            .toList();
        if (list.isNotEmpty) return list;
      } catch (_) {}
    }
    return [
      const InstagramAccount(
        id: 'prernareels-main',
        displayName: 'प्रेरणा रील्स',
        handle: '@prernareels',
        bio: 'हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें',
        avatarColorValue: 0xFFDCA236,
        followersCount: 44,
        followingCount: 1,
        basePostCount: 50,
      ),
    ];
  }

  Future<void> saveAccounts(List<InstagramAccount> accounts) async {
    await _prefs.setString(
      _kAccounts,
      jsonEncode(accounts.map((a) => a.toJson()).toList()),
    );
  }

  String loadActiveAccountId(List<InstagramAccount> accounts) {
    final id = _prefs.getString(_kActiveId);
    if (id != null && accounts.any((a) => a.id == id)) return id;
    return accounts.first.id;
  }

  Future<void> saveActiveAccountId(String id) async {
    await _prefs.setString(_kActiveId, id);
  }

  List<PostCardData> loadBatch(String accountId) {
    return _loadPosts('pr_${accountId}_batch_v4');
  }

  Future<void> saveBatch(String accountId, List<PostCardData> posts) async {
    await _savePosts('pr_${accountId}_batch_v4', posts);
  }

  List<PostCardData> loadLibrary(String accountId) {
    return _loadPosts('pr_${accountId}_lib_v4');
  }

  Future<void> saveLibrary(String accountId, List<PostCardData> posts) async {
    await _savePosts('pr_${accountId}_lib_v4', posts);
  }

  List<String> loadUsedIds(String accountId) {
    return _prefs.getStringList('pr_${accountId}_used_v4') ?? [];
  }

  Future<void> saveUsedIds(String accountId, List<String> ids) async {
    await _prefs.setStringList('pr_${accountId}_used_v4', ids);
  }

  int loadStreak(String accountId) => _prefs.getInt('pr_${accountId}_streak_v4') ?? 0;

  Future<int> recordPostedStreak(String accountId) async {
    final today = todayIST();
    final lastKey = 'pr_${accountId}_last_post_date_v4';
    final lastDate = _prefs.getString(lastKey) ?? '';
    var count = loadStreak(accountId);
    if (lastDate == today) return count == 0 ? 1 : count;
    final yesterday = _dateStr(DateTime.now().toUtc().add(const Duration(hours: 5, minutes: 30)).subtract(const Duration(days: 1)));
    count = (lastDate == yesterday) ? count + 1 : 1;
    await _prefs.setInt('pr_${accountId}_streak_v4', count);
    await _prefs.setString(lastKey, today);
    return count;
  }

  Future<void> deleteAccountSlices(String accountId) async {
    await _prefs.remove('pr_${accountId}_batch_v4');
    await _prefs.remove('pr_${accountId}_lib_v4');
    await _prefs.remove('pr_${accountId}_used_v4');
    await _prefs.remove('pr_${accountId}_streak_v4');
    await _prefs.remove('pr_${accountId}_last_post_date_v4');
  }

  LockSettings loadLockSettings() {
    final raw = _prefs.getString(_kLock);
    if (raw == null || raw.isEmpty) return const LockSettings();
    try {
      return LockSettings.fromJson(jsonDecode(raw) as Map<String, dynamic>);
    } catch (_) {
      return const LockSettings();
    }
  }

  Future<void> saveLockSettings(LockSettings settings) async {
    await _prefs.setString(_kLock, jsonEncode(settings.toJson()));
  }

  List<PostCardData> _loadPosts(String key) {
    final raw = _prefs.getString(key);
    if (raw == null || raw.isEmpty) return [];
    try {
      return (jsonDecode(raw) as List)
          .map((e) => PostCardData.fromJson(Map<String, dynamic>.from(e as Map)))
          .toList();
    } catch (_) {
      return [];
    }
  }

  Future<void> _savePosts(String key, List<PostCardData> posts) async {
    await _prefs.setString(key, jsonEncode(posts.map((p) => p.toJson()).toList()));
  }

  static String todayIST() {
    final ist = DateTime.now().toUtc().add(const Duration(hours: 5, minutes: 30));
    return _dateStr(ist);
  }

  static String _dateStr(DateTime dt) =>
      '${dt.year.toString().padLeft(4, '0')}-${dt.month.toString().padLeft(2, '0')}-${dt.day.toString().padLeft(2, '0')}';
}

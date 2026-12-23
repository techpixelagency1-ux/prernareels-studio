import 'dart:convert';
import 'dart:math';
import 'package:flutter/services.dart' show rootBundle;
import 'package:http/http.dart' as http;
import '../models/studio_models.dart';

const String kAppVersion = '4.1.0';
const String kLiveBaseUrl = 'https://prernareels-studio.vercel.app';

class AppUpdateInfo {
  final bool available;
  final String latestVersion;
  final String notes;
  final String apkUrl;
  const AppUpdateInfo({
    required this.available,
    required this.latestVersion,
    this.notes = '',
    this.apkUrl = '',
  });
}

class QuoteRepository {
  List<QuoteItem> _quotes = [];
  Map<String, String> _categoryHashtags = {};
  final Random _rng = Random();

  List<QuoteItem> get quotes => _quotes;

  Future<void> loadBundled() async {
    final raw = await rootBundle.loadString('assets/data/quotes.json');
    _parsePayload(jsonDecode(raw) as Map<String, dynamic>);
  }

  void _parsePayload(Map<String, dynamic> data) {
    final rawQuotes = (data['quotes'] as List?) ?? [];
    _quotes = rawQuotes
        .map((e) => QuoteItem.fromJson(Map<String, dynamic>.from(e as Map)))
        .where((q) => q.text.trim().isNotEmpty)
        .toList();
    final rawTags = (data['categoryHashtags'] as Map?) ?? {};
    _categoryHashtags = rawTags.map((k, v) => MapEntry(k.toString(), v.toString()));
  }

  /// Silently syncs new quotes from Vercel so fresh Hindi quotes arrive inside the app without reinstalling the APK!
  Future<int> syncRemoteQuotes() async {
    try {
      final res = await http
          .get(Uri.parse('$kLiveBaseUrl/quotes.json?t=${DateTime.now().millisecondsSinceEpoch}'))
          .timeout(const Duration(seconds: 7));
      if (res.statusCode != 200) return 0;
      final data = jsonDecode(utf8.decode(res.bodyBytes)) as Map<String, dynamic>;
      final before = _quotes.length;
      _parsePayload(data);
      return max(0, _quotes.length - before);
    } catch (_) {
      return 0;
    }
  }

  Future<AppUpdateInfo> checkForUpdate() async {
    try {
      final res = await http
          .get(Uri.parse('$kLiveBaseUrl/version.json?t=${DateTime.now().millisecondsSinceEpoch}'))
          .timeout(const Duration(seconds: 7));
      if (res.statusCode != 200) {
        return const AppUpdateInfo(available: false, latestVersion: kAppVersion);
      }
      final data = jsonDecode(utf8.decode(res.bodyBytes)) as Map<String, dynamic>;
      final latest = data['version']?.toString() ?? kAppVersion;
      final avail = _compareSemver(latest, kAppVersion) > 0;
      return AppUpdateInfo(
        available: avail,
        latestVersion: latest,
        notes: data['notes']?.toString() ?? '',
        apkUrl: data['apkUrl']?.toString() ?? '$kLiveBaseUrl/PrernaReels-Studio-v4.0.apk',
      );
    } catch (_) {
      return const AppUpdateInfo(available: false, latestVersion: kAppVersion);
    }
  }

  int _compareSemver(String a, String b) {
    final pa = a.split('.').map((e) => int.tryParse(e) ?? 0).toList();
    final pb = b.split('.').map((e) => int.tryParse(e) ?? 0).toList();
    for (var i = 0; i < 3; i++) {
      final d = (i < pa.length ? pa[i] : 0) - (i < pb.length ? pb[i] : 0);
      if (d != 0) return d;
    }
    return 0;
  }

  List<QuoteItem> pickDailyQuotes({
    required int count,
    required String category,
    required List<String> usedIds,
  }) {
    final used = Set<String>.from(usedIds);
    final chosen = <QuoteItem>[];
    final inBatch = <String>{};

    for (var i = 0; i < count; i++) {
      final slotCat = (category == 'all' && count == 4 && i < kDailySlots.length)
          ? kDailySlots[i].category
          : category;

      final pool = (slotCat == 'all')
          ? _quotes
          : _quotes.where((q) => q.category == slotCat).toList();

      var candidates = pool
          .where((q) => !used.contains(q.id) && !inBatch.contains(q.id))
          .toList();
      if (candidates.isEmpty) {
        candidates = pool.where((q) => !inBatch.contains(q.id)).toList();
      }
      if (candidates.isEmpty) {
        candidates = _quotes.where((q) => !inBatch.contains(q.id)).toList();
      }
      if (candidates.isEmpty) break;

      final item = candidates[_rng.nextInt(candidates.length)];
      chosen.add(item);
      inBatch.add(item.id);
      used.add(item.id);
    }
    return chosen;
  }

  QuoteItem? pickReplacement(String? currentQuoteId, String? category) {
    if (_quotes.isEmpty) return null;
    var pool = _quotes
        .where((q) => q.id != currentQuoteId && (category == null || q.category == category))
        .toList();
    if (pool.isEmpty) {
      pool = _quotes.where((q) => q.id != currentQuoteId).toList();
    }
    if (pool.isEmpty) return _quotes.first;
    return pool[_rng.nextInt(pool.length)];
  }

  String generateCaptionVariant(String text, String category, int styleIdx, String handle) {
    final firstLine = text.split('\n').first.trim();
    final brand = handle.isEmpty ? '@prernareels' : handle;
    final map = <String, List<String>>{
      'motivation': [
        '$firstLine…\n\nज़्यादातर लोग हार इसलिए मान लेते हैं क्योंकि नतीजे तुरंत नहीं दिखते। बस आज पूरी ईमानदारी से आगे बढ़ो।\n\nतैयार हैं? कमेंट में "YES" लिखें।',
        'थोड़ा रुकिए और इसे दोबारा पढ़िए ✍️\n\nये पोस्ट तब काम आएगा जब हिम्मत कम लगे — इसे अभी सेव करें।\nरोज़ नई प्रेरणा के लिए फ़ॉलो करें $brand',
        'Jo log chupchap mehnat karte hain, ek din unka waqt sabko jawab deta hai. Apne us dost ko share karo jise aaj thoda push chahiye!',
        '$firstLine…\n\nअगर इस लाइन ने ऊर्जा दी हो, तो कमेंट में "🔥" या "💫" लिखें।',
      ],
      'dil': [
        '$firstLine…\n\nकुछ बातें हम किसी से कह नहीं पाते, बस दिल के कोने में रखकर मुस्कुराते रहते हैं।\n\nक्या आपके साथ भी ऐसा हुआ है? कमेंट में बताएं।',
        'जो बात दिल से निकलती है, वो सीधे दिल तक पहुँचती है 🤍\n\nइसे सेव करें और जुड़िए $brand से।',
        'Sach kaha na? Jo samajhte hain wo bina kahe khamoshi padh lete hain. Share karo kisi apne ke saath.',
        'एक सच्ची बात जो शायद आज किसी को सुनने की ज़रूरत थी…\n\nमहसूस हुआ हो तो कमेंट में "❤️" लिखें।',
      ],
      'khamoshi': [
        '$firstLine…\n\nअक्सर सबसे शांत लोग अपने अंदर सबसे बड़ी लड़ाई लड़ रहे होते हैं। ख़ुद का हाल भी पूछ लिया कीजिए।\n\nसहमत हैं? कमेंट में बताएं।',
        'भीड़ में भी ख़ामोशी ढूँढ़ने वालों के लिए 🌙\n\nइसे सेव करें — फ़ॉलो करें $brand',
        'Chup rehna hi kabhi-kabhi sabse bada jawab hota hai. Relate karte ho toh save aur share zaroor karo.',
        'ख़ामोशी बोलती बहुत है, बस सुनने वाला चाहिए…\n\nकमेंट में "🌙" भेजें।',
      ],
      'zindagi': [
        '$firstLine…\n\nवक़्त के साथ समझ आता है कि ज़िंदगी किताबों से ज़्यादा तजुर्बों से सिखाती है।\n\nआपका सबसे बड़ा सबक़ क्या रहा?',
        'ज़िंदगी का एक सीधा सच — अभी सेव कर लें 📌\n\nरोज़ सच्ची बातों के लिए जुड़ें $brand से।',
        'Simple si baat hai: jitni kam expectations, utna zyada sukoon. Story par share karo!',
        '$firstLine…\n\nबात सच लगी हो तो कमेंट में "💯" लिखें।',
      ],
      'aatmasamman': [
        '$firstLine…\n\nहर रिश्ता ज़रूरी है, लेकिन कभी अपने आत्मसम्मान की क़ीमत पर नहीं। ख़ुद की क़द्र पहले कीजिए।\n\nसहमत हैं? "YES" लिखें।',
        'अपनी क़ीमत ख़ुद पहचानो, दुनिया बाद में मानेगी 👑\n\nसेव करें और फ़ॉलो करें $brand',
        'Self-respect se bada kuch nahi hota. Tag karo someone who needs this reminder.',
        'अब हर किसी को सफ़ाई देना बंद करो…\n\nसहमत हैं तो "💯" छोड़ें।',
      ],
      'nazm': [
        '$firstLine…\n\nकुछ शामें और कुछ अल्फ़ाज़ देर तक मन में ठहर जाते हैं। चाय की तरह धीरे-धीरे पढ़िए।\n\nकौन सी याद आज भी ताज़ा है?',
        'अल्फ़ाज़ जो काग़ज़ पर उतरकर सुकून बन जाएं ✒️\n\nसेव करें और फ़ॉलो करें $brand',
        'Kuch baatein shayarana hi achhi lagti hain — seedhi bhi aur gehri bhi. Sukoon mila toh share karo.',
        '$firstLine…\n\nमन शांत हुआ हो तो कमेंट में "🤍" लिखें।',
      ],
    };
    final list = map[category] ?? map['zindagi']!;
    return list[styleIdx.abs() % list.length];
  }

  static const List<String> _extraTags = [
    '#hindithoughts',
    '#instashayari',
    '#hindiwriters',
    '#suvichar',
    '#hindipoems',
    '#dailyquotes',
    '#truelines',
    '#deepthoughts',
    '#explorepage',
    '#reelsindia',
    '#shayarioftheday',
    '#hearttouching',
    '#zindagikibaatein',
  ];

  String rotateHashtags(String category, String handle, int seed) {
    final cleanBrand = handle.replaceAll(RegExp(r'[^a-zA-Z0-9_]'), '').toLowerCase();
    final brandTag = '#${cleanBrand.isEmpty ? 'prernareels' : cleanBrand}';
    final catRaw = _categoryHashtags[category] ??
        '#zindagi #hindiquotes #shayari #poetry #feelings #motivation #kavita';
    final catTags = catRaw
        .split(RegExp(r'\s+'))
        .map((e) => e.trim().toLowerCase())
        .where((e) => e.startsWith('#') && e != '#prernareels' && e != brandTag)
        .toList();

    final rotatedCat = <String>[];
    if (catTags.isNotEmpty) {
      for (var i = 0; i < catTags.length; i++) {
        rotatedCat.add(catTags[(i + seed) % catTags.length]);
      }
    }
    final rotatedExtra = <String>[];
    for (var i = 0; i < _extraTags.length; i++) {
      rotatedExtra.add(_extraTags[(i + seed * 3) % _extraTags.length]);
    }

    final merged = <String>[brandTag, '#shayari', '#hindiquotes'];
    for (final t in [...rotatedCat, ...rotatedExtra]) {
      if (!merged.contains(t)) merged.add(t);
      if (merged.length >= 11) break;
    }
    return merged.join(' ');
  }

  String optimizeHashtags(String raw, String category, String handle) {
    final fixed = raw
        .replaceAll(RegExp(r'#sayari\b', caseSensitive: false), '#shayari')
        .replaceAll(RegExp(r'#shayeri\b', caseSensitive: false), '#shayari')
        .replaceAll(RegExp(r'#motivaton\b', caseSensitive: false), '#motivation');
    final existing = fixed
        .split(RegExp(r'\s+'))
        .map((e) => e.trim().toLowerCase())
        .where((e) => e.startsWith('#') && e.length > 1)
        .toList();
    final pool = rotateHashtags(category, handle, 0).split(' ');
    final merged = <String>[];
    for (final t in [...existing, ...pool]) {
      if (!merged.contains(t)) merged.add(t);
      if (merged.length >= 12) break;
    }
    return merged.join(' ');
  }
}

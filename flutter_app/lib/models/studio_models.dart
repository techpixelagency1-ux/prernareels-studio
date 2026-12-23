import 'package:flutter/material.dart';

class QuoteTemplate {
  final String id;
  final String name;
  final String hindiName;
  final String tag;
  final String assetPath;
  final Color outerColor;
  final Color textColor;
  final Color mutedColor;
  final Color pillBg;
  final Color pillText;
  final Color quoteMarkColor;
  final String defaultFontId;
  final Rect safeRect; // normalized 0..1 inside square card
  final double rotationDeg;
  final bool isDark;
  final double headerY; // normalized 0..1
  final double footerY; // normalized 0..1
  final bool headerNeedsPill;
  final bool footerNeedsPill;

  const QuoteTemplate({
    required this.id,
    required this.name,
    required this.hindiName,
    required this.tag,
    required this.assetPath,
    required this.outerColor,
    required this.textColor,
    required this.mutedColor,
    required this.pillBg,
    required this.pillText,
    required this.quoteMarkColor,
    required this.defaultFontId,
    required this.safeRect,
    required this.rotationDeg,
    required this.isDark,
    this.headerY = 0.056,
    this.footerY = 0.942,
    this.headerNeedsPill = false,
    this.footerNeedsPill = false,
  });
}

const List<QuoteTemplate> kTemplates = [
  QuoteTemplate(
    id: 'torn_blush',
    name: 'Torn Blush',
    hindiName: 'फटा काग़ज़',
    tag: 'Signature',
    assetPath: 'assets/templates/torn-blush.jpg',
    outerColor: Color(0xFFD6C4BC),
    textColor: Color(0xFF2B211E),
    mutedColor: Color(0xFF6B564E),
    pillBg: Color(0xCCFFFFFF),
    pillText: Color(0xFF3A2C27),
    quoteMarkColor: Color(0x47412B26),
    defaultFontId: 'tiro',
    safeRect: Rect.fromLTWH(0.22, 0.20, 0.54, 0.56),
    rotationDeg: -8.0,
    isDark: false,
    headerNeedsPill: true,
    footerNeedsPill: true,
  ),
  QuoteTemplate(
    id: 'scrapbook_floral',
    name: 'Scrapbook',
    hindiName: 'स्क्रैपबुक फूल',
    tag: 'Editorial',
    assetPath: 'assets/templates/scrapbook-floral.jpg',
    outerColor: Color(0xFFCBBFA9),
    textColor: Color(0xFF2F261D),
    mutedColor: Color(0xFF705F4C),
    pillBg: Color(0xCCFCF8F0),
    pillText: Color(0xFF3E3226),
    quoteMarkColor: Color(0x405C4430),
    defaultFontId: 'noto',
    safeRect: Rect.fromLTWH(0.22, 0.23, 0.55, 0.55),
    rotationDeg: 0,
    isDark: false,
    headerNeedsPill: true,
    footerNeedsPill: true,
  ),
  QuoteTemplate(
    id: 'vintage_scroll',
    name: 'Parchment',
    hindiName: 'पुरानी दास्तान',
    tag: 'Classic',
    assetPath: 'assets/templates/vintage-scroll.jpg',
    outerColor: Color(0xFF5B4028),
    textColor: Color(0xFF2D1C0E),
    mutedColor: Color(0xFF4E331B),
    pillBg: Color(0xCCF4E4C6),
    pillText: Color(0xFF382210),
    quoteMarkColor: Color(0x47482A12),
    defaultFontId: 'tiro',
    safeRect: Rect.fromLTWH(0.20, 0.22, 0.63, 0.54),
    rotationDeg: 0,
    isDark: false,
    headerY: 0.185,
    footerY: 0.855,
  ),
  QuoteTemplate(
    id: 'moody_twilight',
    name: 'Charcoal',
    hindiName: 'रात की ख़ामोशी',
    tag: 'Dark Mood',
    assetPath: 'assets/templates/moody-twilight.jpg',
    outerColor: Color(0xFF221E1B),
    textColor: Color(0xFFF6F0E6),
    mutedColor: Color(0xFFC5B8A8),
    pillBg: Color(0x28FFFFFF),
    pillText: Color(0xFFEFE7DA),
    quoteMarkColor: Color(0x3DF6F0E6),
    defaultFontId: 'noto',
    safeRect: Rect.fromLTWH(0.14, 0.17, 0.72, 0.66),
    rotationDeg: 0,
    isDark: true,
  ),
  QuoteTemplate(
    id: 'minimal_ivory',
    name: 'Ivory Stamp',
    hindiName: 'सादा आइवरी',
    tag: 'Clean',
    assetPath: 'assets/templates/minimal-ivory.jpg',
    outerColor: Color(0xFFEFECE6),
    textColor: Color(0xFF231E1B),
    mutedColor: Color(0xFF6B5F56),
    pillBg: Color(0x189E4738),
    pillText: Color(0xFF4A3932),
    quoteMarkColor: Color(0x429E4738),
    defaultFontId: 'noto',
    safeRect: Rect.fromLTWH(0.14, 0.16, 0.72, 0.68),
    rotationDeg: 0,
    isDark: false,
  ),
];

QuoteTemplate templateById(String id) {
  return kTemplates.firstWhere(
    (t) => t.id == id,
    orElse: () => kTemplates.first,
  );
}

class CardFontOption {
  final String id;
  final String label;
  const CardFontOption(this.id, this.label);
}

const List<CardFontOption> kFontOptions = [
  CardFontOption('tiro', 'Tiro Serif (Classic)'),
  CardFontOption('noto', 'Noto Serif (Clean)'),
  CardFontOption('kalam', 'Kalam (Handwritten)'),
  CardFontOption('hind', 'Hind (Modern)'),
];

class PostFormatOption {
  final String id;
  final String label;
  final double aspect; // width / height
  final double exportWidth;
  final double exportHeight;

  const PostFormatOption(
    this.id,
    this.label,
    this.aspect,
    this.exportWidth,
    this.exportHeight,
  );
}

const List<PostFormatOption> kFormats = [
  PostFormatOption('1:1', '1:1', 1.0, 1080, 1080),
  PostFormatOption('4:5', '4:5', 0.8, 1080, 1350),
  PostFormatOption('9:16', '9:16', 9 / 16, 1080, 1920),
];

PostFormatOption formatById(String id) {
  return kFormats.firstWhere((f) => f.id == id, orElse: () => kFormats.first);
}

class QuoteItem {
  final String id;
  final String category;
  final String suggestedTemplate;
  final String text;
  final String caption;
  final String hashtags;

  const QuoteItem({
    required this.id,
    required this.category,
    required this.suggestedTemplate,
    required this.text,
    required this.caption,
    required this.hashtags,
  });

  factory QuoteItem.fromJson(Map<String, dynamic> j) => QuoteItem(
        id: j['id']?.toString() ?? '',
        category: j['category']?.toString() ?? 'zindagi',
        suggestedTemplate: j['suggestedTemplate']?.toString() ?? 'torn_blush',
        text: j['text']?.toString() ?? '',
        caption: j['caption']?.toString() ?? '',
        hashtags: j['hashtags']?.toString() ?? '',
      );
}

class DailySlot {
  final String time;
  final String label;
  final String category;
  const DailySlot(this.time, this.label, this.category);
}

const List<DailySlot> kDailySlots = [
  DailySlot('08:30 AM', 'Morning', 'motivation'),
  DailySlot('01:00 PM', 'Afternoon', 'zindagi'),
  DailySlot('06:30 PM', 'Evening', 'nazm'),
  DailySlot('09:30 PM', 'Night', 'dil'),
];

class PostCardData {
  final String id;
  final String quoteId;
  final String category;
  final String text;
  final String caption;
  final String hashtags;
  final String author;
  final String topLabel;
  final String templateId;
  final String fontId;
  final String format;
  final String align; // left | center | right
  final double fontSizeScale;
  final bool showHeader;
  final bool showQuoteMark;
  final bool showWatermark;
  final bool isPosted;
  final String slotTime;
  final String slotLabel;
  final int captionStyleIdx;
  final int hashtagSeed;
  final String createdAt;

  const PostCardData({
    required this.id,
    required this.quoteId,
    required this.category,
    required this.text,
    required this.caption,
    required this.hashtags,
    this.author = '',
    this.topLabel = '',
    this.templateId = 'torn_blush',
    this.fontId = 'tiro',
    this.format = '1:1',
    this.align = 'center',
    this.fontSizeScale = 1.0,
    this.showHeader = true,
    this.showQuoteMark = true,
    this.showWatermark = true,
    this.isPosted = false,
    this.slotTime = '',
    this.slotLabel = '',
    this.captionStyleIdx = 0,
    this.hashtagSeed = 0,
    this.createdAt = '',
  });

  PostCardData copyWith({
    String? quoteId,
    String? category,
    String? text,
    String? caption,
    String? hashtags,
    String? author,
    String? topLabel,
    String? templateId,
    String? fontId,
    String? format,
    String? align,
    double? fontSizeScale,
    bool? showHeader,
    bool? showQuoteMark,
    bool? showWatermark,
    bool? isPosted,
    String? slotTime,
    String? slotLabel,
    int? captionStyleIdx,
    int? hashtagSeed,
  }) {
    return PostCardData(
      id: id,
      quoteId: quoteId ?? this.quoteId,
      category: category ?? this.category,
      text: text ?? this.text,
      caption: caption ?? this.caption,
      hashtags: hashtags ?? this.hashtags,
      author: author ?? this.author,
      topLabel: topLabel ?? this.topLabel,
      templateId: templateId ?? this.templateId,
      fontId: fontId ?? this.fontId,
      format: format ?? this.format,
      align: align ?? this.align,
      fontSizeScale: fontSizeScale ?? this.fontSizeScale,
      showHeader: showHeader ?? this.showHeader,
      showQuoteMark: showQuoteMark ?? this.showQuoteMark,
      showWatermark: showWatermark ?? this.showWatermark,
      isPosted: isPosted ?? this.isPosted,
      slotTime: slotTime ?? this.slotTime,
      slotLabel: slotLabel ?? this.slotLabel,
      captionStyleIdx: captionStyleIdx ?? this.captionStyleIdx,
      hashtagSeed: hashtagSeed ?? this.hashtagSeed,
      createdAt: createdAt,
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'quoteId': quoteId,
        'category': category,
        'text': text,
        'caption': caption,
        'hashtags': hashtags,
        'author': author,
        'topLabel': topLabel,
        'templateId': templateId,
        'fontId': fontId,
        'format': format,
        'align': align,
        'fontSizeScale': fontSizeScale,
        'showHeader': showHeader,
        'showQuoteMark': showQuoteMark,
        'showWatermark': showWatermark,
        'isPosted': isPosted,
        'slotTime': slotTime,
        'slotLabel': slotLabel,
        'captionStyleIdx': captionStyleIdx,
        'hashtagSeed': hashtagSeed,
        'createdAt': createdAt,
      };

  factory PostCardData.fromJson(Map<String, dynamic> j) => PostCardData(
        id: j['id']?.toString() ?? '',
        quoteId: j['quoteId']?.toString() ?? '',
        category: j['category']?.toString() ?? 'zindagi',
        text: j['text']?.toString() ?? '',
        caption: j['caption']?.toString() ?? '',
        hashtags: j['hashtags']?.toString() ?? '',
        author: j['author']?.toString() ?? '',
        topLabel: j['topLabel']?.toString() ?? '',
        templateId: j['templateId']?.toString() ?? 'torn_blush',
        fontId: j['fontId']?.toString() ?? 'tiro',
        format: j['format']?.toString() ?? '1:1',
        align: j['align']?.toString() ?? 'center',
        fontSizeScale: (j['fontSizeScale'] as num?)?.toDouble() ?? 1.0,
        showHeader: j['showHeader'] as bool? ?? true,
        showQuoteMark: j['showQuoteMark'] as bool? ?? true,
        showWatermark: j['showWatermark'] as bool? ?? true,
        isPosted: j['isPosted'] as bool? ?? false,
        slotTime: j['slotTime']?.toString() ?? '',
        slotLabel: j['slotLabel']?.toString() ?? '',
        captionStyleIdx: (j['captionStyleIdx'] as num?)?.toInt() ?? 0,
        hashtagSeed: (j['hashtagSeed'] as num?)?.toInt() ?? 0,
        createdAt: j['createdAt']?.toString() ?? '',
      );
}

class InstagramAccount {
  final String id;
  final String displayName;
  final String handle;
  final String bio;
  final int avatarColorValue;
  final int followersCount;
  final int followingCount;
  final int basePostCount;
  final bool lockDesign;
  final String lockedTemplateId;
  final String fontId;
  final String format;
  final int dailyCount;
  final String defaultCategory;
  final String lastAutoBatchDate;
  final String igUserId;
  final String igAccessToken;
  final bool isApiConnected;

  const InstagramAccount({
    required this.id,
    required this.displayName,
    required this.handle,
    required this.bio,
    this.avatarColorValue = 0xFF9E4738,
    this.followersCount = 44,
    this.followingCount = 1,
    this.basePostCount = 50,
    this.lockDesign = true,
    this.lockedTemplateId = 'torn_blush',
    this.fontId = 'tiro',
    this.format = '1:1',
    this.dailyCount = 4,
    this.defaultCategory = 'all',
    this.lastAutoBatchDate = '',
    this.igUserId = '',
    this.igAccessToken = '',
    this.isApiConnected = false,
  });

  bool get isPrimaryPrerna =>
      handle.replaceAll('@', '').toLowerCase().contains('prernareels');

  InstagramAccount copyWith({
    String? displayName,
    String? handle,
    String? bio,
    int? avatarColorValue,
    int? followersCount,
    int? followingCount,
    int? basePostCount,
    bool? lockDesign,
    String? lockedTemplateId,
    String? fontId,
    String? format,
    int? dailyCount,
    String? defaultCategory,
    String? lastAutoBatchDate,
    String? igUserId,
    String? igAccessToken,
    bool? isApiConnected,
  }) {
    return InstagramAccount(
      id: id,
      displayName: displayName ?? this.displayName,
      handle: handle ?? this.handle,
      bio: bio ?? this.bio,
      avatarColorValue: avatarColorValue ?? this.avatarColorValue,
      followersCount: followersCount ?? this.followersCount,
      followingCount: followingCount ?? this.followingCount,
      basePostCount: basePostCount ?? this.basePostCount,
      lockDesign: lockDesign ?? this.lockDesign,
      lockedTemplateId: lockedTemplateId ?? this.lockedTemplateId,
      fontId: fontId ?? this.fontId,
      format: format ?? this.format,
      dailyCount: dailyCount ?? this.dailyCount,
      defaultCategory: defaultCategory ?? this.defaultCategory,
      lastAutoBatchDate: lastAutoBatchDate ?? this.lastAutoBatchDate,
      igUserId: igUserId ?? this.igUserId,
      igAccessToken: igAccessToken ?? this.igAccessToken,
      isApiConnected: isApiConnected ?? this.isApiConnected,
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'displayName': displayName,
        'handle': handle,
        'bio': bio,
        'avatarColorValue': avatarColorValue,
        'followersCount': followersCount,
        'followingCount': followingCount,
        'basePostCount': basePostCount,
        'lockDesign': lockDesign,
        'lockedTemplateId': lockedTemplateId,
        'fontId': fontId,
        'format': format,
        'dailyCount': dailyCount,
        'defaultCategory': defaultCategory,
        'lastAutoBatchDate': lastAutoBatchDate,
        'igUserId': igUserId,
        'igAccessToken': igAccessToken,
        'isApiConnected': isApiConnected,
      };

  factory InstagramAccount.fromJson(Map<String, dynamic> j) => InstagramAccount(
        id: j['id']?.toString() ?? 'prernareels-main',
        displayName: j['displayName']?.toString() ?? 'प्रेरणा रील्स',
        handle: j['handle']?.toString() ?? '@prernareels',
        bio: j['bio']?.toString() ??
            'हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें',
        avatarColorValue: (j['avatarColorValue'] as num?)?.toInt() ?? 0xFF9E4738,
        followersCount: (j['followersCount'] as num?)?.toInt() ?? 44,
        followingCount: (j['followingCount'] as num?)?.toInt() ?? 1,
        basePostCount: (j['basePostCount'] as num?)?.toInt() ?? 50,
        lockDesign: j['lockDesign'] as bool? ?? true,
        lockedTemplateId: j['lockedTemplateId']?.toString() ?? 'torn_blush',
        fontId: j['fontId']?.toString() ?? 'tiro',
        format: j['format']?.toString() ?? '1:1',
        dailyCount: (j['dailyCount'] as num?)?.toInt() ?? 4,
        defaultCategory: j['defaultCategory']?.toString() ?? 'all',
        lastAutoBatchDate: j['lastAutoBatchDate']?.toString() ?? '',
        igUserId: j['igUserId']?.toString() ?? '',
        igAccessToken: j['igAccessToken']?.toString() ?? '',
        isApiConnected: j['isApiConnected'] as bool? ?? false,
      );
}

class LockSettings {
  final bool enabled;
  final bool biometricEnabled;
  final String pinHash;
  final int timeoutSec;

  const LockSettings({
    this.enabled = false,
    this.biometricEnabled = true,
    this.pinHash = '',
    this.timeoutSec = 0,
  });

  LockSettings copyWith({
    bool? enabled,
    bool? biometricEnabled,
    String? pinHash,
    int? timeoutSec,
  }) =>
      LockSettings(
        enabled: enabled ?? this.enabled,
        biometricEnabled: biometricEnabled ?? this.biometricEnabled,
        pinHash: pinHash ?? this.pinHash,
        timeoutSec: timeoutSec ?? this.timeoutSec,
      );

  Map<String, dynamic> toJson() => {
        'enabled': enabled,
        'biometricEnabled': biometricEnabled,
        'pinHash': pinHash,
        'timeoutSec': timeoutSec,
      };

  factory LockSettings.fromJson(Map<String, dynamic> j) => LockSettings(
        enabled: j['enabled'] as bool? ?? false,
        biometricEnabled: j['biometricEnabled'] as bool? ?? true,
        pinHash: j['pinHash']?.toString() ?? '',
        timeoutSec: (j['timeoutSec'] as num?)?.toInt() ?? 0,
      );
}

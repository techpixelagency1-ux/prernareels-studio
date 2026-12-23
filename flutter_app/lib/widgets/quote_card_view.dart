import 'dart:math' as math;
import 'dart:typed_data';
import 'dart:ui' as ui;
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:google_fonts/google_fonts.dart';
import '../models/studio_models.dart';

TextStyle resolveHindiFont(String fontId, {required double size, required Color color, double height = 1.52}) {
  switch (fontId) {
    case 'noto':
      return GoogleFonts.notoSerifDevanagari(
        fontSize: size,
        fontWeight: FontWeight.w600,
        color: color,
        height: height,
      );
    case 'kalam':
      return GoogleFonts.kalam(
        fontSize: size,
        fontWeight: FontWeight.w400,
        color: color,
        height: height,
      );
    case 'hind':
      return GoogleFonts.hind(
        fontSize: size,
        fontWeight: FontWeight.w500,
        color: color,
        height: height,
      );
    case 'tiro':
    default:
      return GoogleFonts.tiroDevanagariHindi(
        fontSize: size,
        fontWeight: FontWeight.w400,
        color: color,
        height: height,
      );
  }
}

class QuoteCardView extends StatelessWidget {
  final PostCardData post;
  final InstagramAccount account;
  final double borderRadius;

  const QuoteCardView({
    super.key,
    required this.post,
    required this.account,
    this.borderRadius = 0,
  });

  @override
  Widget build(BuildContext context) {
    final tpl = templateById(post.templateId);
    final fmt = formatById(post.format);
    final topLabel = post.topLabel.trim().isNotEmpty ? post.topLabel.trim() : account.displayName;
    final handle = account.handle.trim().isNotEmpty ? account.handle.trim() : '@prernareels';

    final textAlign = post.align == 'left'
        ? TextAlign.left
        : post.align == 'right'
            ? TextAlign.right
            : TextAlign.center;

    return ClipRRect(
      borderRadius: BorderRadius.circular(borderRadius),
      child: AspectRatio(
        aspectRatio: fmt.aspect,
        child: LayoutBuilder(
          builder: (context, constraints) {
            final w = constraints.maxWidth;
            final h = constraints.maxHeight;
            final isTall = h > w + 1;
            final cardSize = w;
            final cardTop = isTall
                ? (fmt.id == '9:16' ? (h - cardSize) * 0.44 : (h - cardSize) / 2)
                : 0.0;

            final safe = tpl.safeRect;
            final safeW = safe.width * cardSize;
            final safeH = safe.height * cardSize;
            final safeLeft = safe.left * cardSize;
            final safeTop = cardTop + safe.top * cardSize;

            final baseFont = (tpl.isDark || tpl.id == 'minimal_ivory' ? 0.051 : 0.045) *
                cardSize *
                post.fontSizeScale;

            return Container(
              color: tpl.outerColor,
              child: Stack(
                fit: StackFit.expand,
                children: [
                  if (isTall)
                    Opacity(
                      opacity: 0.30,
                      child: ImageFiltered(
                        imageFilter: ui.ImageFilter.blur(sigmaX: 16, sigmaY: 16),
                        child: Image.asset(tpl.assetPath, fit: BoxFit.cover),
                      ),
                    ),

                  // Crisp 1:1 editorial paper card artwork
                  Positioned(
                    left: 0,
                    top: cardTop,
                    width: cardSize,
                    height: cardSize,
                    child: Container(
                      decoration: isTall
                          ? BoxDecoration(
                              boxShadow: [
                                BoxShadow(
                                  color: Colors.black.withValues(alpha: tpl.isDark ? 0.45 : 0.18),
                                  blurRadius: 24,
                                  offset: const Offset(0, 6),
                                ),
                              ],
                            )
                          : null,
                      child: Image.asset(tpl.assetPath, fit: BoxFit.cover),
                    ),
                  ),

                  // Subtle Quote Text inside exact template safe zone (tilted naturally for Torn Blush)
                  Positioned(
                    left: safeLeft,
                    top: safeTop,
                    width: safeW,
                    height: safeH,
                    child: Transform.rotate(
                      angle: tpl.rotationDeg * math.pi / 180.0,
                      child: Padding(
                        padding: EdgeInsets.all(cardSize * 0.015),
                        child: FittedBox(
                          fit: BoxFit.scaleDown,
                          child: SizedBox(
                            width: safeW * 0.94,
                            child: Column(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                if (post.showQuoteMark)
                                  Text(
                                    '“',
                                    style: GoogleFonts.cormorantGaramond(
                                      fontSize: cardSize * 0.088,
                                      fontWeight: FontWeight.w700,
                                      color: tpl.quoteMarkColor,
                                      height: 0.65,
                                    ),
                                  ),
                                Text(
                                  post.text,
                                  textAlign: textAlign,
                                  style: resolveHindiFont(
                                    post.fontId,
                                    size: baseFont,
                                    color: tpl.textColor,
                                  ).copyWith(
                                    shadows: tpl.isDark
                                        ? [
                                            const Shadow(
                                              color: Color(0x88000000),
                                              blurRadius: 8,
                                            ),
                                          ]
                                        : null,
                                  ),
                                ),
                                if (post.author.trim().isNotEmpty) ...[
                                  SizedBox(height: cardSize * 0.022),
                                  Container(
                                    width: cardSize * 0.055,
                                    height: 1.2,
                                    color: tpl.mutedColor.withValues(alpha: 0.45),
                                  ),
                                  SizedBox(height: cardSize * 0.014),
                                  Text(
                                    post.author.trim().startsWith('—')
                                        ? post.author.trim()
                                        : '— ${post.author.trim()}',
                                    textAlign: textAlign,
                                    style: GoogleFonts.notoSerifDevanagari(
                                      fontSize: cardSize * 0.024,
                                      fontWeight: FontWeight.w500,
                                      color: tpl.mutedColor,
                                    ),
                                  ),
                                ],
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                  ),

                  // Fixed Top Brand Header with Official PrernaReels Logo
                  if (post.showHeader && topLabel.isNotEmpty)
                    Positioned(
                      left: 0,
                      right: 0,
                      top: isTall
                          ? cardTop * 0.42
                          : cardSize * tpl.headerY - cardSize * 0.032,
                      child: Center(
                        child: Container(
                          padding: (tpl.headerNeedsPill || account.isPrimaryPrerna) && !isTall
                              ? EdgeInsets.fromLTRB(
                                  cardSize * 0.014,
                                  cardSize * 0.008,
                                  cardSize * 0.032,
                                  cardSize * 0.008,
                                )
                              : EdgeInsets.symmetric(
                                  horizontal: cardSize * 0.022,
                                  vertical: cardSize * 0.008,
                                ),
                          decoration: tpl.headerNeedsPill && !isTall
                              ? BoxDecoration(
                                  color: tpl.pillBg,
                                  borderRadius: BorderRadius.circular(999),
                                  boxShadow: [
                                    BoxShadow(
                                      color: Colors.black.withValues(alpha: 0.06),
                                      blurRadius: 6,
                                    ),
                                  ],
                                )
                              : (tpl.isDark
                                  ? BoxDecoration(
                                      color: Colors.black.withValues(alpha: 0.28),
                                      borderRadius: BorderRadius.circular(999),
                                      border: Border.all(
                                        color: const Color(0x44E4B653),
                                        width: 0.8,
                                      ),
                                    )
                                  : null),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              if (account.isPrimaryPrerna) ...[
                                Container(
                                  padding: EdgeInsets.all(cardSize * 0.0025),
                                  decoration: BoxDecoration(
                                    shape: BoxShape.circle,
                                    border: Border.all(
                                      color: const Color(0xFFD9A63C),
                                      width: math.max(1.0, cardSize * 0.0025),
                                    ),
                                  ),
                                  child: ClipOval(
                                    child: Image.asset(
                                      'assets/images/logo.png',
                                      width: cardSize * 0.056,
                                      height: cardSize * 0.056,
                                      fit: BoxFit.cover,
                                    ),
                                  ),
                                ),
                                SizedBox(width: cardSize * 0.016),
                              ],
                              Text(
                                topLabel,
                                style: GoogleFonts.notoSerifDevanagari(
                                  fontSize: cardSize * 0.027,
                                  fontWeight: FontWeight.w700,
                                  color: tpl.headerNeedsPill && !isTall
                                      ? tpl.pillText
                                      : tpl.mutedColor,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),

                  // Fixed Bottom @handle Watermark Pill
                  if (post.showWatermark && handle.isNotEmpty)
                    Positioned(
                      left: 0,
                      right: 0,
                      top: isTall
                          ? cardTop + cardSize + (h - (cardTop + cardSize)) * 0.36
                          : cardSize * tpl.footerY - cardSize * 0.024,
                      child: Center(
                        child: Container(
                          padding: tpl.footerNeedsPill && !isTall
                              ? EdgeInsets.symmetric(
                                  horizontal: cardSize * 0.03,
                                  vertical: cardSize * 0.008,
                                )
                              : EdgeInsets.zero,
                          decoration: tpl.footerNeedsPill && !isTall
                              ? BoxDecoration(
                                  color: tpl.pillBg,
                                  borderRadius: BorderRadius.circular(999),
                                )
                              : null,
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                Icons.camera_alt_outlined,
                                size: cardSize * 0.024,
                                color: tpl.isDark
                                    ? const Color(0xE0F6F0E6)
                                    : (tpl.id == 'vintage_scroll' && isTall
                                        ? const Color(0xFFF6E8CF)
                                        : tpl.pillText),
                              ),
                              SizedBox(width: cardSize * 0.011),
                              Text(
                                handle,
                                style: GoogleFonts.plusJakartaSans(
                                  fontSize: cardSize * 0.023,
                                  fontWeight: FontWeight.w700,
                                  color: tpl.isDark
                                      ? const Color(0xE0F6F0E6)
                                      : (tpl.id == 'vintage_scroll' && isTall
                                          ? const Color(0xFFF6E8CF)
                                          : tpl.pillText),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

/// Captures a RepaintBoundary widget as crisp HD PNG bytes for sharing / saving
Future<Uint8List?> captureBoundaryToPng(GlobalKey key, {double pixelRatio = 3.0}) async {
  final ctx = key.currentContext;
  if (ctx == null) return null;
  final boundary = ctx.findRenderObject() as RenderRepaintBoundary?;
  if (boundary == null) return null;
  final image = await boundary.toImage(pixelRatio: pixelRatio);
  final byteData = await image.toByteData(format: ui.ImageByteFormat.png);
  return byteData?.buffer.asUint8List();
}

import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../models/studio_models.dart';
import '../services/instagram_api_service.dart';
import '../services/quote_repository.dart';
import 'quote_card_view.dart';

class PostEditorSheet extends StatefulWidget {
  final PostCardData post;
  final InstagramAccount account;
  final QuoteRepository repo;
  final ValueChanged<PostCardData> onChanged;
  final VoidCallback onDelete;
  final VoidCallback onTogglePosted;
  final VoidCallback onSaveToLibrary;

  const PostEditorSheet({
    super.key,
    required this.post,
    required this.account,
    required this.repo,
    required this.onChanged,
    required this.onDelete,
    required this.onTogglePosted,
    required this.onSaveToLibrary,
  });

  @override
  State<PostEditorSheet> createState() => _PostEditorSheetState();
}

class _PostEditorSheetState extends State<PostEditorSheet> {
  final GlobalKey _captureKey = GlobalKey();
  late PostCardData _draft;
  late final TextEditingController _textCtrl;
  late final TextEditingController _authorCtrl;
  late final TextEditingController _topLabelCtrl;
  late final TextEditingController _captionCtrl;
  late final TextEditingController _tagsCtrl;
  final TextEditingController _publicUrlCtrl = TextEditingController();
  bool _busyShare = false;
  bool _busyPublish = false;

  @override
  void initState() {
    super.initState();
    _draft = widget.post;
    _textCtrl = TextEditingController(text: _draft.text);
    _authorCtrl = TextEditingController(text: _draft.author);
    _topLabelCtrl = TextEditingController(
      text: _draft.topLabel.isNotEmpty ? _draft.topLabel : widget.account.displayName,
    );
    _captionCtrl = TextEditingController(text: _draft.caption);
    _tagsCtrl = TextEditingController(text: _draft.hashtags);
  }

  @override
  void dispose() {
    _textCtrl.dispose();
    _authorCtrl.dispose();
    _topLabelCtrl.dispose();
    _captionCtrl.dispose();
    _tagsCtrl.dispose();
    _publicUrlCtrl.dispose();
    super.dispose();
  }

  void _update(PostCardData next) {
    setState(() => _draft = next);
    widget.onChanged(next);
  }

  void _regenAll() {
    final nextQ = widget.repo.pickReplacement(_draft.quoteId, _draft.category);
    if (nextQ == null) return;
    final nextStyle = (_draft.captionStyleIdx + 1) % 4;
    final nextSeed = _draft.hashtagSeed + 1;
    final cap = widget.repo.generateCaptionVariant(
      nextQ.text,
      nextQ.category,
      nextStyle,
      widget.account.handle,
    );
    final tags = widget.repo.rotateHashtags(nextQ.category, widget.account.handle, nextSeed);
    _textCtrl.text = nextQ.text;
    _captionCtrl.text = cap;
    _tagsCtrl.text = tags;
    _update(
      _draft.copyWith(
        quoteId: nextQ.id,
        category: nextQ.category,
        text: nextQ.text,
        caption: cap,
        hashtags: tags,
        captionStyleIdx: nextStyle,
        hashtagSeed: nextSeed,
      ),
    );
    _snack('Regenerated quote, caption & tags ✓');
  }

  void _regenCaption() {
    final nextStyle = (_draft.captionStyleIdx + 1) % 4;
    final cap = widget.repo.generateCaptionVariant(
      _draft.text,
      _draft.category,
      nextStyle,
      widget.account.handle,
    );
    _captionCtrl.text = cap;
    _update(_draft.copyWith(caption: cap, captionStyleIdx: nextStyle));
    _snack('New growth caption ready ✓');
  }

  void _regenTags() {
    final nextSeed = _draft.hashtagSeed + 1;
    final tags = widget.repo.rotateHashtags(_draft.category, widget.account.handle, nextSeed);
    _tagsCtrl.text = tags;
    _update(_draft.copyWith(hashtags: tags, hashtagSeed: nextSeed));
    _snack('Fresh hashtags generated ✓');
  }

  Future<void> _shareToInstagram() async {
    setState(() => _busyShare = true);
    try {
      final fullCaption = '${_draft.caption.trim()}\n\n${_draft.hashtags.trim()}'.trim();
      await Clipboard.setData(ClipboardData(text: fullCaption));
      final png = await captureBoundaryToPng(_captureKey, pixelRatio: 3.2);
      if (png == null) {
        _snack('Could not render PNG. Try again.');
        return;
      }
      final dir = await getTemporaryDirectory();
      final slug = widget.account.handle.replaceAll(RegExp(r'[^a-zA-Z0-9_]'), '').toLowerCase();
      final file = File('${dir.path}/${slug}_${DateTime.now().millisecondsSinceEpoch}.png');
      await file.writeAsBytes(png);
      await SharePlus.instance.share(
        ShareParams(
          files: [XFile(file.path, mimeType: 'image/png')],
          text: fullCaption,
          subject: 'Post for ${widget.account.handle}',
        ),
      );
      _snack('Caption copied! Choose Instagram to post');
    } catch (_) {
      _snack('Share failed or cancelled');
    } finally {
      if (mounted) setState(() => _busyShare = false);
    }
  }

  Future<void> _publishViaApi() async {
    if (_publicUrlCtrl.text.trim().isEmpty) {
      _snack('Paste a public HTTPS image URL first');
      return;
    }
    setState(() => _busyPublish = true);
    try {
      await InstagramApiService.publishImageUrl(
        igUserId: widget.account.igUserId,
        accessToken: widget.account.igAccessToken,
        imageUrl: _publicUrlCtrl.text.trim(),
        caption: '${_draft.caption.trim()}\n\n${_draft.hashtags.trim()}'.trim(),
      );
      if (!_draft.isPosted) widget.onTogglePosted();
      _snack('Published live to ${widget.account.handle}!');
    } catch (e) {
      _snack(e.toString().replaceAll('Exception: ', ''));
    } finally {
      if (mounted) setState(() => _busyPublish = false);
    }
  }

  void _snack(String msg) {
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(msg), behavior: SnackBarBehavior.floating),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: const Color(0xFFF6F3EE),
      appBar: AppBar(
        backgroundColor: const Color(0xFFFCFAF6),
        surfaceTintColor: Colors.transparent,
        title: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Edit Post', style: TextStyle(fontSize: 17, fontWeight: FontWeight.w800)),
            Text(widget.account.handle, style: TextStyle(fontSize: 11.5, color: Colors.grey.shade600)),
          ],
        ),
        actions: [
          IconButton(
            tooltip: 'Regenerate Quote + Caption + Tags',
            onPressed: _regenAll,
            icon: const Icon(Icons.refresh_rounded),
          ),
          IconButton(
            tooltip: 'Save to Library',
            onPressed: () {
              widget.onSaveToLibrary();
              _snack('Saved to Library ✓');
            },
            icon: const Icon(Icons.bookmark_border_rounded),
          ),
          IconButton(
            tooltip: 'Delete',
            onPressed: () {
              widget.onDelete();
              Navigator.pop(context);
            },
            icon: const Icon(Icons.delete_outline_rounded, color: Color(0xFFB23A3A)),
          ),
        ],
      ),
      body: Column(
        children: [
          Expanded(
            child: ListView(
              padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
              children: [
                // Crisp Live Card Preview
                Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: 340),
                    child: Container(
                      decoration: BoxDecoration(
                        borderRadius: BorderRadius.circular(14),
                        boxShadow: [
                          BoxShadow(
                            color: Colors.black.withValues(alpha: 0.12),
                            blurRadius: 20,
                            offset: const Offset(0, 8),
                          ),
                        ],
                      ),
                      child: RepaintBoundary(
                        key: _captureKey,
                        child: QuoteCardView(
                          post: _draft,
                          account: widget.account,
                          borderRadius: 12,
                        ),
                      ),
                    ),
                  ),
                ),
                const SizedBox(height: 16),

                // Template Selector Strip
                const Text('Signature Design', style: TextStyle(fontWeight: FontWeight.w700, fontSize: 13)),
                const SizedBox(height: 8),
                SizedBox(
                  height: 76,
                  child: ListView.separated(
                    scrollDirection: Axis.horizontal,
                    itemCount: kTemplates.length,
                    separatorBuilder: (_, _) => const SizedBox(width: 8),
                    itemBuilder: (_, i) {
                      final t = kTemplates[i];
                      final sel = _draft.templateId == t.id;
                      return GestureDetector(
                        onTap: () => _update(_draft.copyWith(templateId: t.id)),
                        child: Container(
                          width: 66,
                          padding: const EdgeInsets.all(3),
                          decoration: BoxDecoration(
                            color: Colors.white,
                            borderRadius: BorderRadius.circular(10),
                            border: Border.all(
                              color: sel ? const Color(0xFF141210) : Colors.black12,
                              width: sel ? 2 : 1,
                            ),
                          ),
                          child: Column(
                            children: [
                              Expanded(
                                child: ClipRRect(
                                  borderRadius: BorderRadius.circular(6),
                                  child: Image.asset(t.assetPath, fit: BoxFit.cover, width: double.infinity),
                                ),
                              ),
                              const SizedBox(height: 2),
                              Text(
                                t.name.split(' ').first,
                                overflow: TextOverflow.ellipsis,
                                style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w700),
                              ),
                            ],
                          ),
                        ),
                      );
                    },
                  ),
                ),
                const SizedBox(height: 16),

                // Quote Text
                TextField(
                  controller: _textCtrl,
                  maxLines: 4,
                  onChanged: (v) => _update(_draft.copyWith(text: v)),
                  decoration: const InputDecoration(
                    labelText: 'Hindi Quote Text',
                    filled: true,
                    fillColor: Colors.white,
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 12),

                Row(
                  children: [
                    Expanded(
                      child: TextField(
                        controller: _topLabelCtrl,
                        onChanged: (v) => _update(_draft.copyWith(topLabel: v)),
                        decoration: const InputDecoration(
                          labelText: 'Top Label',
                          filled: true,
                          fillColor: Colors.white,
                          border: OutlineInputBorder(),
                        ),
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: TextField(
                        controller: _authorCtrl,
                        onChanged: (v) => _update(_draft.copyWith(author: v)),
                        decoration: const InputDecoration(
                          labelText: 'Author (opt.)',
                          filled: true,
                          fillColor: Colors.white,
                          border: OutlineInputBorder(),
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 12),

                Row(
                  children: [
                    Expanded(
                      child: DropdownButtonFormField<String>(
                        initialValue: _draft.fontId,
                        decoration: const InputDecoration(
                          labelText: 'Hindi Font',
                          filled: true,
                          fillColor: Colors.white,
                          border: OutlineInputBorder(),
                        ),
                        items: kFontOptions
                            .map((f) => DropdownMenuItem(value: f.id, child: Text(f.label, overflow: TextOverflow.ellipsis)))
                            .toList(),
                        onChanged: (v) => _update(_draft.copyWith(fontId: v ?? 'tiro')),
                      ),
                    ),
                    const SizedBox(width: 10),
                    DropdownButton<String>(
                      value: _draft.format,
                      items: kFormats
                          .map((f) => DropdownMenuItem(value: f.id, child: Text(f.label)))
                          .toList(),
                      onChanged: (v) => _update(_draft.copyWith(format: v ?? '1:1')),
                    ),
                  ],
                ),
                const SizedBox(height: 10),

                Row(
                  children: [
                    const Text('Text Size', style: TextStyle(fontWeight: FontWeight.w600, fontSize: 13)),
                    Expanded(
                      child: Slider(
                        value: _draft.fontSizeScale,
                        min: 0.72,
                        max: 1.32,
                        activeColor: const Color(0xFFA6412F),
                        onChanged: (v) => _update(_draft.copyWith(fontSizeScale: v)),
                      ),
                    ),
                    Text('${(_draft.fontSizeScale * 100).round()}%'),
                  ],
                ),

                Wrap(
                  spacing: 8,
                  children: [
                    FilterChip(
                      label: const Text('Header'),
                      selected: _draft.showHeader,
                      onSelected: (v) => _update(_draft.copyWith(showHeader: v)),
                    ),
                    FilterChip(
                      label: const Text('Quote “'),
                      selected: _draft.showQuoteMark,
                      onSelected: (v) => _update(_draft.copyWith(showQuoteMark: v)),
                    ),
                    FilterChip(
                      label: const Text('@handle'),
                      selected: _draft.showWatermark,
                      onSelected: (v) => _update(_draft.copyWith(showWatermark: v)),
                    ),
                    ChoiceChip(
                      label: const Text('Left'),
                      selected: _draft.align == 'left',
                      onSelected: (_) => _update(_draft.copyWith(align: 'left')),
                    ),
                    ChoiceChip(
                      label: const Text('Center'),
                      selected: _draft.align == 'center',
                      onSelected: (_) => _update(_draft.copyWith(align: 'center')),
                    ),
                  ],
                ),
                const Divider(height: 28),

                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Text('Instagram Caption', style: TextStyle(fontWeight: FontWeight.w800, fontSize: 14)),
                    TextButton.icon(
                      onPressed: _regenCaption,
                      icon: const Icon(Icons.refresh_rounded, size: 16),
                      label: const Text('New Caption'),
                    ),
                  ],
                ),
                TextField(
                  controller: _captionCtrl,
                  maxLines: 4,
                  onChanged: (v) => _update(_draft.copyWith(caption: v)),
                  decoration: const InputDecoration(
                    filled: true,
                    fillColor: Colors.white,
                    border: OutlineInputBorder(),
                  ),
                ),
                const SizedBox(height: 12),

                Row(
                  children: [
                    const Text('Hashtags', style: TextStyle(fontWeight: FontWeight.w800, fontSize: 14)),
                    const Spacer(),
                    TextButton.icon(
                      onPressed: _regenTags,
                      icon: const Icon(Icons.refresh_rounded, size: 15),
                      label: const Text('New Tags'),
                    ),
                    TextButton(
                      onPressed: () {
                        final fixed = widget.repo.optimizeHashtags(
                          _draft.hashtags,
                          _draft.category,
                          widget.account.handle,
                        );
                        _tagsCtrl.text = fixed;
                        _update(_draft.copyWith(hashtags: fixed));
                        _snack('Hashtags optimized (#shayari fixed)');
                      },
                      child: const Text('Optimize'),
                    ),
                  ],
                ),
                TextField(
                  controller: _tagsCtrl,
                  maxLines: 2,
                  onChanged: (v) => _update(_draft.copyWith(hashtags: v)),
                  decoration: const InputDecoration(
                    filled: true,
                    fillColor: Colors.white,
                    border: OutlineInputBorder(),
                  ),
                ),

                if (widget.account.isApiConnected) ...[
                  const SizedBox(height: 16),
                  Container(
                    padding: const EdgeInsets.all(14),
                    decoration: BoxDecoration(
                      color: const Color(0xFFEFF6F1),
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: const Color(0xFF1F7A53).withValues(alpha: 0.25)),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        const Text(
                          'Direct Publish (Meta Graph API)',
                          style: TextStyle(fontWeight: FontWeight.w700, color: Color(0xFF1F7A53)),
                        ),
                        const SizedBox(height: 8),
                        TextField(
                          controller: _publicUrlCtrl,
                          decoration: const InputDecoration(
                            hintText: 'https://... public image URL',
                            filled: true,
                            fillColor: Colors.white,
                            border: OutlineInputBorder(),
                          ),
                        ),
                        const SizedBox(height: 8),
                        FilledButton.icon(
                          onPressed: _busyPublish ? null : _publishViaApi,
                          style: FilledButton.styleFrom(backgroundColor: const Color(0xFF1F7A53)),
                          icon: const Icon(Icons.send_rounded, size: 17),
                          label: Text(_busyPublish ? 'Publishing...' : 'Publish to ${widget.account.handle}'),
                        ),
                      ],
                    ),
                  ),
                ],
              ],
            ),
          ),

          // Sticky Native Bottom Action Bar
          SafeArea(
            top: false,
            child: Container(
              padding: const EdgeInsets.fromLTRB(16, 10, 16, 10),
              decoration: const BoxDecoration(
                color: Colors.white,
                border: Border(top: BorderSide(color: Color(0x18000000))),
              ),
              child: Row(
                children: [
                  OutlinedButton.icon(
                    onPressed: () {
                      final full = '${_draft.caption.trim()}\n\n${_draft.hashtags.trim()}'.trim();
                      Clipboard.setData(ClipboardData(text: full));
                      _snack('Caption & hashtags copied ✓');
                    },
                    icon: const Icon(Icons.copy_rounded, size: 17),
                    label: const Text('Copy'),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    child: FilledButton.icon(
                      onPressed: _busyShare ? null : _shareToInstagram,
                      style: FilledButton.styleFrom(
                        backgroundColor: const Color(0xFFA6412F),
                        padding: const EdgeInsets.symmetric(vertical: 13),
                      ),
                      icon: const Icon(Icons.share_rounded, size: 18),
                      label: Text(_busyShare ? 'Preparing HD PNG...' : 'Share to Instagram'),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

import 'package:flutter/material.dart';
import '../models/studio_models.dart';
import '../services/instagram_api_service.dart';

class AccountsSheet extends StatefulWidget {
  final List<InstagramAccount> accounts;
  final String activeAccountId;
  final ValueChanged<String> onSwitch;
  final ValueChanged<InstagramAccount> onAdd;
  final void Function(String id, InstagramAccount updated) onUpdate;
  final ValueChanged<String> onDelete;

  const AccountsSheet({
    super.key,
    required this.accounts,
    required this.activeAccountId,
    required this.onSwitch,
    required this.onAdd,
    required this.onUpdate,
    required this.onDelete,
  });

  @override
  State<AccountsSheet> createState() => _AccountsSheetState();
}

class _AccountsSheetState extends State<AccountsSheet> with SingleTickerProviderStateMixin {
  late final TabController _tabs;
  final _nameCtrl = TextEditingController();
  final _handleCtrl = TextEditingController();
  final _bioCtrl = TextEditingController(text: 'सच्चे हिंदी अल्फ़ाज़ • दैनिक प्रेरणा ✍️');
  String _newTpl = 'torn_blush';
  int _newColor = 0xFF9E4738;

  late final TextEditingController _igIdCtrl;
  late final TextEditingController _igTokenCtrl;
  bool _verifying = false;
  String _apiMsg = '';

  static const _colors = [0xFFDCA236, 0xFF9E4738, 0xFF1E1A17, 0xFF2D6A4F, 0xFF9B6463];

  InstagramAccount get _active => widget.accounts.firstWhere(
        (a) => a.id == widget.activeAccountId,
        orElse: () => widget.accounts.first,
      );

  @override
  void initState() {
    super.initState();
    _tabs = TabController(length: 3, vsync: this);
    _igIdCtrl = TextEditingController(text: _active.igUserId);
    _igTokenCtrl = TextEditingController(text: _active.igAccessToken);
  }

  @override
  void dispose() {
    _tabs.dispose();
    _nameCtrl.dispose();
    _handleCtrl.dispose();
    _bioCtrl.dispose();
    _igIdCtrl.dispose();
    _igTokenCtrl.dispose();
    super.dispose();
  }

  void _addPage() {
    final raw = _handleCtrl.text.trim();
    if (raw.isEmpty) return;
    final handle = raw.startsWith('@') ? raw : '@$raw';
    final acc = InstagramAccount(
      id: 'acc-${DateTime.now().millisecondsSinceEpoch}',
      displayName: _nameCtrl.text.trim().isEmpty ? handle.replaceAll('@', '') : _nameCtrl.text.trim(),
      handle: handle,
      bio: _bioCtrl.text.trim(),
      avatarColorValue: _newColor,
      lockedTemplateId: _newTpl,
      followersCount: 0,
      followingCount: 0,
      basePostCount: 0,
    );
    widget.onAdd(acc);
    _nameCtrl.clear();
    _handleCtrl.clear();
    _tabs.animateTo(0);
  }

  Future<void> _verifyMeta() async {
    setState(() {
      _verifying = true;
      _apiMsg = '';
    });
    try {
      final res = await InstagramApiService.verifyAccount(
        igUserId: _igIdCtrl.text,
        accessToken: _igTokenCtrl.text,
      );
      final updated = _active.copyWith(
        igUserId: _igIdCtrl.text.trim(),
        igAccessToken: _igTokenCtrl.text.trim(),
        isApiConnected: true,
        handle: (res['username'] as String?)?.isNotEmpty == true ? res['username'] as String : _active.handle,
        followersCount: res['followersCount'] as int? ?? _active.followersCount,
        followingCount: res['followingCount'] as int? ?? _active.followingCount,
        basePostCount: res['mediaCount'] as int? ?? _active.basePostCount,
      );
      widget.onUpdate(_active.id, updated);
      setState(() => _apiMsg = 'Connected ${updated.handle} via Official Meta API ✓');
    } catch (e) {
      setState(() => _apiMsg = 'Error: ${e.toString().replaceAll('Exception: ', '')}');
    } finally {
      if (mounted) setState(() => _verifying = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final bottom = MediaQuery.of(context).viewInsets.bottom;
    return SizedBox(
      height: MediaQuery.of(context).size.height * 0.80,
      child: Padding(
        padding: EdgeInsets.only(bottom: bottom),
        child: Column(
          children: [
            const SizedBox(height: 10),
            Container(
              width: 40,
              height: 4,
              decoration: BoxDecoration(
                color: Colors.black12,
                borderRadius: BorderRadius.circular(99),
              ),
            ),
            const Padding(
              padding: EdgeInsets.fromLTRB(20, 14, 20, 8),
              child: Row(
                children: [
                  Expanded(
                    child: Text(
                      'Instagram Pages & Login',
                      style: TextStyle(fontSize: 19, fontWeight: FontWeight.w800),
                    ),
                  ),
                ],
              ),
            ),
            TabBar(
              controller: _tabs,
              labelColor: const Color(0xFF141210),
              indicatorColor: const Color(0xFFA6412F),
              tabs: [
                Tab(text: 'Pages (${widget.accounts.length})'),
                const Tab(text: 'Add Page'),
                const Tab(text: 'Meta API'),
              ],
            ),
            Expanded(
              child: TabBarView(
                controller: _tabs,
                children: [
                  ListView.separated(
                    padding: const EdgeInsets.all(16),
                    itemCount: widget.accounts.length,
                    separatorBuilder: (_, _) => const SizedBox(height: 10),
                    itemBuilder: (_, i) {
                      final acc = widget.accounts[i];
                      final isCur = acc.id == widget.activeAccountId;
                      final tpl = templateById(acc.lockedTemplateId);
                      return Container(
                        padding: const EdgeInsets.all(12),
                        decoration: BoxDecoration(
                          color: isCur ? const Color(0xFFFFFDF9) : Colors.grey.shade50,
                          borderRadius: BorderRadius.circular(14),
                          border: Border.all(
                            color: isCur ? const Color(0xFFA6412F) : Colors.black12,
                            width: isCur ? 1.5 : 1,
                          ),
                        ),
                        child: Row(
                          children: [
                            if (acc.isPrimaryPrerna)
                              ClipOval(
                                child: Image.asset('assets/images/logo.png', width: 46, height: 46, fit: BoxFit.cover),
                              )
                            else
                              CircleAvatar(
                                radius: 23,
                                backgroundColor: Color(acc.avatarColorValue),
                                child: Text(
                                  acc.displayName.characters.first,
                                  style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w700, fontSize: 18),
                                ),
                              ),
                            const SizedBox(width: 12),
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Text(acc.displayName, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15)),
                                  Text(
                                    '${acc.handle} · ${tpl.name}',
                                    style: TextStyle(color: Colors.grey.shade600, fontSize: 12.5),
                                  ),
                                ],
                              ),
                            ),
                            if (isCur)
                              Container(
                                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
                                decoration: BoxDecoration(
                                  color: const Color(0xFFE7F4ED),
                                  borderRadius: BorderRadius.circular(99),
                                ),
                                child: const Text(
                                  'Active',
                                  style: TextStyle(color: Color(0xFF1F7A53), fontWeight: FontWeight.w700, fontSize: 12),
                                ),
                              )
                            else
                              OutlinedButton(
                                onPressed: () {
                                  widget.onSwitch(acc.id);
                                  Navigator.pop(context);
                                },
                                child: const Text('Switch'),
                              ),
                            if (widget.accounts.length > 1)
                              IconButton(
                                icon: const Icon(Icons.delete_outline_rounded, size: 20, color: Color(0xFFB23A3A)),
                                onPressed: () => widget.onDelete(acc.id),
                              ),
                          ],
                        ),
                      );
                    },
                  ),
                  SingleChildScrollView(
                    padding: const EdgeInsets.all(20),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        TextField(
                          controller: _nameCtrl,
                          decoration: const InputDecoration(
                            labelText: 'Page Display Name (e.g. बातें दिल की)',
                            border: OutlineInputBorder(),
                          ),
                        ),
                        const SizedBox(height: 12),
                        TextField(
                          controller: _handleCtrl,
                          decoration: const InputDecoration(
                            labelText: 'Instagram Handle (e.g. @baateindilkifc)',
                            border: OutlineInputBorder(),
                          ),
                        ),
                        const SizedBox(height: 12),
                        TextField(
                          controller: _bioCtrl,
                          maxLines: 2,
                          decoration: const InputDecoration(
                            labelText: 'Short Bio (IG Grid Preview)',
                            border: OutlineInputBorder(),
                          ),
                        ),
                        const SizedBox(height: 12),
                        DropdownButtonFormField<String>(
                          initialValue: _newTpl,
                          decoration: const InputDecoration(
                            labelText: 'Fixed Signature Design',
                            border: OutlineInputBorder(),
                          ),
                          items: kTemplates
                              .map((t) => DropdownMenuItem(value: t.id, child: Text('${t.name} (${t.hindiName})')))
                              .toList(),
                          onChanged: (v) => setState(() => _newTpl = v ?? 'torn_blush'),
                        ),
                        const SizedBox(height: 14),
                        Row(
                          children: [
                            for (final c in _colors)
                              Padding(
                                padding: const EdgeInsets.only(right: 10),
                                child: GestureDetector(
                                  onTap: () => setState(() => _newColor = c),
                                  child: Container(
                                    width: 30,
                                    height: 30,
                                    decoration: BoxDecoration(
                                      color: Color(c),
                                      shape: BoxShape.circle,
                                      border: Border.all(
                                        color: _newColor == c ? const Color(0xFF141210) : Colors.transparent,
                                        width: 3,
                                      ),
                                    ),
                                  ),
                                ),
                              ),
                          ],
                        ),
                        const SizedBox(height: 20),
                        FilledButton.icon(
                          onPressed: _addPage,
                          style: FilledButton.styleFrom(
                            backgroundColor: const Color(0xFF141210),
                            padding: const EdgeInsets.symmetric(vertical: 14),
                          ),
                          icon: const Icon(Icons.add_rounded),
                          label: const Text('Create & Switch Page'),
                        ),
                      ],
                    ),
                  ),
                  SingleChildScrollView(
                    padding: const EdgeInsets.all(20),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Container(
                          padding: const EdgeInsets.all(14),
                          decoration: BoxDecoration(
                            color: const Color(0xFFF6F2EC),
                            borderRadius: BorderRadius.circular(12),
                            border: Border.all(color: Colors.black12),
                          ),
                          child: const Text(
                            'Account Safety First: This app never asks for your Instagram password. Use One-Tap Native Share immediately for any account, or link Meta\'s official Graph API below for Business/Creator pages.',
                            style: TextStyle(fontSize: 12.5, height: 1.45),
                          ),
                        ),
                        const SizedBox(height: 14),
                        TextField(
                          controller: _igIdCtrl,
                          decoration: InputDecoration(
                            labelText: 'Instagram Business Account ID (${_active.handle})',
                            border: const OutlineInputBorder(),
                          ),
                        ),
                        const SizedBox(height: 12),
                        TextField(
                          controller: _igTokenCtrl,
                          obscureText: true,
                          decoration: const InputDecoration(
                            labelText: 'Meta Long-Lived Access Token',
                            border: OutlineInputBorder(),
                          ),
                        ),
                        if (_apiMsg.isNotEmpty) ...[
                          const SizedBox(height: 10),
                          Text(
                            _apiMsg,
                            style: TextStyle(
                              fontWeight: FontWeight.w600,
                              fontSize: 12.5,
                              color: _apiMsg.startsWith('Error')
                                  ? const Color(0xFFB23A3A)
                                  : const Color(0xFF1F7A53),
                            ),
                          ),
                        ],
                        const SizedBox(height: 16),
                        FilledButton.icon(
                          onPressed: _verifying ? null : _verifyMeta,
                          style: FilledButton.styleFrom(
                            backgroundColor: const Color(0xFF141210),
                            padding: const EdgeInsets.symmetric(vertical: 14),
                          ),
                          icon: const Icon(Icons.verified_user_rounded, size: 18),
                          label: Text(_verifying ? 'Verifying...' : 'Verify & Connect'),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

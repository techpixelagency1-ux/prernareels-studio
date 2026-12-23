import 'package:flutter/material.dart';
import '../models/studio_models.dart';
import '../services/storage_service.dart';

class AppLockSheet extends StatefulWidget {
  final LockSettings initial;
  final ValueChanged<LockSettings> onSave;
  final VoidCallback onLockNow;

  const AppLockSheet({
    super.key,
    required this.initial,
    required this.onSave,
    required this.onLockNow,
  });

  @override
  State<AppLockSheet> createState() => _AppLockSheetState();
}

class _AppLockSheetState extends State<AppLockSheet> {
  late bool _enabled;
  late bool _bio;
  late int _timeoutSec;
  final _pinCtrl = TextEditingController();
  final _confirmCtrl = TextEditingController();
  String _error = '';

  @override
  void initState() {
    super.initState();
    _enabled = widget.initial.enabled;
    _bio = widget.initial.biometricEnabled;
    _timeoutSec = widget.initial.timeoutSec;
  }

  @override
  void dispose() {
    _pinCtrl.dispose();
    _confirmCtrl.dispose();
    super.dispose();
  }

  void _submit() {
    var nextHash = widget.initial.pinHash;
    if (_enabled) {
      final hasOld = widget.initial.pinHash.isNotEmpty;
      if (!hasOld || _pinCtrl.text.isNotEmpty || _confirmCtrl.text.isNotEmpty) {
        if (!RegExp(r'^\d{4}$').hasMatch(_pinCtrl.text)) {
          setState(() => _error = 'Enter a valid 4-digit numeric PIN.');
          return;
        }
        if (_pinCtrl.text != _confirmCtrl.text) {
          setState(() => _error = 'Both PIN fields must match.');
          return;
        }
        nextHash = StorageService.hashPin(_pinCtrl.text);
      }
    }
    widget.onSave(
      widget.initial.copyWith(
        enabled: _enabled,
        biometricEnabled: _bio,
        pinHash: nextHash,
        timeoutSec: _timeoutSec,
      ),
    );
    Navigator.pop(context);
  }

  @override
  Widget build(BuildContext context) {
    final bottom = MediaQuery.of(context).viewInsets.bottom;
    return Padding(
      padding: EdgeInsets.fromLTRB(20, 12, 20, bottom + 20),
      child: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Center(
              child: Container(
                width: 40,
                height: 4,
                margin: const EdgeInsets.only(bottom: 16),
                decoration: BoxDecoration(
                  color: Colors.black12,
                  borderRadius: BorderRadius.circular(99),
                ),
              ),
            ),
            const Text(
              'Biometric App Lock',
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800),
            ),
            const SizedBox(height: 4),
            Text(
              'Protect your drafts & Instagram pages with Fingerprint, Face Unlock, or 4-digit PIN.',
              style: TextStyle(color: Colors.grey.shade600, fontSize: 13),
            ),
            const SizedBox(height: 16),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('Enable App Lock', style: TextStyle(fontWeight: FontWeight.w700)),
              subtitle: const Text('Lock studio on launch and resume'),
              value: _enabled,
              onChanged: (v) => setState(() => _enabled = v),
            ),
            if (_enabled) ...[
              SwitchListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Fingerprint / Face Unlock', style: TextStyle(fontWeight: FontWeight.w600)),
                subtitle: const Text('Uses native Android BiometricPrompt'),
                value: _bio,
                onChanged: (v) => setState(() => _bio = v),
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  Expanded(
                    child: TextField(
                      controller: _pinCtrl,
                      obscureText: true,
                      keyboardType: TextInputType.number,
                      maxLength: 4,
                      decoration: InputDecoration(
                        labelText: widget.initial.pinHash.isEmpty ? 'Set 4-Digit PIN' : 'New PIN (opt.)',
                        counterText: '',
                        border: const OutlineInputBorder(),
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: TextField(
                      controller: _confirmCtrl,
                      obscureText: true,
                      keyboardType: TextInputType.number,
                      maxLength: 4,
                      decoration: const InputDecoration(
                        labelText: 'Confirm PIN',
                        counterText: '',
                        border: OutlineInputBorder(),
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              DropdownButtonFormField<int>(
                initialValue: _timeoutSec,
                decoration: const InputDecoration(
                  labelText: 'Auto-lock when minimized',
                  border: OutlineInputBorder(),
                ),
                items: const [
                  DropdownMenuItem(value: 0, child: Text('Immediately')),
                  DropdownMenuItem(value: 60, child: Text('After 1 minute')),
                  DropdownMenuItem(value: 300, child: Text('After 5 minutes')),
                ],
                onChanged: (v) => setState(() => _timeoutSec = v ?? 0),
              ),
            ],
            if (_error.isNotEmpty) ...[
              const SizedBox(height: 10),
              Text(_error, style: const TextStyle(color: Color(0xFFB23A3A), fontWeight: FontWeight.w600)),
            ],
            const SizedBox(height: 18),
            Row(
              children: [
                if (widget.initial.enabled)
                  OutlinedButton.icon(
                    onPressed: () {
                      Navigator.pop(context);
                      widget.onLockNow();
                    },
                    icon: const Icon(Icons.lock_rounded, size: 17),
                    label: const Text('Lock Now'),
                  ),
                const Spacer(),
                FilledButton(
                  onPressed: _submit,
                  style: FilledButton.styleFrom(
                    backgroundColor: const Color(0xFF141210),
                    padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 13),
                  ),
                  child: const Text('Save Security'),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:local_auth/local_auth.dart';
import '../models/studio_models.dart';
import '../services/storage_service.dart';

class NativeLockScreen extends StatefulWidget {
  final LockSettings settings;
  final VoidCallback onUnlocked;

  const NativeLockScreen({
    super.key,
    required this.settings,
    required this.onUnlocked,
  });

  @override
  State<NativeLockScreen> createState() => _NativeLockScreenState();
}

class _NativeLockScreenState extends State<NativeLockScreen> with SingleTickerProviderStateMixin {
  final LocalAuthentication _auth = LocalAuthentication();
  String _pin = '';
  String _error = '';
  bool _bioBusy = false;
  late final AnimationController _shakeCtrl;

  @override
  void initState() {
    super.initState();
    _shakeCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 380),
    );
    if (widget.settings.biometricEnabled) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _triggerBiometric());
    }
  }

  @override
  void dispose() {
    _shakeCtrl.dispose();
    super.dispose();
  }

  Future<void> _triggerBiometric() async {
    if (_bioBusy) return;
    setState(() {
      _bioBusy = true;
      _error = '';
    });
    try {
      final canCheck = await _auth.canCheckBiometrics || await _auth.isDeviceSupported();
      if (!canCheck) {
        setState(() => _error = 'Biometric not set up on device. Enter PIN.');
        return;
      }
      final didAuth = await _auth.authenticate(
        localizedReason: 'Unlock PrernaReels Studio',
        biometricOnly: false,
        persistAcrossBackgrounding: true,
      );
      if (didAuth && mounted) {
        widget.onUnlocked();
      }
    } on PlatformException catch (e) {
      if (mounted) {
        setState(() => _error = e.message ?? 'Biometric cancelled. Enter PIN.');
      }
    } catch (_) {
      if (mounted) {
        setState(() => _error = 'Could not verify biometric. Enter PIN.');
      }
    } finally {
      if (mounted) setState(() => _bioBusy = false);
    }
  }

  void _onKey(String key) {
    HapticFeedback.lightImpact();
    if (key == 'del') {
      if (_pin.isNotEmpty) {
        setState(() {
          _pin = _pin.substring(0, _pin.length - 1);
          _error = '';
        });
      }
      return;
    }
    if (key == 'bio') {
      _triggerBiometric();
      return;
    }
    if (_pin.length >= 4) return;
    setState(() {
      _pin += key;
      _error = '';
    });
    if (_pin.length == 4) {
      final hashed = StorageService.hashPin(_pin);
      if (hashed == widget.settings.pinHash) {
        widget.onUnlocked();
      } else {
        HapticFeedback.heavyImpact();
        _shakeCtrl.forward(from: 0);
        setState(() => _error = 'Incorrect PIN. Try again.');
        Future.delayed(const Duration(milliseconds: 380), () {
          if (mounted) setState(() => _pin = '');
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    const obsidian = Color(0xFF12100E);
    const gold = Color(0xFFE4B653);

    return Scaffold(
      backgroundColor: obsidian,
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.symmetric(horizontal: 28, vertical: 20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  padding: const EdgeInsets.all(5),
                  decoration: const BoxDecoration(
                    shape: BoxShape.circle,
                    gradient: LinearGradient(
                      colors: [Color(0xFFF0CA72), Color(0xFF9E4738)],
                    ),
                    boxShadow: [
                      BoxShadow(color: Color(0x55E4B653), blurRadius: 32),
                    ],
                  ),
                  child: ClipOval(
                    child: Image.asset(
                      'assets/images/logo.png',
                      width: 84,
                      height: 84,
                      fit: BoxFit.cover,
                    ),
                  ),
                ),
                const SizedBox(height: 18),
                const Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Icon(Icons.shield_rounded, color: gold, size: 14),
                    SizedBox(width: 5),
                    Text(
                      'SECURED STUDIO',
                      style: TextStyle(
                        color: gold,
                        fontSize: 11,
                        fontWeight: FontWeight.w800,
                        letterSpacing: 2.0,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                const Text(
                  'PrernaReels Studio',
                  style: TextStyle(
                    color: Colors.white,
                    fontSize: 24,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  widget.settings.biometricEnabled
                      ? 'Use Fingerprint / Face Unlock or 4-digit PIN'
                      : 'Enter your 4-digit PIN to unlock',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color: Colors.white.withValues(alpha: 0.65),
                    fontSize: 13.5,
                  ),
                ),
                const SizedBox(height: 26),
                AnimatedBuilder(
                  animation: _shakeCtrl,
                  builder: (context, child) {
                    final dx = _shakeCtrl.isAnimating
                        ? 8 * ((_shakeCtrl.value * 4) % 2 - 1)
                        : 0.0;
                    return Transform.translate(offset: Offset(dx, 0), child: child);
                  },
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: List.generate(4, (i) {
                      final filled = i < _pin.length;
                      return Container(
                        width: 14,
                        height: 14,
                        margin: const EdgeInsets.symmetric(horizontal: 9),
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: filled ? gold : Colors.transparent,
                          border: Border.all(
                            color: filled ? gold : Colors.white.withValues(alpha: 0.35),
                            width: 2,
                          ),
                        ),
                      );
                    }),
                  ),
                ),
                const SizedBox(height: 12),
                SizedBox(
                  height: 20,
                  child: Text(
                    _error,
                    style: const TextStyle(
                      color: Color(0xFFF3887B),
                      fontSize: 12.5,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
                const SizedBox(height: 18),
                SizedBox(
                  width: 264,
                  child: GridView.count(
                    shrinkWrap: true,
                    physics: const NeverScrollableScrollPhysics(),
                    crossAxisCount: 3,
                    mainAxisSpacing: 14,
                    crossAxisSpacing: 14,
                    children: [
                      for (final k in ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'bio', '0', 'del'])
                        _buildKey(k, gold),
                    ],
                  ),
                ),
                if (widget.settings.biometricEnabled) ...[
                  const SizedBox(height: 22),
                  OutlinedButton.icon(
                    onPressed: _bioBusy ? null : _triggerBiometric,
                    style: OutlinedButton.styleFrom(
                      foregroundColor: gold,
                      side: BorderSide(color: gold.withValues(alpha: 0.45)),
                      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
                      shape: const StadiumBorder(),
                    ),
                    icon: const Icon(Icons.fingerprint_rounded, size: 20),
                    label: Text(_bioBusy ? 'Verifying...' : 'Unlock with Biometric'),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildKey(String key, Color gold) {
    final isAction = key == 'bio' || key == 'del';
    return Material(
      color: isAction ? Colors.transparent : Colors.white.withValues(alpha: 0.07),
      shape: CircleBorder(
        side: isAction
            ? BorderSide.none
            : BorderSide(color: Colors.white.withValues(alpha: 0.12)),
      ),
      child: InkWell(
        customBorder: const CircleBorder(),
        splashColor: gold.withValues(alpha: 0.25),
        onTap: (key == 'bio' && !widget.settings.biometricEnabled) ? null : () => _onKey(key),
        child: Center(
          child: key == 'bio'
              ? Icon(Icons.fingerprint_rounded, color: gold, size: 28)
              : key == 'del'
                  ? Icon(Icons.backspace_outlined, color: gold, size: 22)
                  : Text(
                      key,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 25,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
        ),
      ),
    );
  }
}

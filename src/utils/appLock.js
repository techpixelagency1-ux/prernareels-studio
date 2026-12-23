import { Capacitor } from '@capacitor/core';

const LOCK_KEY = 'prernareels_app_lock_v1';
const LAST_BG_KEY = 'prernareels_last_background_ts';

export const DEFAULT_LOCK_SETTINGS = {
  enabled: false,
  biometricEnabled: true,
  pinHash: '',
  timeoutSec: 0, // 0 = immediately, 60 = 1 min, 300 = 5 min
};

export function loadLockSettings() {
  try {
    const raw = localStorage.getItem(LOCK_KEY);
    if (!raw) return { ...DEFAULT_LOCK_SETTINGS };
    return { ...DEFAULT_LOCK_SETTINGS, ...JSON.parse(raw) };
  } catch {
    return { ...DEFAULT_LOCK_SETTINGS };
  }
}

export function saveLockSettings(settings) {
  try {
    localStorage.setItem(LOCK_KEY, JSON.stringify(settings));
  } catch {
    // Ignore storage errors
  }
}

export function markBackgroundTime() {
  try {
    localStorage.setItem(LAST_BG_KEY, String(Date.now()));
  } catch {
    // Ignore
  }
}

export function clearBackgroundTime() {
  try {
    localStorage.removeItem(LAST_BG_KEY);
  } catch {
    // Ignore
  }
}

export function shouldAutoLockAfterResume(settings) {
  if (!settings?.enabled) return false;
  try {
    const ts = Number(localStorage.getItem(LAST_BG_KEY) || 0);
    if (!ts) return false;
    const elapsedMs = Date.now() - ts;
    const minWaitMs = Math.max(3, Number(settings.timeoutSec || 0)) * 1000;
    return elapsedMs >= minWaitMs;
  } catch {
    return false;
  }
}

export async function hashPin(pin) {
  const clean = String(pin || '').trim();
  const encoder = new TextEncoder();
  const data = encoder.encode(`prernareels::${clean}::v3`);
  if (window.crypto?.subtle) {
    const digest = await window.crypto.subtle.digest('SHA-256', data);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  // Simple fallback hash if WebCrypto is unavailable in older webviews
  let hash = 0;
  for (let i = 0; i < clean.length; i++) {
    hash = (hash * 31 + clean.charCodeAt(i)) | 0;
  }
  return `fb-${Math.abs(hash)}`;
}

export async function checkBiometricAvailability() {
  if (Capacitor.isNativePlatform()) {
    try {
      const { NativeBiometric } = await import('@capgo/capacitor-native-biometric');
      const result = await NativeBiometric.isAvailable();
      return {
        available: Boolean(result?.isAvailable),
        biometryType: result?.biometryType || 'biometric',
        native: true,
      };
    } catch {
      return { available: false, native: true };
    }
  }
  // Web platform fallback check (no native Android BiometricPrompt in plain browser)
  return { available: false, native: false };
}

export async function promptBiometricUnlock(reason = 'Unlock PrernaReels Studio') {
  if (!Capacitor.isNativePlatform()) {
    return {
      success: false,
      error: 'Biometric prompt works inside the Android APK. Please use your 4-digit PIN here.',
    };
  }
  try {
    const { NativeBiometric } = await import('@capgo/capacitor-native-biometric');
    const avail = await NativeBiometric.isAvailable();
    if (!avail?.isAvailable) {
      return {
        success: false,
        error: 'No fingerprint or face unlock enrolled on this device. Use your PIN.',
      };
    }
    await NativeBiometric.verifyIdentity({
      reason,
      title: 'PrernaReels Studio',
      subtitle: 'Verify identity to open your creator studio',
      description: 'Use Fingerprint, Face Unlock, or device credential',
      negativeButtonText: 'Use PIN',
      useFallback: true,
      maxAttempts: 3,
    });
    return { success: true };
  } catch (err) {
    return {
      success: false,
      cancelled: true,
      error: err?.message || 'Biometric verification cancelled. Enter PIN.',
    };
  }
}

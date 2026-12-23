import { useEffect, useState } from 'react';
import { X, Fingerprint, Lock, ShieldCheck, CheckCircle2, AlertCircle } from 'lucide-react';
import { checkBiometricAvailability, hashPin } from '../utils/appLock';

export default function AppLockModal({
  isOpen,
  onClose,
  lockSettings,
  onSaveLockSettings,
  onLockNow,
  showToast,
}) {
  const [enabled, setEnabled] = useState(lockSettings.enabled);
  const [biometricEnabled, setBiometricEnabled] = useState(lockSettings.biometricEnabled);
  const [timeoutSec, setTimeoutSec] = useState(lockSettings.timeoutSec || 0);
  const [pin, setPin] = useState('');
  const [confirmPin, setConfirmPin] = useState('');
  const [error, setError] = useState('');
  const [bioInfo, setBioInfo] = useState({ available: false, native: false });

  useEffect(() => {
    if (!isOpen) return;
    setEnabled(lockSettings.enabled);
    setBiometricEnabled(lockSettings.biometricEnabled);
    setTimeoutSec(lockSettings.timeoutSec || 0);
    setPin('');
    setConfirmPin('');
    setError('');
    checkBiometricAvailability().then(setBioInfo);
  }, [isOpen, lockSettings]);

  if (!isOpen) return null;

  const hasExistingPin = Boolean(lockSettings.pinHash);

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');

    let nextPinHash = lockSettings.pinHash;
    if (enabled) {
      if (!hasExistingPin || pin.length > 0 || confirmPin.length > 0) {
        if (!/^\d{4}$/.test(pin)) {
          setError('Please enter a 4-digit numeric PIN (e.g. 1234).');
          return;
        }
        if (pin !== confirmPin) {
          setError('Both PIN fields must match.');
          return;
        }
        nextPinHash = await hashPin(pin);
      }
    }

    onSaveLockSettings({
      enabled,
      biometricEnabled,
      timeoutSec: Number(timeoutSec),
      pinHash: nextPinHash,
    });
    showToast(enabled ? 'Biometric App Lock enabled ✓' : 'App Lock disabled');
    onClose();
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="applock-title">
      <div className="modal-card">
        <div className="modal-header">
          <div>
            <p className="eyebrow">SECURITY &amp; PRIVACY</p>
            <h2 id="applock-title">App Lock &amp; Biometric</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close app lock settings">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSave} className="modal-body">
          <div className="lock-status-card">
            <div className="lock-status-left">
              <div className={`lock-icon-badge ${enabled ? 'is-on' : ''}`}>
                <ShieldCheck size={20} />
              </div>
              <div>
                <strong>{enabled ? 'App Lock is Active' : 'Protect Your Studio'}</strong>
                <p>
                  {bioInfo.native
                    ? bioInfo.available
                      ? 'Device Fingerprint / Face Unlock ready'
                      : 'No biometric enrolled — 4-digit PIN ready'
                    : 'PIN lock works here; Fingerprint/Face unlocks in Android APK'}
                </p>
              </div>
            </div>
            <label className="switch">
              <input
                type="checkbox"
                checked={enabled}
                onChange={(e) => setEnabled(e.target.checked)}
              />
              <span className="switch-slider" />
            </label>
          </div>

          {enabled && (
            <>
              <label className="toggle-card">
                <span className="inline-flex-center">
                  <Fingerprint size={18} />
                  <span>
                    <strong>Biometric Unlock (Fingerprint / Face)</strong>
                    <small>Auto-prompts on app open inside Android APK</small>
                  </span>
                </span>
                <input
                  type="checkbox"
                  checked={biometricEnabled}
                  onChange={(e) => setBiometricEnabled(e.target.checked)}
                />
              </label>

              <div className="field-row">
                <label className="field">
                  <span>{hasExistingPin ? 'New 4-Digit PIN (Optional)' : 'Set 4-Digit Backup PIN'}</span>
                  <input
                    type="password"
                    inputMode="numeric"
                    maxLength={4}
                    placeholder="••••"
                    value={pin}
                    onChange={(e) => setPin(e.target.value.replace(/\D/g, '').slice(0, 4))}
                  />
                </label>
                <label className="field">
                  <span>Confirm 4-Digit PIN</span>
                  <input
                    type="password"
                    inputMode="numeric"
                    maxLength={4}
                    placeholder="••••"
                    value={confirmPin}
                    onChange={(e) => setConfirmPin(e.target.value.replace(/\D/g, '').slice(0, 4))}
                  />
                </label>
              </div>

              <label className="field">
                <span>Auto-Lock When Minimized</span>
                <select value={timeoutSec} onChange={(e) => setTimeoutSec(Number(e.target.value))}>
                  <option value={0}>Immediately (every time app reopens)</option>
                  <option value={60}>After 1 minute</option>
                  <option value={300}>After 5 minutes</option>
                </select>
              </label>

              {hasExistingPin && (
                <div className="pin-set-note">
                  <CheckCircle2 size={14} /> Backup PIN is already saved (SHA-256 encrypted on device).
                </div>
              )}
            </>
          )}

          {error && (
            <div className="inline-error">
              <AlertCircle size={15} />
              <span>{error}</span>
            </div>
          )}

          <div className="modal-footer modal-footer-split">
            {lockSettings.enabled && (
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => {
                  onClose();
                  onLockNow();
                }}
              >
                <Lock size={14} /> Lock Now
              </button>
            )}
            <div className="inline-btns">
              <button type="button" className="btn btn-secondary" onClick={onClose}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary">
                Save Security
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
}

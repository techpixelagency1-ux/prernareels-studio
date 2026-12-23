import { useEffect, useState, useCallback } from 'react';
import { Fingerprint, Delete, ShieldCheck } from 'lucide-react';
import { hashPin, promptBiometricUnlock, checkBiometricAvailability } from '../utils/appLock';

const KEYPAD = ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'bio', '0', 'del'];

export default function LockScreen({ lockSettings, brandLogo, onUnlock }) {
  const [pin, setPin] = useState('');
  const [error, setError] = useState('');
  const [shake, setShake] = useState(false);
  const [bioAvailable, setBioAvailable] = useState(false);
  const [prompting, setPrompting] = useState(false);

  const triggerBiometric = useCallback(async () => {
    if (prompting || !lockSettings.biometricEnabled) return;
    setPrompting(true);
    setError('');
    const result = await promptBiometricUnlock('Unlock PrernaReels Studio');
    setPrompting(false);
    if (result.success) {
      onUnlock();
    } else if (result.error && !result.cancelled) {
      setError(result.error);
    }
  }, [prompting, lockSettings.biometricEnabled, onUnlock]);

  useEffect(() => {
    let mounted = true;
    checkBiometricAvailability().then((info) => {
      if (!mounted) return;
      setBioAvailable(info.available);
      if (info.available && lockSettings.biometricEnabled) {
        triggerBiometric();
      }
    });
    return () => {
      mounted = false;
    };
  }, [lockSettings.biometricEnabled, triggerBiometric]);

  const handleDigit = async (digit) => {
    if (digit === 'del') {
      setPin((prev) => prev.slice(0, -1));
      setError('');
      return;
    }
    if (digit === 'bio') {
      triggerBiometric();
      return;
    }
    if (pin.length >= 4) return;
    const next = pin + digit;
    setPin(next);
    setError('');

    if (next.length === 4) {
      const hashed = await hashPin(next);
      if (hashed === lockSettings.pinHash) {
        setPin('');
        onUnlock();
      } else {
        setShake(true);
        setError('Incorrect PIN. Try again.');
        setTimeout(() => {
          setShake(false);
          setPin('');
        }, 420);
      }
    }
  };

  return (
    <div className="lock-screen" role="dialog" aria-modal="true" aria-label="App locked">
      <div className="lock-ambient" aria-hidden="true" />
      <div className="lock-card">
        <div className="lock-logo-ring">
          <img src={brandLogo} alt="PrernaReels Logo" className="lock-logo-img" />
        </div>
        <p className="lock-eyebrow">
          <ShieldCheck size={13} /> SECURED STUDIO
        </p>
        <h1>PrernaReels Studio</h1>
        <p className="lock-sub">
          {lockSettings.biometricEnabled && bioAvailable
            ? 'Touch fingerprint sensor or enter your 4-digit PIN'
            : 'Enter your 4-digit PIN to unlock'}
        </p>

        <div className={`pin-dots ${shake ? 'is-shaking' : ''}`} aria-label={`${pin.length} of 4 digits entered`}>
          {[0, 1, 2, 3].map((i) => (
            <span key={i} className={`pin-dot ${i < pin.length ? 'is-filled' : ''}`} />
          ))}
        </div>

        <p className="lock-error" role="alert">
          {error || '\u00A0'}
        </p>

        <div className="pin-keypad">
          {KEYPAD.map((key) => {
            if (key === 'bio') {
              return (
                <button
                  key={key}
                  type="button"
                  className="keypad-btn keypad-action"
                  onClick={triggerBiometric}
                  disabled={!lockSettings.biometricEnabled}
                  aria-label="Unlock with fingerprint or face"
                  title="Biometric Unlock"
                >
                  <Fingerprint size={24} />
                </button>
              );
            }
            if (key === 'del') {
              return (
                <button
                  key={key}
                  type="button"
                  className="keypad-btn keypad-action"
                  onClick={() => handleDigit('del')}
                  aria-label="Backspace"
                >
                  <Delete size={21} />
                </button>
              );
            }
            return (
              <button
                key={key}
                type="button"
                className="keypad-btn"
                onClick={() => handleDigit(key)}
              >
                {key}
              </button>
            );
          })}
        </div>

        {lockSettings.biometricEnabled && (
          <button
            type="button"
            className="lock-bio-pill"
            onClick={triggerBiometric}
            disabled={prompting}
          >
            <Fingerprint size={17} />
            {prompting ? 'Verifying...' : bioAvailable ? 'Unlock with Biometric' : 'Biometric (Android APK)'}
          </button>
        )}
      </div>
    </div>
  );
}

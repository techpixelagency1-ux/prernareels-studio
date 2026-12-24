import { useState } from 'react';
import { X, Copy, Check, RotateCcw, KeyRound, ShieldCheck, RefreshCw } from 'lucide-react';
import { APP_VERSION, applyLiveUpdate } from '../version';

const IMPROVED_BIO = `हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️
दैनिक प्रेरणा • शायरी • जीवन की बातें
सेव करें, महसूस करें और आगे बढ़ें 💫`;

export default function SettingsModal({
  isOpen,
  onClose,
  brandSettings,
  onSaveBrand,
  usedCount,
  totalQuotes,
  onResetHistory,
  onCheckUpdate,
  checkingUpdate,
  updateInfo,
  onOpenAppLock,
  lockEnabled,
}) {
  const [draft, setDraft] = useState(brandSettings);
  const [copiedBio, setCopiedBio] = useState(false);

  if (!isOpen) return null;

  const handleSave = (e) => {
    e.preventDefault();
    onSaveBrand({
      ...draft,
      handle: draft.handle.trim()
        ? draft.handle.trim().startsWith('@')
          ? draft.handle.trim()
          : `@${draft.handle.trim()}`
        : '@mystudio',
      displayName: draft.displayName.trim() || 'My Studio',
    });
    onClose();
  };

  const copyBio = async () => {
    await navigator.clipboard?.writeText(IMPROVED_BIO);
    setCopiedBio(true);
    setTimeout(() => setCopiedBio(false), 1800);
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="settings-title">
      <div className="modal-card modal-wide">
        <div className="modal-header">
          <div>
            <p className="eyebrow">BRAND &amp; PREFERENCES</p>
            <h2 id="settings-title">Studio Settings</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close settings">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSave} className="modal-body">
          <div className="field-row">
            <label className="field">
              <span>Page Display Name (Top Label)</span>
              <input
                type="text"
                value={draft.displayName}
                onChange={(e) => setDraft({ ...draft, displayName: e.target.value })}
              />
            </label>
            <label className="field">
              <span>Instagram Handle (Watermark)</span>
              <input
                type="text"
                value={draft.handle}
                onChange={(e) => setDraft({ ...draft, handle: e.target.value })}
              />
            </label>
          </div>

          <div className="field-row">
            <label className="field">
              <span>Language / भाषा</span>
              <select
                value={draft.language || 'en'}
                onChange={(e) => setDraft({ ...draft, language: e.target.value })}
              >
                <option value="en">English</option>
                <option value="hi">Hindi (हिन्दी)</option>
              </select>
            </label>
            <label className="field">
              <span>Instagram Profile Link</span>
              <input
                type="url"
                placeholder="https://instagram.com/yourpage"
                value={draft.instagramLink || ''}
                onChange={(e) => setDraft({ ...draft, instagramLink: e.target.value })}
              />
            </label>
          </div>

          <label className="field">
            <span>Website / Bio Link</span>
            <input
              type="url"
              placeholder="https://yourwebsite.com"
              value={draft.websiteLink || ''}
              onChange={(e) => setDraft({ ...draft, websiteLink: e.target.value })}
            />
          </label>

          <label className="field">
            <span>Default Signature Line (Optional)</span>
            <input
              type="text"
              placeholder="Leave empty for clean card, or e.g. प्रेरणा रील्स"
              value={draft.defaultAuthor}
              onChange={(e) => setDraft({ ...draft, defaultAuthor: e.target.value })}
            />
          </label>

          <div className="toggle-grid">
            <label className="toggle-item">
              <input
                type="checkbox"
                checked={draft.showHeader}
                onChange={(e) => setDraft({ ...draft, showHeader: e.target.checked })}
              />
              <span>Show Top Header Name</span>
            </label>
            <label className="toggle-item">
              <input
                type="checkbox"
                checked={draft.showQuoteMark}
                onChange={(e) => setDraft({ ...draft, showQuoteMark: e.target.checked })}
              />
              <span>Show Quote Mark Ornament (“)</span>
            </label>
            <label className="toggle-item">
              <input
                type="checkbox"
                checked={draft.showWatermark}
                onChange={(e) => setDraft({ ...draft, showWatermark: e.target.checked })}
              />
              <span>Show @handle Watermark</span>
            </label>
          </div>

          <div className="info-box">
            <div className="info-box-head">
              <strong>Profile Growth Tip for @prernareels</strong>
              <button type="button" className="text-btn" onClick={copyBio}>
                {copiedBio ? <Check size={14} /> : <Copy size={14} />}
                {copiedBio ? 'Copied!' : 'Copy Bio'}
              </button>
            </div>
            <p className="info-note">
              Your current bio had <code>#sayari</code> (spelling typo) and 7 hashtags inside the bio. Replace with searchable Hindi lines and keep hashtags in captions instead:
            </p>
            <pre className="bio-preview">{IMPROVED_BIO}</pre>
          </div>

          <div className="info-box ai-box">
            <div className="info-box-head">
              <span className="inline-flex-center">
                <KeyRound size={15} /> Optional: Gemini API Key for Unlimited AI Quotes
              </span>
              <span className="muted-badge">Stored locally only</span>
            </div>
            <p className="info-note">
              The built-in library of {totalQuotes} original Hindi quotes works immediately with no key. Add your free Google AI Studio key only if you want fresh AI-generated Hindi quotes on demand.
            </p>
            <input
              type="password"
              placeholder="AIza... (optional)"
              value={draft.geminiApiKey || ''}
              onChange={(e) => setDraft({ ...draft, geminiApiKey: e.target.value })}
            />
          </div>

          <div className="history-bar">
            <div className="inline-flex-center">
              <ShieldCheck size={16} />
              <span>
                Quote freshness tracker: <strong>{usedCount}</strong> of {totalQuotes} curated quotes used
              </span>
            </div>
            <button type="button" className="btn btn-ghost btn-sm" onClick={onResetHistory}>
              <RotateCcw size={14} /> Reset Used History
            </button>
          </div>

          <div className="info-box">
            <div className="info-box-head">
              <span className="inline-flex-center">
                <ShieldCheck size={15} /> Security &amp; Biometric App Lock
              </span>
              <span className="muted-badge">{lockEnabled ? 'Active' : 'Off'}</span>
            </div>
            <p className="info-note">
              Lock your drafts, Instagram pages, and quotes using Fingerprint, Face Unlock, or a 4-digit PIN.
            </p>
            <div className="inline-btns">
              <button type="button" className="btn btn-secondary btn-sm" onClick={onOpenAppLock}>
                <ShieldCheck size={14} /> {lockEnabled ? 'Manage Biometric Lock' : 'Enable Biometric Lock'}
              </button>
            </div>
          </div>

          <div className="info-box">
            <div className="info-box-head">
              <span className="inline-flex-center">
                <RefreshCw size={15} className={checkingUpdate ? 'spin' : ''} />
                Live In-App Updates (No Reinstall Needed)
              </span>
              <span className="muted-badge">v{APP_VERSION}</span>
            </div>
            <p className="info-note">
              This app automatically fetches new designs, quotes, and features directly from Vercel without needing to reinstall the APK.
            </p>
            <div className="inline-btns">
              {updateInfo?.updateAvailable ? (
                <button type="button" className="btn btn-primary btn-sm" onClick={applyLiveUpdate}>
                  <RefreshCw size={14} /> Install Update v{updateInfo.latestVersion}
                </button>
              ) : (
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={onCheckUpdate}
                  disabled={checkingUpdate}
                >
                  <RefreshCw size={14} className={checkingUpdate ? 'spin' : ''} />
                  {checkingUpdate ? 'Checking...' : 'Check for Update'}
                </button>
              )}
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary">
              Save Brand Settings
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

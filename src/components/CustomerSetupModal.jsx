import { useState } from 'react';
import { Sparkles, Globe, Link as LinkIcon, ArrowRight } from 'lucide-react';

export default function CustomerSetupModal({ isOpen, account, onComplete }) {
  const [displayName, setDisplayName] = useState(account?.displayName === 'My Studio' ? '' : account?.displayName || '');
  const [handle, setHandle] = useState(account?.handle === '@mystudio' ? '' : account?.handle || '');
  const [language, setLanguage] = useState(account?.language || 'en');
  const [instagramLink, setInstagramLink] = useState(account?.instagramLink || '');
  const [websiteLink, setWebsiteLink] = useState(account?.websiteLink || '');

  if (!isOpen) return null;

  const handleSubmit = (e) => {
    e.preventDefault();
    const cleanHandle = handle.trim()
      ? handle.trim().startsWith('@')
        ? handle.trim()
        : `@${handle.trim()}`
      : '@mystudio';
    onComplete({
      displayName: displayName.trim() || 'My Studio',
      handle: cleanHandle,
      language,
      instagramLink: instagramLink.trim(),
      websiteLink: websiteLink.trim(),
      bio:
        language === 'hi'
          ? 'दैनिक विचार, शायरी और प्रेरणा ✨\nबनाएं • सेव करें • शेयर करें'
          : 'Daily quotes, thoughts & stories ✨\nCreate • Save • Share',
      onboardingDone: true,
    });
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="setup-wizard-title">
      <div className="modal-card" style={{ maxWidth: 480 }}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">WELCOME TO CREATOR STUDIO</p>
            <h2 id="setup-wizard-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Sparkles size={18} /> Set Up Your Own Studio
            </h2>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="modal-body">
          <p style={{ fontSize: 13, opacity: 0.78, marginTop: 0 }}>
            Personalize your own quote studio with your brand name, handle, links, and preferred language.
          </p>

          <label className="field">
            <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Globe size={14} /> Language / भाषा
            </span>
            <select value={language} onChange={(e) => setLanguage(e.target.value)}>
              <option value="en">English</option>
              <option value="hi">Hindi (हिन्दी)</option>
            </select>
          </label>

          <div className="field-row">
            <label className="field">
              <span>Your Brand / Page Name</span>
              <input
                type="text"
                placeholder="e.g. Daily Wisdom"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
              />
            </label>
            <label className="field">
              <span>Your Handle</span>
              <input
                type="text"
                placeholder="e.g. @dailywisdom"
                value={handle}
                onChange={(e) => setHandle(e.target.value)}
              />
            </label>
          </div>

          <label className="field">
            <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <LinkIcon size={14} /> Your Instagram Link (Optional)
            </span>
            <input
              type="url"
              placeholder="https://instagram.com/yourpage"
              value={instagramLink}
              onChange={(e) => setInstagramLink(e.target.value)}
            />
          </label>

          <label className="field">
            <span style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <LinkIcon size={14} /> Your Website / Bio Link (Optional)
            </span>
            <input
              type="url"
              placeholder="https://yourwebsite.com"
              value={websiteLink}
              onChange={(e) => setWebsiteLink(e.target.value)}
            />
          </label>

          <div className="modal-footer" style={{ marginTop: 14, display: 'flex', gap: 10 }}>
            <button
              type="button"
              className="btn-ghost"
              onClick={() =>
                onComplete({
                  displayName: account?.displayName || 'My Studio',
                  handle: account?.handle || '@mystudio',
                  language: language || 'en',
                  instagramLink: '',
                  websiteLink: '',
                  bio: account?.bio || 'Daily quotes, thoughts & stories ✨',
                  onboardingDone: true,
                })
              }
            >
              Skip for now
            </button>
            <button type="submit" className="btn-primary" style={{ flex: 1, justifyContent: 'center' }}>
              Start Creating <ArrowRight size={15} />
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

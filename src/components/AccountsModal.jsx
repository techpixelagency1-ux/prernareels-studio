import { useState } from 'react';
import {
  X,
  Plus,
  Check,
  ShieldCheck,
  Trash2,
  Link2,
  LogIn,
  RefreshCw,
  LogOut,
  CheckCircle2,
  AlertCircle,
} from 'lucide-react';
import { AVATAR_COLORS, getAvatarTheme } from '../utils/storage';
import { TEMPLATES } from '../data/templates';
import { verifyInstagramGraphConnection } from '../utils/instagramService';

export default function AccountsModal({
  isOpen,
  onClose,
  accounts,
  activeAccountId,
  onSwitchAccount,
  onAddAccount,
  onUpdateAccount,
  onDeleteAccount,
  showToast,
}) {
  const [tab, setTab] = useState('pages'); // 'pages' | 'add' | 'connect'
  const [newName, setNewName] = useState('');
  const [newHandle, setNewHandle] = useState('');
  const [newBio, setNewBio] = useState('सच्चे हिंदी अल्फ़ाज़ • दैनिक प्रेरणा ✍️');
  const [newColor, setNewColor] = useState('terracotta');
  const [newTemplate, setNewTemplate] = useState('torn_blush');

  const activeAccount = accounts.find((a) => a.id === activeAccountId) || accounts[0];
  const [igUserId, setIgUserId] = useState(activeAccount?.igUserId || '');
  const [igToken, setIgToken] = useState(activeAccount?.igAccessToken || '');
  const [verifying, setVerifying] = useState(false);
  const [connectError, setConnectError] = useState('');

  if (!isOpen) return null;

  const openConnectTab = (acc) => {
    onSwitchAccount(acc.id);
    setIgUserId(acc.igUserId || '');
    setIgToken(acc.igAccessToken || '');
    setConnectError('');
    setTab('connect');
  };

  const handleCreatePage = (e) => {
    e.preventDefault();
    const cleanedHandle = newHandle.trim();
    if (!cleanedHandle) return;
    const handle = cleanedHandle.startsWith('@') ? cleanedHandle : `@${cleanedHandle}`;
    onAddAccount({
      displayName: newName.trim() || handle.replace(/^@/, ''),
      handle,
      bio: newBio.trim(),
      avatarColor: newColor,
      lockedTemplateId: newTemplate,
      lockDesign: true,
      followersCount: 0,
      followingCount: 0,
      basePostCount: 0,
    });
    setNewName('');
    setNewHandle('');
    setTab('pages');
    showToast(`Added page ${handle}`);
  };

  const handleVerifyMeta = async (e) => {
    e.preventDefault();
    setConnectError('');
    setVerifying(true);
    try {
      const profile = await verifyInstagramGraphConnection(igUserId, igToken);
      onUpdateAccount(activeAccount.id, {
        igUserId: igUserId.trim(),
        igAccessToken: igToken.trim(),
        igConnectionStatus: 'connected',
        igConnectedUsername: profile.username || activeAccount.handle,
        handle: profile.username || activeAccount.handle,
        followersCount: profile.followersCount ?? activeAccount.followersCount,
        followingCount: profile.followingCount ?? activeAccount.followingCount,
        basePostCount: profile.mediaCount ?? activeAccount.basePostCount,
        igLastChecked: new Date().toISOString(),
      });
      showToast(`Connected ${profile.username || 'Instagram Business account'} ✓`);
    } catch (err) {
      setConnectError(err.message || 'Could not verify Instagram Business account.');
    } finally {
      setVerifying(false);
    }
  };

  const handleDisconnectMeta = () => {
    onUpdateAccount(activeAccount.id, {
      igUserId: '',
      igAccessToken: '',
      igConnectionStatus: 'manual',
      igConnectedUsername: '',
      igLastChecked: null,
    });
    setIgUserId('');
    setIgToken('');
    setConnectError('');
    showToast('Disconnected Meta Graph API (One-Tap Share still active)');
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="accounts-title">
      <div className="modal-card modal-wide">
        <div className="modal-header">
          <div>
            <p className="eyebrow">MULTI-PAGE INSTAGRAM MANAGER</p>
            <h2 id="accounts-title">Instagram Accounts &amp; Login</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close accounts modal">
            <X size={18} />
          </button>
        </div>

        <div className="modal-tabs">
          <button
            type="button"
            className={`modal-tab ${tab === 'pages' ? 'is-active' : ''}`}
            onClick={() => setTab('pages')}
          >
            My Pages ({accounts.length})
          </button>
          <button
            type="button"
            className={`modal-tab ${tab === 'add' ? 'is-active' : ''}`}
            onClick={() => setTab('add')}
          >
            <Plus size={14} /> Add Page
          </button>
          <button
            type="button"
            className={`modal-tab ${tab === 'connect' ? 'is-active' : ''}`}
            onClick={() => openConnectTab(activeAccount)}
          >
            <Link2 size={14} /> Official Login / API
          </button>
        </div>

        <div className="modal-body">
          {tab === 'pages' && (
            <div className="accounts-list">
              {accounts.map((acc) => {
                const isCurrent = acc.id === activeAccountId;
                const theme = getAvatarTheme(acc.avatarColor);
                const tpl = TEMPLATES.find((t) => t.id === acc.lockedTemplateId) || TEMPLATES[0];
                const initial = (acc.displayName || acc.handle || 'P').replace(/^@/, '').trim().slice(0, 1);

                return (
                  <div key={acc.id} className={`account-row ${isCurrent ? 'is-active' : ''}`}>
                    <div
                      className="account-avatar"
                      style={{ background: theme.bg, color: theme.fg }}
                    >
                      {initial}
                    </div>
                    <div className="account-info">
                      <div className="account-name-line">
                        <strong>{acc.displayName}</strong>
                        <span className="account-handle">{acc.handle}</span>
                        {acc.igConnectionStatus === 'connected' ? (
                          <span className="conn-badge is-connected">
                            <CheckCircle2 size={11} /> API Connected
                          </span>
                        ) : (
                          <span className="conn-badge">Share Mode</span>
                        )}
                      </div>
                      <p className="account-meta">
                        Locked Style: <strong>{tpl.name}</strong> • Separate batch, captions &amp; streak
                      </p>
                    </div>
                    <div className="account-actions">
                      {isCurrent ? (
                        <span className="active-pill">
                          <Check size={13} /> Active
                        </span>
                      ) : (
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => {
                            onSwitchAccount(acc.id);
                            showToast(`Switched to ${acc.handle}`);
                          }}
                        >
                          Switch
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-ghost btn-xs"
                        onClick={() => openConnectTab(acc)}
                        title="Connect official Instagram Graph API"
                      >
                        <LogIn size={14} /> Login
                      </button>
                      {accounts.length > 1 && (
                        <button
                          type="button"
                          className="icon-btn-xs danger"
                          onClick={() => onDeleteAccount(acc.id)}
                          aria-label={`Remove ${acc.handle}`}
                          title="Remove page"
                        >
                          <Trash2 size={14} />
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}

              <button
                type="button"
                className="add-page-dashed"
                onClick={() => setTab('add')}
              >
                <Plus size={16} /> Add Another Instagram Page (Separate Brand, Design &amp; Queue)
              </button>
            </div>
          )}

          {tab === 'add' && (
            <form onSubmit={handleCreatePage} className="accounts-form">
              <div className="field-row">
                <label className="field">
                  <span>Page Display Name</span>
                  <input
                    type="text"
                    required
                    placeholder="e.g. बातें दिल की"
                    value={newName}
                    onChange={(e) => setNewName(e.target.value)}
                  />
                </label>
                <label className="field">
                  <span>Instagram Handle</span>
                  <input
                    type="text"
                    required
                    placeholder="e.g. @baateindilkifc"
                    value={newHandle}
                    onChange={(e) => setNewHandle(e.target.value)}
                  />
                </label>
              </div>

              <label className="field">
                <span>Short Bio (used in IG Grid Preview)</span>
                <textarea
                  rows={2}
                  className="hindi-input"
                  value={newBio}
                  onChange={(e) => setNewBio(e.target.value)}
                />
              </label>

              <div className="field-row">
                <div className="field">
                  <span>Avatar Accent Color</span>
                  <div className="color-dot-row">
                    {AVATAR_COLORS.map((c) => (
                      <button
                        key={c.id}
                        type="button"
                        className={`color-dot ${newColor === c.id ? 'is-selected' : ''}`}
                        style={{ background: c.bg }}
                        onClick={() => setNewColor(c.id)}
                        aria-label={c.label}
                        title={c.label}
                      />
                    ))}
                  </div>
                </div>
                <label className="field">
                  <span>Fixed Signature Template</span>
                  <select value={newTemplate} onChange={(e) => setNewTemplate(e.target.value)}>
                    {TEMPLATES.map((t) => (
                      <option key={t.id} value={t.id}>
                        {t.name} ({t.hindiName})
                      </option>
                    ))}
                  </select>
                </label>
              </div>

              <div className="modal-footer">
                <button type="button" className="btn btn-secondary" onClick={() => setTab('pages')}>
                  Back
                </button>
                <button type="submit" className="btn btn-primary">
                  <Plus size={16} /> Create &amp; Switch Page
                </button>
              </div>
            </form>
          )}

          {tab === 'connect' && activeAccount && (
            <div className="connect-panel">
              <div className="info-box">
                <div className="info-box-head">
                  <span className="inline-flex-center">
                    <ShieldCheck size={16} /> Account Safety First (No Password Storage)
                  </span>
                </div>
                <p className="info-note">
                  To keep your Instagram account safe from bans and comply with Meta policy, this app <strong>never asks for your Instagram password</strong>.
                  Every page works immediately using <strong>One-Tap Native Share to Instagram</strong> (copies caption + sends HD image directly to Instagram app).
                  Optionally, Business/Creator pages can connect Meta&apos;s official <strong>Instagram Graph API</strong> below to verify live stats and publish via public image URLs.
                </p>
              </div>

              {activeAccount.igConnectionStatus === 'connected' ? (
                <div className="connected-summary">
                  <div>
                    <p className="eyebrow">CONNECTED VIA OFFICIAL META API</p>
                    <h3>{activeAccount.igConnectedUsername || activeAccount.handle}</h3>
                    <p className="account-meta">
                      {activeAccount.followersCount} followers • {activeAccount.basePostCount} posts
                    </p>
                  </div>
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={handleDisconnectMeta}
                  >
                    <LogOut size={14} /> Disconnect
                  </button>
                </div>
              ) : null}

              <form onSubmit={handleVerifyMeta} className="accounts-form">
                <label className="field">
                  <span>Instagram Business Account ID (for {activeAccount.handle})</span>
                  <input
                    type="text"
                    placeholder="e.g. 17841400000000000"
                    value={igUserId}
                    onChange={(e) => setIgUserId(e.target.value)}
                  />
                </label>

                <label className="field">
                  <span>Meta Long-Lived Page Access Token (Stored on device only)</span>
                  <input
                    type="password"
                    placeholder="EAAG..."
                    value={igToken}
                    onChange={(e) => setIgToken(e.target.value)}
                  />
                </label>

                {connectError && (
                  <div className="inline-error">
                    <AlertCircle size={15} />
                    <span>{connectError}</span>
                  </div>
                )}

                <div className="modal-footer">
                  <button type="button" className="btn btn-secondary" onClick={onClose}>
                    Done
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={verifying}>
                    <RefreshCw size={15} className={verifying ? 'spin' : ''} />
                    {verifying ? 'Verifying...' : 'Verify & Connect Page'}
                  </button>
                </div>
              </form>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

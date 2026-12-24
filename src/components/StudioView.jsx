import { useMemo, useState } from 'react';
import JSZip from 'jszip';
import {
  ArrowLeft,
  Lock,
  Unlock,
  Sparkles,
  Plus,
  Download,
  Copy,
  Check,
  Edit3,
  Trash2,
  Bookmark,
  CheckCircle2,
  RefreshCw,
  Settings,
  Grid,
  LayoutGrid,
  Archive,
  AlignLeft,
  AlignCenter,
  AlignRight,
  Wand2,
  X,
  Flame,
  Users,
  Share2,
  Send,
  ChevronDown,
  ShieldCheck,
  SlidersHorizontal,
  Shield,
  MessageCircle,
  Globe,
} from 'lucide-react';
import { TEMPLATES, FONTS, FORMATS } from '../data/templates';
import { CATEGORIES, optimizeHashtags } from '../data/quotes';
import { BRAND_LOGO_URL } from '../version';
import QuoteCanvas from './QuoteCanvas';
import { renderPostToBlob } from '../utils/canvasRenderer';
import { getAvatarTheme } from '../utils/storage';
import {
  copyTextUniversal,
  saveBlobUniversal,
  sharePostToInstagram,
} from '../utils/nativeShare';
import { publishToInstagramGraph } from '../utils/instagramService';

const COUNT_PRESETS = [1, 2, 4, 6, 10];

function isPrimaryPrerna(handle = '') {
  return handle.replace(/^@/, '').toLowerCase().includes('prernareels');
}

function getTagChips(rawTags = '') {
  return rawTags
    .split(/\s+/)
    .map((t) => t.trim())
    .filter((t) => t.startsWith('#'))
    .slice(0, 3);
}

export default function StudioView({
  accounts = [],
  activeAccount,
  brandSettings,
  isAdminMode = false,
  onSecretLogoTap,
  onOpenAdminPanel,
  onOpenInbox,
  unreadMessages = 0,
  onTranslatePost,
  onChangeFormat,
  onToggleLanguage,
  onUpdateBrand,
  onOpenAccounts,
  batch,
  library,
  streak,
  isGeneratingAi,
  onGenerateCurated,
  onGenerateAi,
  onUpdatePost,
  onDeletePost,
  onSwapQuote,
  onRegenerateCaption,
  onRegenerateHashtags,
  onTogglePosted,
  onSaveToLibrary,
  onRemoveFromLibrary,
  onApplyStyleToAll,
  onClearBatch,
  onOpenCustomModal,
  onOpenSettings,
  onOpenAppLock,
  onLockNow,
  lockEnabled,
  onCheckUpdate,
  checkingUpdate,
  onBackToLanding,
  showToast,
}) {
  const [activeTab, setActiveTab] = useState('batch'); // 'batch' | 'grid' | 'library'
  const [selectedPostId, setSelectedPostId] = useState(null);
  const [count, setCount] = useState(brandSettings.dailyCount || 4);
  const [category, setCategory] = useState(brandSettings.defaultCategory || 'all');
  const [showFilters, setShowFilters] = useState(false);
  const [copiedId, setCopiedId] = useState(null);
  const [sharingId, setSharingId] = useState(null);
  const [zipping, setZipping] = useState(false);
  const [libraryFilter, setLibraryFilter] = useState('all'); // 'all' | 'posted' | 'saved'
  const [publicImageUrl, setPublicImageUrl] = useState('');
  const [publishingApi, setPublishingApi] = useState(false);

  const allPostsMap = useMemo(() => {
    const map = new Map();
    [...library, ...batch].forEach((p) => map.set(p.id, p));
    return map;
  }, [batch, library]);

  const selectedPost = selectedPostId ? allPostsMap.get(selectedPostId) || null : null;
  const activeAvatar = getAvatarTheme(activeAccount?.avatarColor || brandSettings.avatarColor);
  const useOfficialLogo = isPrimaryPrerna(brandSettings.handle);
  const activeInitial = (brandSettings.displayName || brandSettings.handle || 'P')
    .replace(/^@/, '')
    .trim()
    .slice(0, 1);

  const postedCount = batch.filter((p) => p.status === 'posted').length;
  const progressPct = batch.length > 0 ? Math.round((postedCount / batch.length) * 100) : 0;

  const todayDisplay = useMemo(() => {
    try {
      return new Intl.DateTimeFormat('en-IN', {
        weekday: 'short',
        day: 'numeric',
        month: 'short',
        timeZone: 'Asia/Kolkata',
      }).format(new Date());
    } catch {
      return 'Today';
    }
  }, []);

  const handleCountChange = (val) => {
    const clamped = Math.max(1, Math.min(10, Number(val) || 1));
    setCount(clamped);
    onUpdateBrand({ ...brandSettings, dailyCount: clamped });
  };

  const handleCategoryChange = (val) => {
    setCategory(val);
    onUpdateBrand({ ...brandSettings, defaultCategory: val });
  };

  const handleTemplateSelect = (templateId) => {
    const nextBrand = { ...brandSettings, lockedTemplateId: templateId };
    onUpdateBrand(nextBrand);
    if (brandSettings.lockDesign && batch.length > 0) {
      onApplyStyleToAll(templateId);
    }
  };

  const handleToggleLock = () => {
    const nextLock = !brandSettings.lockDesign;
    onUpdateBrand({ ...brandSettings, lockDesign: nextLock });
    if (nextLock && batch.length > 0) {
      onApplyStyleToAll(brandSettings.lockedTemplateId);
      showToast('Fixed design locked across batch');
    } else {
      showToast('Variety mode enabled');
    }
  };

  const buildCaptionString = (post) =>
    [post.caption?.trim(), '', post.hashtags?.trim()].filter(Boolean).join('\n');

  const copyFullCaption = async (post) => {
    await copyTextUniversal(buildCaptionString(post));
    setCopiedId(post.id);
    showToast('Caption & hashtags copied');
    setTimeout(() => setCopiedId((prev) => (prev === post.id ? null : prev)), 1800);
  };

  const copyTagsOnly = async (post) => {
    await copyTextUniversal(post.hashtags || '');
    showToast('Hashtags copied');
  };

  const copyAllCaptions = async () => {
    if (batch.length === 0) return;
    const bundle = batch
      .map(
        (p, idx) =>
          `=== POST ${idx + 1} (${brandSettings.handle}${p.slotTime ? ` · ${p.slotTime}` : ''}) ===\nQUOTE:\n${p.text}\n\nCAPTION:\n${p.caption}\n\n${p.hashtags}`
      )
      .join('\n\n────────────────────────\n\n');
    await copyTextUniversal(bundle);
    showToast(`Copied all ${batch.length} captions`);
  };

  const downloadSinglePost = async (post, indexLabel = '') => {
    try {
      const blob = await renderPostToBlob(post, brandSettings);
      const dateStr = new Date().toISOString().slice(0, 10);
      const slug = (brandSettings.handle || 'prernareels').replace(/[^a-z0-9_-]/gi, '').toLowerCase() || 'post';
      const suffix = indexLabel ? `-${indexLabel}` : `-${String(post.id).slice(-4)}`;
      const res = await saveBlobUniversal(blob, `${slug}-${dateStr}${suffix}.png`);
      showToast(res.native ? 'Saved HD PNG to Documents' : 'HD PNG downloaded');
    } catch {
      showToast('Download failed — please try again');
    }
  };

  const shareSinglePost = async (post, indexLabel = '') => {
    setSharingId(post.id);
    try {
      const blob = await renderPostToBlob(post, brandSettings);
      const dateStr = new Date().toISOString().slice(0, 10);
      const slug = (brandSettings.handle || 'prernareels').replace(/[^a-z0-9_-]/gi, '').toLowerCase() || 'post';
      const suffix = indexLabel ? `-${indexLabel}` : `-${String(post.id).slice(-4)}`;
      const result = await sharePostToInstagram(
        blob,
        `${slug}-${dateStr}${suffix}.png`,
        buildCaptionString(post)
      );
      if (result.method === 'download-fallback') {
        showToast('Caption copied + PNG downloaded! Open Instagram');
      } else {
        showToast('Caption copied! Choose Instagram in Share Sheet');
      }
    } catch {
      showToast('Share cancelled');
    } finally {
      setSharingId(null);
    }
  };

  const handlePublishGraphApi = async (post) => {
    if (!publicImageUrl.trim()) {
      showToast('Paste a public HTTPS image URL first');
      return;
    }
    setPublishingApi(true);
    try {
      await publishToInstagramGraph({
        igUserId: activeAccount.igUserId,
        accessToken: activeAccount.igAccessToken,
        imageUrl: publicImageUrl.trim(),
        caption: buildCaptionString(post),
      });
      if (post.status !== 'posted') onTogglePosted(post.id);
      setPublicImageUrl('');
      showToast(`Published live to ${activeAccount.handle}!`);
    } catch (err) {
      showToast(err.message || 'Meta API publish failed');
    } finally {
      setPublishingApi(false);
    }
  };

  const downloadAllZip = async () => {
    if (batch.length === 0 || zipping) return;
    setZipping(true);
    try {
      const zip = new JSZip();
      const dateStr = new Date().toISOString().slice(0, 10);
      const slug = (brandSettings.handle || 'prernareels').replace(/[^a-z0-9_-]/gi, '').toLowerCase() || 'batch';
      const captionLines = [];

      for (let i = 0; i < batch.length; i++) {
        const post = batch[i];
        const blob = await renderPostToBlob(post, brandSettings);
        const num = String(i + 1).padStart(2, '0');
        zip.file(`post-${num}-${post.category || 'quote'}.png`, blob);
        captionLines.push(
          `POST ${num} (${brandSettings.handle} · ${post.slotTime || post.format || brandSettings.format})\n` +
            `QUOTE:\n${post.text}\n\n` +
            `CAPTION:\n${post.caption}\n\n` +
            `${post.hashtags}\n`
        );
      }

      zip.file('captions-and-hashtags.txt', captionLines.join('\n================================\n\n'));
      const zipBlob = await zip.generateAsync({ type: 'blob' });
      const res = await saveBlobUniversal(zipBlob, `${slug}-${dateStr}-batch-${batch.length}.zip`);
      showToast(
        res.native
          ? `ZIP saved (${batch.length} HD PNGs)`
          : `ZIP ready (${batch.length} HD PNGs + captions.txt)`
      );
    } catch {
      showToast('Could not create ZIP bundle');
    } finally {
      setZipping(false);
    }
  };

  const filteredLibrary = useMemo(() => {
    if (libraryFilter === 'posted') return library.filter((p) => p.status === 'posted');
    if (libraryFilter === 'saved') return library.filter((p) => p.status !== 'posted');
    return library;
  }, [library, libraryFilter]);

  const igPreviewPosts = useMemo(() => {
    const combined = [...batch];
    library.forEach((p) => {
      if (!combined.some((b) => b.id === p.id)) combined.push(p);
    });
    return combined.slice(0, 9);
  }, [batch, library]);

  const lockedTpl = TEMPLATES.find((t) => t.id === brandSettings.lockedTemplateId) || TEMPLATES[0];

  return (
    <div className="v3-studio-shell has-bottom-nav">
      {/* FLAGSHIP TOP HEADER WITH REAL PRERNAREELS LOGO */}
      <header className="v3-topbar">
        <div className="v3-topbar-left">
          <button
            type="button"
            className="v3-logo-home"
            onClick={() => {
              onSecretLogoTap?.();
            }}
            onDoubleClick={onBackToLanding}
            title={isAdminMode ? 'PrernaReels Studio (Double-click for Home)' : 'Creator Studio (Double-click for Home)'}
          >
            {isAdminMode ? (
              <img src={BRAND_LOGO_URL} alt="PrernaReels" className="v3-topbar-logo" />
            ) : (
              <span
                className="v3-topbar-logo v3-initial-avatar"
                style={{
                  background: activeAvatar.bg,
                  color: activeAvatar.fg,
                  display: 'grid',
                  placeItems: 'center',
                  borderRadius: 10,
                  fontWeight: 800,
                }}
              >
                {activeInitial}
              </span>
            )}
            <span className="v3-topbar-brand-text hide-mobile">
              <strong>{isAdminMode ? 'PrernaReels' : brandSettings.displayName || 'Creator'}</strong>
              <small>Studio</small>
            </span>
          </button>

          <span className="v3-topbar-divider hide-mobile" aria-hidden="true" />

          <button
            type="button"
            className="v3-page-pill"
            onClick={onOpenAccounts}
            title="Switch or manage Instagram pages"
          >
            {useOfficialLogo ? (
              <img src={BRAND_LOGO_URL} alt="" className="v3-page-pill-avatar" />
            ) : (
              <span
                className="v3-page-pill-avatar v3-initial-avatar"
                style={{ background: activeAvatar.bg, color: activeAvatar.fg }}
              >
                {activeInitial}
              </span>
            )}
            <span className="v3-page-pill-handle">{brandSettings.handle}</span>
            <ChevronDown size={14} className="v3-muted-icon" />
          </button>
        </div>

        <nav className="v3-segmented-nav hide-mobile" aria-label="Workspace tabs">
          <button
            type="button"
            className={`v3-seg-btn ${activeTab === 'batch' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('batch')}
          >
            <LayoutGrid size={14} /> Studio
            <span className="v3-seg-count">{batch.length}</span>
          </button>
          <button
            type="button"
            className={`v3-seg-btn ${activeTab === 'grid' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('grid')}
          >
            <Grid size={14} /> IG Grid
          </button>
          <button
            type="button"
            className={`v3-seg-btn ${activeTab === 'library' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('library')}
          >
            <Archive size={14} /> Library
            <span className="v3-seg-count">{library.length}</span>
          </button>
        </nav>

        <div className="v3-topbar-right">
          <div className="v3-streak" title="Daily posting streak">
            <Flame size={13} /> {streak.count || 0}d
          </div>

          <button
            type="button"
            className="v3-icon-action"
            onClick={() => {
              const nextLang = brandSettings.language === 'en' ? 'hi' : 'en';
              if (onToggleLanguage) onToggleLanguage(nextLang);
              else onUpdateBrand({ language: nextLang });
            }}
            title="Switch Language (English / Hindi)"
            aria-label="Switch Language"
            style={{ width: 'auto', padding: '0 8px', fontSize: 12, fontWeight: 700, gap: 4 }}
          >
            <Globe size={14} /> {brandSettings.language === 'en' ? 'EN' : 'हिं'}
          </button>

          <button
            type="button"
            className="v3-icon-action"
            onClick={onOpenInbox}
            title="Direct Messages / Inbox"
            aria-label="Inbox"
            style={{ position: 'relative' }}
          >
            <MessageCircle size={16} />
            {unreadMessages > 0 && (
              <span
                style={{
                  position: 'absolute',
                  top: 2,
                  right: 2,
                  background: '#b85d4d',
                  color: '#fff',
                  fontSize: 10,
                  fontWeight: 700,
                  borderRadius: 99,
                  minWidth: 15,
                  height: 15,
                  display: 'grid',
                  placeItems: 'center',
                  padding: '0 3px',
                }}
              >
                {unreadMessages}
              </span>
            )}
          </button>

          {isAdminMode && (
            <button
              type="button"
              className="v3-icon-action is-secured"
              onClick={onOpenAdminPanel}
              title="Owner Admin Panel"
              aria-label="Admin Panel"
            >
              <Shield size={16} />
            </button>
          )}

          <button
            type="button"
            className={`v3-icon-action ${lockEnabled ? 'is-secured' : ''}`}
            onClick={() => (lockEnabled ? onLockNow() : onOpenAppLock())}
            title={lockEnabled ? 'Lock App Now (Biometric/PIN)' : 'Enable Biometric App Lock'}
            aria-label={lockEnabled ? 'Lock App Now' : 'Set up Biometric App Lock'}
          >
            <ShieldCheck size={17} />
          </button>

          <button
            type="button"
            className="v3-icon-action"
            onClick={onCheckUpdate}
            disabled={checkingUpdate}
            title="Check for live in-app update"
            aria-label="Check for update"
          >
            <RefreshCw size={16} className={checkingUpdate ? 'spin' : ''} />
          </button>

          <button
            type="button"
            className="v3-icon-action"
            onClick={onOpenSettings}
            title="Settings & Bio"
            aria-label="Settings"
          >
            <Settings size={17} />
          </button>
        </div>
      </header>

      <main className="v3-studio-main">
        {/* STREAMLINED DAILY PLAN HERO STRIP */}
        <section className="v3-plan-bar" aria-label="Daily 4-post plan">
          <div className="v3-plan-left">
            <div className="v3-plan-title-row">
              <h1>Today&apos;s {batch.length || count}-Post Plan</h1>
              <span className="v3-date-chip">{todayDisplay}</span>
            </div>
            <div className="v3-progress-wrap">
              <div className="v3-progress-track">
                <div className="v3-progress-fill" style={{ width: `${progressPct}%` }} />
              </div>
              <span className="v3-progress-text">
                {postedCount} of {batch.length} posted · {lockedTpl.name} {brandSettings.lockDesign ? 'locked' : 'mixed'}
              </span>
            </div>
          </div>

          <div className="v3-plan-actions">
            <button
              type="button"
              className="v3-btn v3-btn-primary"
              onClick={() => onGenerateCurated(count, category)}
            >
              <Sparkles size={15} /> Regenerate {count}
            </button>
            {brandSettings.geminiApiKey && (
              <button
                type="button"
                className="v3-btn v3-btn-soft"
                disabled={isGeneratingAi}
                onClick={() => onGenerateAi(count, category)}
              >
                <Wand2 size={15} /> {isGeneratingAi ? 'Writing...' : 'AI Write'}
              </button>
            )}
            <button type="button" className="v3-btn v3-btn-surface" onClick={onOpenCustomModal}>
              <Plus size={15} /> Custom
            </button>
            <button
              type="button"
              className={`v3-btn v3-btn-surface ${showFilters ? 'is-active' : ''}`}
              onClick={() => setShowFilters((s) => !s)}
              aria-expanded={showFilters}
            >
              <SlidersHorizontal size={15} /> <span className="hide-mobile">Customize</span>
            </button>
          </div>
        </section>

        {/* SLEEK DESIGN RAIL (Always clean, one-line horizontal scroll on mobile) */}
        <section className="v3-design-rail" aria-label="Signature template lock bar">
          <button
            type="button"
            className={`v3-lock-chip ${brandSettings.lockDesign ? 'is-locked' : ''}`}
            onClick={handleToggleLock}
          >
            {brandSettings.lockDesign ? <Lock size={13} /> : <Unlock size={13} />}
            <span>{brandSettings.lockDesign ? 'Fixed Design' : 'Mixed'}</span>
          </button>

          <div className="v3-tpl-rail">
            {TEMPLATES.map((tpl) => {
              const selected = brandSettings.lockedTemplateId === tpl.id;
              return (
                <button
                  key={tpl.id}
                  type="button"
                  className={`v3-tpl-pill ${selected ? 'is-selected' : ''}`}
                  onClick={() => handleTemplateSelect(tpl.id)}
                  title={`${tpl.name} (${tpl.hindiName})`}
                >
                  <img src={tpl.image} alt={tpl.name} crossOrigin="anonymous" />
                  <span>{tpl.name.split(' ')[0]}</span>
                </button>
              );
            })}
          </div>

          {batch.length > 0 && activeTab === 'batch' && (
            <div className="v3-rail-exports hide-mobile">
              <button type="button" className="v3-mini-btn" onClick={copyAllCaptions}>
                <Copy size={13} /> Copy All
              </button>
              <button
                type="button"
                className="v3-mini-btn v3-mini-dark"
                disabled={zipping}
                onClick={downloadAllZip}
              >
                <Download size={13} /> {zipping ? 'Zipping...' : `ZIP (${batch.length})`}
              </button>
            </div>
          )}
        </section>

        {/* COLLAPSIBLE FILTERS DRAWER */}
        {showFilters && (
          <section className="v3-filter-panel">
            <div className="v3-filter-group">
              <span className="v3-filter-label">Posts / Day</span>
              <div className="v3-chip-row">
                {COUNT_PRESETS.map((num) => (
                  <button
                    key={num}
                    type="button"
                    className={`v3-chip ${count === num ? 'is-active' : ''}`}
                    onClick={() => handleCountChange(num)}
                  >
                    {num}
                  </button>
                ))}
              </div>
            </div>

            <div className="v3-filter-group">
              <span className="v3-filter-label">Mood / Category</span>
              <select value={category} onChange={(e) => handleCategoryChange(e.target.value)}>
                {CATEGORIES.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.label} — {c.hindi}
                  </option>
                ))}
              </select>
            </div>

            <div className="v3-filter-group">
              <span className="v3-filter-label">Format</span>
              <div className="v3-chip-row">
                {FORMATS.map((f) => (
                  <button
                    key={f.id}
                    type="button"
                    className={`v3-chip ${brandSettings.format === f.id ? 'is-active' : ''}`}
                    onClick={() => {
                      if (onChangeFormat) onChangeFormat(f.id);
                      else onUpdateBrand({ ...brandSettings, format: f.id });
                    }}
                  >
                    {f.ratio}
                  </button>
                ))}
              </div>
            </div>

            <div className="v3-filter-group v3-filter-end">
              <button type="button" className="v3-mini-btn" onClick={onOpenAppLock}>
                <ShieldCheck size={14} /> {lockEnabled ? 'Manage Lock' : 'Setup Biometric Lock'}
              </button>
              <button type="button" className="v3-mini-btn" onClick={onClearBatch}>
                Clear Batch
              </button>
            </div>
          </section>
        )}

        {/* TODAY'S BATCH TAB */}
        {activeTab === 'batch' && (
          <section className="v3-section">
            {batch.length === 0 ? (
              <div className="empty-state">
                <Sparkles size={32} strokeWidth={1.5} />
                <h3>Ready for {brandSettings.handle}</h3>
                <p>Generate 4 balanced daily posts timed for peak India Instagram reach.</p>
                <button
                  type="button"
                  className="v3-btn v3-btn-primary"
                  onClick={() => onGenerateCurated(count, category)}
                >
                  Generate {count} Fresh Posts
                </button>
              </div>
            ) : (
              <div className="v3-cards-grid">
                {batch.map((post, idx) => {
                  const tagChips = getTagChips(post.hashtags);
                  return (
                    <article
                      key={post.id}
                      className={`v3-post-card ${selectedPostId === post.id ? 'is-focused' : ''} ${
                        post.status === 'posted' ? 'is-posted' : ''
                      }`}
                    >
                      <div className="v3-card-media" onClick={() => setSelectedPostId(post.id)}>
                        <QuoteCanvas post={post} brandSettings={brandSettings} scale={0.4} />
                        <div className="v3-card-top-badges">
                          <span className="v3-glass-pill">
                            {post.slotTime ? `${post.slotTime}` : `#${String(idx + 1).padStart(2, '0')}`}
                          </span>
                          {post.status === 'posted' ? (
                            <span className="v3-glass-pill is-posted">
                              <CheckCircle2 size={12} /> Posted
                            </span>
                          ) : post.slotLabel ? (
                            <span className="v3-glass-pill is-slot">{post.slotLabel}</span>
                          ) : null}
                        </div>
                        <div className="v3-card-hover">
                          <span><Edit3 size={13} /> Edit Quote &amp; Caption</span>
                        </div>
                      </div>

                      <div className="v3-card-body">
                        <p className="v3-caption-text">{post.caption}</p>
                        {tagChips.length > 0 && (
                          <div className="v3-tag-chips">
                            {tagChips.map((t) => (
                              <span key={t} className="v3-tag-chip">{t}</span>
                            ))}
                          </div>
                        )}

                        <div className="v3-card-footer">
                          <div className="v3-footer-primary">
                            <button
                              type="button"
                              className="v3-card-btn"
                              onClick={() => setSelectedPostId(post.id)}
                            >
                              <Edit3 size={13} /> Edit
                            </button>
                            <button
                              type="button"
                              className="v3-card-btn"
                              onClick={() => copyFullCaption(post)}
                            >
                              {copiedId === post.id ? <Check size={13} /> : <Copy size={13} />}
                              {copiedId === post.id ? 'Done' : 'Copy'}
                            </button>
                            <button
                              type="button"
                              className="v3-card-btn is-share"
                              disabled={sharingId === post.id}
                              onClick={() => shareSinglePost(post, String(idx + 1).padStart(2, '0'))}
                            >
                              <Share2 size={13} /> {sharingId === post.id ? '...' : 'Share'}
                            </button>
                          </div>

                          <div className="v3-footer-icons">
                            <button
                              type="button"
                              className="v3-sq-icon"
                              onClick={() => onSwapQuote(post.id)}
                              title="Regenerate quote, caption & hashtags"
                              aria-label="Regenerate post"
                            >
                              <RefreshCw size={14} />
                            </button>
                            <button
                              type="button"
                              className={`v3-sq-icon ${post.status === 'posted' ? 'is-done' : ''}`}
                              onClick={() => onTogglePosted(post.id)}
                              title={post.status === 'posted' ? 'Mark Draft' : 'Mark Posted'}
                              aria-label={post.status === 'posted' ? 'Mark Draft' : 'Mark Posted'}
                            >
                              <CheckCircle2 size={15} />
                            </button>
                          </div>
                        </div>
                      </div>
                    </article>
                  );
                })}
              </div>
            )}
          </section>
        )}

        {/* IG GRID PREVIEW TAB */}
        {activeTab === 'grid' && (
          <section className="v3-section">
            <div className="ig-mockup">
              <div className="ig-profile-head">
                {useOfficialLogo ? (
                  <img src={BRAND_LOGO_URL} alt={brandSettings.displayName} className="ig-avatar-img" />
                ) : (
                  <div
                    className="ig-avatar"
                    style={{ background: activeAvatar.bg, color: activeAvatar.fg }}
                  >
                    {activeInitial}
                  </div>
                )}
                <div className="ig-info">
                  <div className="ig-username">{brandSettings.handle.replace(/^@/, '')}</div>
                  <div className="ig-stats">
                    <span>
                      <strong>
                        {(brandSettings.basePostCount || 0) +
                          library.filter((p) => p.status === 'posted').length}
                      </strong>{' '}
                      posts
                    </span>
                    <span>
                      <strong>{brandSettings.followersCount ?? 0}</strong> followers
                    </span>
                    <span>
                      <strong>{brandSettings.followingCount ?? 0}</strong> following
                    </span>
                  </div>
                  <div className="ig-display">{brandSettings.displayName}</div>
                  <p className="ig-bio">
                    {String(brandSettings.bio || '').split('\n').map((line, i) => (
                      <span key={i}>
                        {line}
                        <br />
                      </span>
                    ))}
                  </p>
                </div>
              </div>

              <div className="ig-grid-tabs">
                <span className="is-active">
                  <Grid size={16} /> POSTS
                </span>
              </div>

              <div className="ig-grid">
                {igPreviewPosts.map((post) => (
                  <button
                    key={post.id}
                    type="button"
                    className="ig-tile"
                    onClick={() => setSelectedPostId(post.id)}
                  >
                    <QuoteCanvas
                      post={{ ...post, format: '1:1' }}
                      brandSettings={{ ...brandSettings, format: '1:1' }}
                      scale={0.32}
                    />
                  </button>
                ))}
              </div>
            </div>
          </section>
        )}

        {/* LIBRARY TAB */}
        {activeTab === 'library' && (
          <section className="v3-section">
            <div className="v3-library-bar">
              <h2>{brandSettings.handle} Archive</h2>
              <div className="v3-chip-row">
                {['all', 'posted', 'saved'].map((f) => (
                  <button
                    key={f}
                    type="button"
                    className={`v3-chip ${libraryFilter === f ? 'is-active' : ''}`}
                    onClick={() => setLibraryFilter(f)}
                  >
                    {f === 'all' ? 'All' : f === 'posted' ? 'Posted ✓' : 'Saved'}
                  </button>
                ))}
              </div>
            </div>

            {filteredLibrary.length === 0 ? (
              <div className="empty-state">
                <Archive size={30} strokeWidth={1.5} />
                <h3>No archived posts yet</h3>
                <p>Save posts or mark them Posted to keep a clean archive for this Instagram page.</p>
              </div>
            ) : (
              <div className="v3-cards-grid">
                {filteredLibrary.map((post) => (
                  <article key={post.id} className="v3-post-card">
                    <div className="v3-card-media" onClick={() => setSelectedPostId(post.id)}>
                      <QuoteCanvas post={post} brandSettings={brandSettings} scale={0.36} />
                      <div className="v3-card-top-badges">
                        <span className={`v3-glass-pill ${post.status === 'posted' ? 'is-posted' : ''}`}>
                          {post.status === 'posted' ? 'Posted ✓' : 'Saved'}
                        </span>
                      </div>
                    </div>
                    <div className="v3-card-body">
                      <p className="v3-caption-text">{post.caption}</p>
                      <div className="v3-card-footer">
                        <div className="v3-footer-primary">
                          <button type="button" className="v3-card-btn" onClick={() => setSelectedPostId(post.id)}>
                            <Edit3 size={13} /> Edit
                          </button>
                          <button type="button" className="v3-card-btn is-share" onClick={() => shareSinglePost(post)}>
                            <Share2 size={13} /> Share
                          </button>
                        </div>
                        <div className="v3-footer-icons">
                          <button type="button" className="v3-sq-icon" onClick={() => downloadSinglePost(post)}>
                            <Download size={14} />
                          </button>
                          <button type="button" className="v3-sq-icon is-danger" onClick={() => onRemoveFromLibrary(post.id)}>
                            <Trash2 size={14} />
                          </button>
                        </div>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}
      </main>

      {/* FLOATING GLASS MOBILE BOTTOM DOCK */}
      <nav className="v3-mobile-dock" aria-label="Mobile navigation">
        <button
          type="button"
          className={`v3-dock-item ${activeTab === 'batch' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('batch')}
        >
          <LayoutGrid size={19} />
          <span>Create</span>
        </button>
        <button
          type="button"
          className={`v3-dock-item ${activeTab === 'grid' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('grid')}
        >
          <Grid size={19} />
          <span>Grid</span>
        </button>
        <button type="button" className="v3-dock-item" onClick={onOpenAccounts}>
          <Users size={19} />
          <span>Pages</span>
        </button>
        <button
          type="button"
          className={`v3-dock-item ${activeTab === 'library' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('library')}
        >
          <Archive size={19} />
          <span>Saved</span>
        </button>
        <button
          type="button"
          className={`v3-dock-item ${lockEnabled ? 'is-secured' : ''}`}
          onClick={() => (lockEnabled ? onLockNow() : onOpenAppLock())}
        >
          <ShieldCheck size={19} />
          <span>Lock</span>
        </button>
      </nav>

      {/* LIVE POST EDITOR DRAWER */}
      {selectedPost && (
        <div className="editor-backdrop" role="dialog" aria-modal="true" aria-label="Edit post">
          <aside className="editor-drawer">
            <div className="editor-header">
              <div>
                <p className="eyebrow">LIVE EDITOR · {brandSettings.handle}</p>
                <h3>Edit Quote, Design &amp; Caption</h3>
              </div>
              <button
                type="button"
                className="icon-btn"
                onClick={() => setSelectedPostId(null)}
                aria-label="Close editor"
              >
                <X size={18} />
              </button>
            </div>

            <div className="editor-body">
              <div className="editor-preview-pane">
                <div className="editor-canvas-frame">
                  <QuoteCanvas post={selectedPost} brandSettings={brandSettings} scale={0.58} />
                </div>

                <div className="editor-quick-bar">
                  <button
                    type="button"
                    className="v3-btn v3-btn-primary"
                    disabled={sharingId === selectedPost.id}
                    onClick={() => shareSinglePost(selectedPost)}
                  >
                    <Share2 size={15} />
                    {sharingId === selectedPost.id ? 'Preparing...' : 'Share to IG'}
                  </button>
                  <button
                    type="button"
                    className="v3-btn v3-btn-surface"
                    onClick={() => downloadSinglePost(selectedPost)}
                  >
                    <Download size={15} /> Save PNG
                  </button>
                </div>

                <div className="editor-quick-links">
                  <button type="button" className="text-btn" onClick={() => copyFullCaption(selectedPost)}>
                    {copiedId === selectedPost.id ? <Check size={14} /> : <Copy size={14} />}
                    {copiedId === selectedPost.id ? 'Copied!' : 'Copy Caption'}
                  </button>
                  <button type="button" className="text-btn" onClick={() => onTogglePosted(selectedPost.id)}>
                    <CheckCircle2 size={14} />
                    {selectedPost.status === 'posted' ? 'Posted ✓' : 'Mark Posted'}
                  </button>
                  <button type="button" className="text-btn" onClick={() => onSaveToLibrary(selectedPost)}>
                    <Bookmark size={14} /> Save
                  </button>
                  <button type="button" className="text-btn" onClick={() => onSwapQuote(selectedPost.id)}>
                    <RefreshCw size={14} /> Regenerate All
                  </button>
                  <button
                    type="button"
                    className="text-btn danger-text"
                    onClick={() => {
                      onDeletePost(selectedPost.id);
                      setSelectedPostId(null);
                    }}
                  >
                    <Trash2 size={14} /> Delete
                  </button>
                </div>
              </div>

              <div className="editor-controls-pane">
                <label className="field">
                  <span>Hindi Quote Text</span>
                  <textarea
                    rows={4}
                    className="hindi-input"
                    value={selectedPost.text}
                    onChange={(e) => onUpdatePost(selectedPost.id, { text: e.target.value })}
                  />
                </label>

                <div className="field-row">
                  <label className="field">
                    <span>Top Page Label</span>
                    <input
                      type="text"
                      value={selectedPost.topLabel ?? brandSettings.displayName}
                      onChange={(e) => onUpdatePost(selectedPost.id, { topLabel: e.target.value })}
                    />
                  </label>
                  <label className="field">
                    <span>Author / Signature</span>
                    <input
                      type="text"
                      placeholder="Optional"
                      value={selectedPost.author || ''}
                      onChange={(e) => onUpdatePost(selectedPost.id, { author: e.target.value })}
                    />
                  </label>
                </div>

                <div className="field">
                  <span>Signature Template (This Card)</span>
                  <div className="template-strip compact">
                    {TEMPLATES.map((tpl) => (
                      <button
                        key={tpl.id}
                        type="button"
                        className={`tpl-thumb ${
                          (selectedPost.templateId || brandSettings.lockedTemplateId) === tpl.id
                            ? 'is-selected'
                            : ''
                        }`}
                        onClick={() => onUpdatePost(selectedPost.id, { templateId: tpl.id })}
                      >
                        <img src={tpl.image} alt={tpl.name} />
                        <span>{tpl.name.split(' ')[0]}</span>
                      </button>
                    ))}
                  </div>
                </div>

                <div className="field-row">
                  <label className="field">
                    <span>Devanagari Font</span>
                    <select
                      value={selectedPost.fontId || brandSettings.fontId}
                      onChange={(e) => onUpdatePost(selectedPost.id, { fontId: e.target.value })}
                    >
                      {FONTS.map((f) => (
                        <option key={f.id} value={f.id}>{f.label}</option>
                      ))}
                    </select>
                  </label>

                  <div className="field">
                    <span>Text Align</span>
                    <div className="align-group">
                      {[
                        { id: 'left', icon: AlignLeft },
                        { id: 'center', icon: AlignCenter },
                        { id: 'right', icon: AlignRight },
                      ].map(({ id, icon: Icon }) => (
                        <button
                          key={id}
                          type="button"
                          className={`align-btn ${(selectedPost.align || 'center') === id ? 'is-active' : ''}`}
                          onClick={() => onUpdatePost(selectedPost.id, { align: id })}
                          aria-label={`Align ${id}`}
                        >
                          <Icon size={15} />
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                <div className="field-row">
                  <label className="field">
                    <span>Text Size ({Math.round((selectedPost.fontSizeScale ?? 1) * 100)}%)</span>
                    <input
                      type="range"
                      min="0.72"
                      max="1.32"
                      step="0.04"
                      value={selectedPost.fontSizeScale ?? brandSettings.fontSizeScale ?? 1}
                      onChange={(e) => onUpdatePost(selectedPost.id, { fontSizeScale: Number(e.target.value) })}
                    />
                  </label>
                  <label className="field">
                    <span>Brightness ({Math.round((selectedPost.tint ?? 0) * 100)}%)</span>
                    <input
                      type="range"
                      min="-0.25"
                      max="0.25"
                      step="0.03"
                      value={selectedPost.tint ?? 0}
                      onChange={(e) => onUpdatePost(selectedPost.id, { tint: Number(e.target.value) })}
                    />
                  </label>
                </div>

                <div className="toggle-row-inline">
                  <label className="toggle-item">
                    <input
                      type="checkbox"
                      checked={selectedPost.showHeader ?? brandSettings.showHeader}
                      onChange={(e) => onUpdatePost(selectedPost.id, { showHeader: e.target.checked })}
                    />
                    <span>Header</span>
                  </label>
                  <label className="toggle-item">
                    <input
                      type="checkbox"
                      checked={selectedPost.showQuoteMark ?? brandSettings.showQuoteMark}
                      onChange={(e) => onUpdatePost(selectedPost.id, { showQuoteMark: e.target.checked })}
                    />
                    <span>Quote “</span>
                  </label>
                  <label className="toggle-item">
                    <input
                      type="checkbox"
                      checked={selectedPost.showWatermark ?? brandSettings.showWatermark}
                      onChange={(e) => onUpdatePost(selectedPost.id, { showWatermark: e.target.checked })}
                    />
                    <span>@handle</span>
                  </label>
                  <label className="toggle-item">
                    <input
                      type="checkbox"
                      checked={selectedPost.showSignature ?? brandSettings.showSignature ?? true}
                      onChange={(e) => onUpdatePost(selectedPost.id, { showSignature: e.target.checked })}
                    />
                    <span>Pen Signature</span>
                  </label>
                </div>

                <hr className="editor-divider" />

                <div className="field">
                  <div className="field-label-bar">
                    <span>Instagram Caption</span>
                    <button
                      type="button"
                      className="text-btn"
                      onClick={() => onRegenerateCaption(selectedPost.id)}
                    >
                      <RefreshCw size={13} /> New Caption
                    </button>
                  </div>
                  <textarea
                    rows={4}
                    className="hindi-input"
                    value={selectedPost.caption || ''}
                    onChange={(e) => onUpdatePost(selectedPost.id, { caption: e.target.value })}
                  />
                </div>

                <div className="field">
                  <div className="field-label-bar">
                    <span>Hashtags</span>
                    <div className="inline-btns">
                      <button
                        type="button"
                        className="text-btn"
                        onClick={() => onRegenerateHashtags(selectedPost.id)}
                      >
                        <RefreshCw size={13} /> New Tags
                      </button>
                      <button
                        type="button"
                        className="text-btn"
                        onClick={() => {
                          const fixed = optimizeHashtags(selectedPost.hashtags, selectedPost.category);
                          onUpdatePost(selectedPost.id, { hashtags: fixed });
                          showToast('Hashtags optimized (#shayari fixed)');
                        }}
                      >
                        <Sparkles size={13} /> Optimize
                      </button>
                      <button type="button" className="text-btn" onClick={() => copyTagsOnly(selectedPost)}>
                        <Copy size={13} /> Copy
                      </button>
                    </div>
                  </div>
                  <textarea
                    rows={2}
                    value={selectedPost.hashtags || ''}
                    onChange={(e) => onUpdatePost(selectedPost.id, { hashtags: e.target.value })}
                  />
                </div>

                {activeAccount?.igConnectionStatus === 'connected' && (
                  <div className="info-box publish-box">
                    <div className="info-box-head">
                      <span className="inline-flex-center">
                        <Send size={14} /> Direct Publish via Meta Graph API
                      </span>
                    </div>
                    <input
                      type="text"
                      placeholder="https://... (hosted image URL required by Meta)"
                      value={publicImageUrl}
                      onChange={(e) => setPublicImageUrl(e.target.value)}
                    />
                    <button
                      type="button"
                      className="v3-btn v3-btn-primary"
                      disabled={publishingApi}
                      onClick={() => handlePublishGraphApi(selectedPost)}
                    >
                      <Send size={14} />
                      {publishingApi ? 'Publishing...' : `Publish to ${activeAccount.handle}`}
                    </button>
                  </div>
                )}
              </div>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
}

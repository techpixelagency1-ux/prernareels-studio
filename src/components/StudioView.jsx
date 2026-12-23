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
} from 'lucide-react';
import { TEMPLATES, FONTS, FORMATS } from '../data/templates';
import { CATEGORIES, optimizeHashtags } from '../data/quotes';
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

export default function StudioView({
  accounts = [],
  activeAccount,
  brandSettings,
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
  onCheckUpdate,
  checkingUpdate,
  onBackToLanding,
  showToast,
}) {
  const [activeTab, setActiveTab] = useState('batch'); // 'batch' | 'grid' | 'library'
  const [selectedPostId, setSelectedPostId] = useState(null);
  const [count, setCount] = useState(brandSettings.dailyCount || 4);
  const [category, setCategory] = useState(brandSettings.defaultCategory || 'all');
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
  const activeInitial = (brandSettings.displayName || brandSettings.handle || 'P')
    .replace(/^@/, '')
    .trim()
    .slice(0, 1);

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
      showToast('Fixed design locked across today’s batch');
    } else {
      showToast('Variety mode enabled for next batch');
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
          `=== POST ${idx + 1} (${brandSettings.handle}) ===\nQUOTE:\n${p.text}\n\nCAPTION:\n${p.caption}\n\n${p.hashtags}`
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
        showToast('Caption copied + PNG downloaded! Open Instagram to post');
      } else {
        showToast('Caption copied! Choose Instagram in Share Sheet');
      }
    } catch {
      showToast('Share cancelled or unavailable');
    } finally {
      setSharingId(null);
    }
  };

  const handlePublishGraphApi = async (post) => {
    if (!publicImageUrl.trim()) {
      showToast('Paste a public HTTPS image URL first (Meta API requirement)');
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
          `POST ${num} (${brandSettings.handle} • ${post.format || brandSettings.format})\n` +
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
          ? `ZIP saved to Documents (${batch.length} PNGs)`
          : `ZIP ready with ${batch.length} HD PNGs + captions.txt`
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
    <div className="studio-shell has-bottom-nav">
      <header className="studio-topbar">
        <div className="studio-topbar-left">
          <button
            type="button"
            className="btn btn-ghost btn-sm hide-mobile"
            onClick={onBackToLanding}
            title="Back to Landing Page"
          >
            <ArrowLeft size={16} /> Home
          </button>

          <button
            type="button"
            className="account-switcher-pill"
            onClick={onOpenAccounts}
            title="Switch or add Instagram pages"
          >
            <span
              className="switcher-avatar"
              style={{ background: activeAvatar.bg, color: activeAvatar.fg }}
            >
              {activeInitial}
            </span>
            <span className="switcher-text">
              <strong>{brandSettings.displayName}</strong>
              <small>
                {brandSettings.handle}
                {accounts.length > 1 ? ` · ${accounts.length} pages` : ''}
              </small>
            </span>
            <ChevronDown size={14} className="switcher-chevron" />
          </button>
        </div>

        <nav className="studio-tabs hide-mobile" aria-label="Studio workspace views">
          <button
            type="button"
            className={`studio-tab ${activeTab === 'batch' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('batch')}
          >
            <LayoutGrid size={15} />
            <span>Today&apos;s Batch</span>
            <span className="tab-count">{batch.length}</span>
          </button>
          <button
            type="button"
            className={`studio-tab ${activeTab === 'grid' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('grid')}
          >
            <Grid size={15} />
            <span>IG Grid Preview</span>
          </button>
          <button
            type="button"
            className={`studio-tab ${activeTab === 'library' ? 'is-active' : ''}`}
            onClick={() => setActiveTab('library')}
          >
            <Archive size={15} />
            <span>Library</span>
            <span className="tab-count">{library.length}</span>
          </button>
        </nav>

        <div className="studio-topbar-right">
          <div className="streak-pill" title="Daily posting streak">
            <Flame size={14} />
            <span>{streak.count || 0}d</span>
          </div>
          <button
            type="button"
            className="btn btn-secondary btn-sm hide-mobile"
            onClick={onOpenAccounts}
          >
            <Users size={15} /> Pages ({accounts.length})
          </button>
          <button
            type="button"
            className="btn btn-ghost btn-sm"
            onClick={onCheckUpdate}
            disabled={checkingUpdate}
            title="Check for live in-app update"
            aria-label="Check for update"
          >
            <RefreshCw size={15} className={checkingUpdate ? 'spin' : ''} />
          </button>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={onOpenSettings}
            aria-label="Brand settings"
          >
            <Settings size={15} /> <span className="hide-mobile">Settings</span>
          </button>
        </div>
      </header>

      <main className="studio-main">
        {/* Daily Generator & Fixed Design Control Strip */}
        <section className="control-panel" aria-label="Daily batch generator controls">
          <div className="control-row">
            <div className="control-group">
              <span className="control-label">Daily Posts Count</span>
              <div className="preset-row">
                {COUNT_PRESETS.map((num) => (
                  <button
                    key={num}
                    type="button"
                    className={`chip-btn ${count === num ? 'is-active' : ''}`}
                    onClick={() => handleCountChange(num)}
                  >
                    {num}
                  </button>
                ))}
                <span className="count-slider-wrap">
                  <input
                    type="range"
                    min="1"
                    max="10"
                    value={count}
                    onChange={(e) => handleCountChange(e.target.value)}
                    aria-label="Select post count from 1 to 10"
                  />
                  <strong>{count}</strong>
                </span>
              </div>
            </div>

            <div className="control-group">
              <span className="control-label">Mood / Category</span>
              <select
                value={category}
                onChange={(e) => handleCategoryChange(e.target.value)}
                aria-label="Quote category"
              >
                {CATEGORIES.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.label} — {c.hindi}
                  </option>
                ))}
              </select>
            </div>

            <div className="control-group">
              <span className="control-label">Canvas Size</span>
              <div className="preset-row">
                {FORMATS.map((f) => (
                  <button
                    key={f.id}
                    type="button"
                    className={`chip-btn ${brandSettings.format === f.id ? 'is-active' : ''}`}
                    onClick={() => onUpdateBrand({ ...brandSettings, format: f.id })}
                    title={`${f.label} (${f.width}x${f.height})`}
                  >
                    {f.ratio}
                  </button>
                ))}
              </div>
            </div>

            <div className="control-actions">
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => onGenerateCurated(count, category)}
              >
                <Sparkles size={16} /> Generate {count} {count === 1 ? 'Post' : 'Posts'}
              </button>
              {brandSettings.geminiApiKey ? (
                <button
                  type="button"
                  className="btn btn-accent-outline"
                  disabled={isGeneratingAi}
                  onClick={() => onGenerateAi(count, category)}
                >
                  <Wand2 size={15} /> {isGeneratingAi ? 'Writing...' : 'AI Write'}
                </button>
              ) : null}
              <button type="button" className="btn btn-secondary" onClick={onOpenCustomModal}>
                <Plus size={16} /> Custom
              </button>
            </div>
          </div>

          <div className="design-lock-row">
            <button
              type="button"
              className={`lock-toggle ${brandSettings.lockDesign ? 'is-locked' : ''}`}
              onClick={handleToggleLock}
            >
              {brandSettings.lockDesign ? <Lock size={14} /> : <Unlock size={14} />}
              <span>
                {brandSettings.lockDesign
                  ? `Fixed Design Locked: ${lockedTpl.name}`
                  : 'Design Unlocked (Mixed Styles)'}
              </span>
            </button>

            <div className="template-strip" role="radiogroup" aria-label="Signature template selector">
              {TEMPLATES.map((tpl) => {
                const selected = brandSettings.lockedTemplateId === tpl.id;
                return (
                  <button
                    key={tpl.id}
                    type="button"
                    role="radio"
                    aria-checked={selected}
                    className={`tpl-thumb ${selected ? 'is-selected' : ''}`}
                    onClick={() => handleTemplateSelect(tpl.id)}
                    title={`${tpl.name} (${tpl.hindiName})`}
                  >
                    <img src={tpl.image} alt={tpl.name} />
                    <span>{tpl.name.split(' ')[0]}</span>
                  </button>
                );
              })}
            </div>
          </div>
        </section>

        {/* TODAY'S BATCH TAB */}
        {activeTab === 'batch' && (
          <section className="workspace-section">
            <div className="batch-bar">
              <div>
                <h2>
                  Today&apos;s {batch.length || count}-Post Plan{' '}
                  <span className="muted-count">
                    ({batch.filter((p) => p.status === 'posted').length}/{batch.length} posted)
                  </span>
                </h2>
                <p className="batch-sub">
                  Auto-planned for <strong>{brandSettings.handle}</strong> peak India times. Tap <strong>↻</strong> on any card to regenerate quote + caption + hashtags.
                </p>
              </div>
              {batch.length > 0 && (
                <div className="batch-bar-actions">
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={() => onGenerateCurated(count, category)}
                    title="Regenerate whole daily batch with fresh quotes and captions"
                  >
                    <RefreshCw size={14} /> Regenerate All
                  </button>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={copyAllCaptions}>
                    <Copy size={14} /> Copy All
                  </button>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    disabled={zipping}
                    onClick={downloadAllZip}
                  >
                    <Download size={14} />
                    {zipping ? 'Creating ZIP...' : `ZIP (${batch.length})`}
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost btn-sm"
                    onClick={onClearBatch}
                    title="Clear current batch"
                  >
                    Clear
                  </button>
                </div>
              )}
            </div>

            {batch.length === 0 ? (
              <div className="empty-state">
                <Sparkles size={32} strokeWidth={1.5} />
                <h3>Ready for {brandSettings.handle}</h3>
                <p>Tap below to auto-create 4 balanced daily posts with peak India posting times, captions, and hashtags.</p>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => onGenerateCurated(count, category)}
                >
                  Generate {count} Fresh Posts
                </button>
              </div>
            ) : (
              <div className="posts-grid">
                {batch.map((post, idx) => (
                  <article
                    key={post.id}
                    className={`post-card ${selectedPostId === post.id ? 'is-focused' : ''} ${
                      post.status === 'posted' ? 'is-posted' : ''
                    }`}
                  >
                    <div className="post-card-media" onClick={() => setSelectedPostId(post.id)}>
                      <QuoteCanvas post={post} brandSettings={brandSettings} scale={0.38} />
                      <div className="post-card-badges">
                        <span className="index-badge">
                          #{String(idx + 1).padStart(2, '0')}
                          {post.slotTime ? ` · ${post.slotTime}` : ''}
                        </span>
                        {post.status === 'posted' ? (
                          <span className="status-badge posted">
                            <CheckCircle2 size={12} /> Posted
                          </span>
                        ) : post.slotLabel ? (
                          <span className="status-badge slot">{post.slotLabel}</span>
                        ) : null}
                      </div>
                      <div className="media-hover-cta">
                        <Edit3 size={14} /> Tap to Edit Card &amp; Caption
                      </div>
                    </div>

                    <div className="post-card-body">
                      <p className="post-caption-preview">{post.caption}</p>
                      <p className="post-tags-preview">{post.hashtags}</p>

                      <div className="post-card-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => setSelectedPostId(post.id)}
                        >
                          <Edit3 size={13} /> Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => copyFullCaption(post)}
                        >
                          {copiedId === post.id ? <Check size={13} /> : <Copy size={13} />}
                          {copiedId === post.id ? 'Copied' : 'Copy'}
                        </button>
                        <button
                          type="button"
                          className="btn btn-primary btn-xs"
                          disabled={sharingId === post.id}
                          onClick={() => shareSinglePost(post, String(idx + 1).padStart(2, '0'))}
                        >
                          <Share2 size={13} /> {sharingId === post.id ? '...' : 'Share'}
                        </button>
                        <button
                          type="button"
                          className="icon-btn-xs"
                          onClick={() => onSwapQuote(post.id)}
                          title="Regenerate quote, caption & hashtags"
                          aria-label="Regenerate this post"
                        >
                          <RefreshCw size={13} />
                        </button>
                        <button
                          type="button"
                          className={`icon-btn-xs ${post.status === 'posted' ? 'is-done' : ''}`}
                          onClick={() => onTogglePosted(post.id)}
                          title={post.status === 'posted' ? 'Mark as Draft' : 'Mark as Posted'}
                          aria-label={post.status === 'posted' ? 'Mark as Draft' : 'Mark as Posted'}
                        >
                          <CheckCircle2 size={15} />
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}

        {/* IG GRID PREVIEW TAB */}
        {activeTab === 'grid' && (
          <section className="workspace-section">
            <div className="batch-bar">
              <div>
                <h2>Instagram Grid Preview</h2>
                <p className="batch-sub">
                  Cohesive 3-column preview for <strong>{brandSettings.handle}</strong> ({brandSettings.displayName}).
                </p>
              </div>
              <div className="batch-bar-actions">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={onOpenAccounts}
                >
                  <Users size={14} /> Switch Page
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={handleToggleLock}
                >
                  {brandSettings.lockDesign ? <Lock size={14} /> : <Unlock size={14} />}
                  {brandSettings.lockDesign ? 'Locked' : 'Lock Style'}
                </button>
              </div>
            </div>

            <div className="ig-mockup">
              <div className="ig-profile-head">
                <div
                  className="ig-avatar"
                  style={{ background: activeAvatar.bg, color: activeAvatar.fg }}
                >
                  {activeInitial}
                </div>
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
                    title="Tap to edit this post"
                  >
                    <QuoteCanvas
                      post={{ ...post, format: '1:1' }}
                      brandSettings={{ ...brandSettings, format: '1:1' }}
                      scale={0.32}
                    />
                  </button>
                ))}
                {igPreviewPosts.length === 0 && (
                  <div className="ig-empty">Generate a batch to preview your Instagram feed.</div>
                )}
              </div>
            </div>
          </section>
        )}

        {/* SAVED & POSTED LIBRARY TAB */}
        {activeTab === 'library' && (
          <section className="workspace-section">
            <div className="batch-bar">
              <div>
                <h2>{brandSettings.handle} Archive</h2>
                <p className="batch-sub">Saved drafts and posted cards for this Instagram page.</p>
              </div>
              <div className="preset-row">
                {['all', 'posted', 'saved'].map((f) => (
                  <button
                    key={f}
                    type="button"
                    className={`chip-btn ${libraryFilter === f ? 'is-active' : ''}`}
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
                <p>Mark posts as Posted or tap Save inside the editor to keep them in this page&apos;s archive.</p>
              </div>
            ) : (
              <div className="posts-grid">
                {filteredLibrary.map((post) => (
                  <article key={post.id} className="post-card">
                    <div className="post-card-media" onClick={() => setSelectedPostId(post.id)}>
                      <QuoteCanvas post={post} brandSettings={brandSettings} scale={0.34} />
                      <div className="post-card-badges">
                        <span className={`status-badge ${post.status === 'posted' ? 'posted' : ''}`}>
                          {post.status === 'posted' ? 'Posted ✓' : 'Saved'}
                        </span>
                      </div>
                    </div>
                    <div className="post-card-body">
                      <p className="post-caption-preview">{post.caption}</p>
                      <div className="post-card-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => setSelectedPostId(post.id)}
                        >
                          <Edit3 size={13} /> Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-primary btn-xs"
                          onClick={() => shareSinglePost(post)}
                        >
                          <Share2 size={13} /> Share
                        </button>
                        <button
                          type="button"
                          className="icon-btn-xs"
                          onClick={() => downloadSinglePost(post)}
                          aria-label="Download PNG"
                        >
                          <Download size={14} />
                        </button>
                        <button
                          type="button"
                          className="icon-btn-xs danger"
                          onClick={() => onRemoveFromLibrary(post.id)}
                          aria-label="Remove from archive"
                        >
                          <Trash2 size={14} />
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </section>
        )}
      </main>

      {/* NATIVE MOBILE BOTTOM NAVIGATION */}
      <nav className="mobile-bottom-nav" aria-label="Mobile navigation">
        <button
          type="button"
          className={`mobile-nav-item ${activeTab === 'batch' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('batch')}
        >
          <LayoutGrid size={19} />
          <span>Create</span>
        </button>
        <button
          type="button"
          className={`mobile-nav-item ${activeTab === 'grid' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('grid')}
        >
          <Grid size={19} />
          <span>IG Grid</span>
        </button>
        <button type="button" className="mobile-nav-item" onClick={onOpenAccounts}>
          <Users size={19} />
          <span>Pages ({accounts.length})</span>
        </button>
        <button
          type="button"
          className={`mobile-nav-item ${activeTab === 'library' ? 'is-active' : ''}`}
          onClick={() => setActiveTab('library')}
        >
          <Archive size={19} />
          <span>Library</span>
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
                    className="btn btn-primary"
                    disabled={sharingId === selectedPost.id}
                    onClick={() => shareSinglePost(selectedPost)}
                  >
                    <Share2 size={15} />
                    {sharingId === selectedPost.id ? 'Preparing...' : 'Share to IG'}
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => downloadSinglePost(selectedPost)}
                  >
                    <Download size={15} /> Save PNG
                  </button>
                </div>

                <div className="editor-quick-links">
                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => copyFullCaption(selectedPost)}
                  >
                    {copiedId === selectedPost.id ? <Check size={14} /> : <Copy size={14} />}
                    {copiedId === selectedPost.id ? 'Copied!' : 'Copy Caption'}
                  </button>
                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => onTogglePosted(selectedPost.id)}
                  >
                    <CheckCircle2 size={14} />
                    {selectedPost.status === 'posted' ? 'Posted ✓' : 'Mark Posted'}
                  </button>
                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => onSaveToLibrary(selectedPost)}
                  >
                    <Bookmark size={14} /> Save
                  </button>
                  <button
                    type="button"
                    className="text-btn"
                    onClick={() => onSwapQuote(selectedPost.id)}
                  >
                    <RefreshCw size={14} /> Swap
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
                  <span>Hindi Quote Text (use Enter for poetic line breaks)</span>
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
                        <option key={f.id} value={f.id}>
                          {f.label}
                        </option>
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
                      onChange={(e) =>
                        onUpdatePost(selectedPost.id, { fontSizeScale: Number(e.target.value) })
                      }
                    />
                  </label>
                  <label className="field">
                    <span>Paper Brightness ({Math.round((selectedPost.tint ?? 0) * 100)}%)</span>
                    <input
                      type="range"
                      min="-0.25"
                      max="0.25"
                      step="0.03"
                      value={selectedPost.tint ?? 0}
                      onChange={(e) =>
                        onUpdatePost(selectedPost.id, { tint: Number(e.target.value) })
                      }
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
                </div>

                <hr className="editor-divider" />

                <div className="field">
                  <div className="field-label-bar">
                    <span>Instagram Caption (Ready to Edit)</span>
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
                      <button
                        type="button"
                        className="text-btn"
                        onClick={() => copyTagsOnly(selectedPost)}
                      >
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
                      className="btn btn-primary btn-sm"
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

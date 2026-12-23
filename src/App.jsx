import { useEffect, useState } from 'react';
import LandingView from './components/LandingView';
import StudioView from './components/StudioView';
import CustomQuoteModal from './components/CustomQuoteModal';
import SettingsModal from './components/SettingsModal';
import { CURATED_QUOTES } from './data/quotes';
import { TEMPLATES } from './data/templates';
import { generateQuotesWithGemini } from './utils/aiGenerator';
import {
  loadBrandSettings,
  saveBrandSettings,
  loadCurrentBatch,
  saveCurrentBatch,
  loadLibrary,
  saveLibrary,
  loadUsedIds,
  saveUsedIds,
  loadStreak,
  recordPostedStreak,
} from './utils/storage';

function shuffleArray(list) {
  const arr = [...list];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

function buildPostInstance(quote, brandSettings, index = 0) {
  const templateId = brandSettings.lockDesign
    ? brandSettings.lockedTemplateId
    : quote.suggestedTemplate || TEMPLATES[index % TEMPLATES.length].id;

  return {
    id: `${quote.id}-${Date.now()}-${index}`,
    quoteId: quote.id,
    category: quote.category,
    text: quote.text,
    caption: quote.caption,
    hashtags: quote.hashtags,
    author: brandSettings.defaultAuthor || '',
    templateId,
    fontId: brandSettings.fontId,
    format: brandSettings.format,
    align: 'center',
    fontSizeScale: brandSettings.fontSizeScale,
    tint: 0,
    status: 'draft',
    createdAt: new Date().toISOString(),
    source: quote.source || 'curated',
  };
}

export default function App() {
  const [view, setView] = useState(() => (window.location.hash === '#studio' ? 'studio' : 'landing'));
  const [brandSettings, setBrandSettings] = useState(() => loadBrandSettings());
  const [batch, setBatch] = useState(() => {
    const existing = loadCurrentBatch();
    if (existing.length > 0) return existing;
    const defaults = loadBrandSettings();
    return CURATED_QUOTES.slice(0, 3).map((q, idx) => buildPostInstance(q, defaults, idx));
  });
  const [library, setLibrary] = useState(() => loadLibrary());
  const [usedIds, setUsedIds] = useState(() => loadUsedIds());
  const [streak, setStreak] = useState(() => loadStreak());
  const [customModalOpen, setCustomModalOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [isGeneratingAi, setIsGeneratingAi] = useState(false);
  const [toast, setToast] = useState('');

  useEffect(() => {
    saveBrandSettings(brandSettings);
  }, [brandSettings]);

  useEffect(() => {
    saveCurrentBatch(batch);
  }, [batch]);

  useEffect(() => {
    saveLibrary(library);
  }, [library]);

  useEffect(() => {
    saveUsedIds(usedIds);
  }, [usedIds]);

  const showToast = (msg) => {
    setToast(msg);
    window.clearTimeout(window.__prernaToastTimer);
    window.__prernaToastTimer = window.setTimeout(() => setToast(''), 2600);
  };

  const openStudio = () => {
    setView('studio');
    window.location.hash = 'studio';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const backToLanding = () => {
    setView('landing');
    window.location.hash = '';
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSelectTemplateFromLanding = (templateId) => {
    const nextBrand = { ...brandSettings, lockedTemplateId: templateId, lockDesign: true };
    setBrandSettings(nextBrand);
    setBatch((prev) => prev.map((p) => ({ ...p, templateId })));
    openStudio();
    showToast('Fixed signature design applied');
  };

  const handleGenerateCurated = (count = 3, category = 'all') => {
    const pool =
      category === 'all'
        ? CURATED_QUOTES
        : CURATED_QUOTES.filter((q) => q.category === category);

    let fresh = pool.filter((q) => !usedIds.includes(q.id));
    let nextUsed = [...usedIds];

    if (fresh.length < count) {
      // Recycle cleanly once category pool is exhausted
      fresh = [...pool];
      nextUsed = nextUsed.filter((id) => !pool.some((p) => p.id === id));
    }

    const picked = shuffleArray(fresh).slice(0, count);
    const newPosts = picked.map((q, idx) => buildPostInstance(q, brandSettings, idx));

    picked.forEach((q) => {
      if (!nextUsed.includes(q.id)) nextUsed.push(q.id);
    });

    setUsedIds(nextUsed);
    setBatch(newPosts);
    showToast(`Generated ${newPosts.length} fresh ${newPosts.length === 1 ? 'post' : 'posts'} with captions`);
  };

  const handleGenerateAi = async (count = 3, category = 'all') => {
    setIsGeneratingAi(true);
    try {
      const generated = await generateQuotesWithGemini({
        apiKey: brandSettings.geminiApiKey,
        count,
        category,
        existingTexts: batch.map((p) => p.text),
      });
      const newPosts = generated.map((q, idx) => buildPostInstance(q, brandSettings, idx));
      setBatch(newPosts);
      showToast(`AI created ${newPosts.length} brand-new Hindi posts`);
    } catch (err) {
      showToast(err.message || 'AI generation failed');
    } finally {
      setIsGeneratingAi(false);
    }
  };

  const handleUpdatePost = (id, patch) => {
    setBatch((prev) => prev.map((p) => (p.id === id ? { ...p, ...patch } : p)));
    setLibrary((prev) => prev.map((p) => (p.id === id ? { ...p, ...patch } : p)));
  };

  const handleDeletePost = (id) => {
    setBatch((prev) => prev.filter((p) => p.id !== id));
    showToast('Post removed from batch');
  };

  const handleSwapQuote = (postId) => {
    const target = batch.find((p) => p.id === postId) || library.find((p) => p.id === postId);
    const cat = target?.category;
    const pool = CURATED_QUOTES.filter(
      (q) => (!cat || q.category === cat) && q.id !== target?.quoteId
    );
    const fallbackPool = CURATED_QUOTES.filter((q) => q.id !== target?.quoteId);
    const choices = pool.length > 0 ? pool : fallbackPool;
    const nextQuote = choices[Math.floor(Math.random() * choices.length)];
    if (!nextQuote) return;
    handleUpdatePost(postId, {
      quoteId: nextQuote.id,
      text: nextQuote.text,
      caption: nextQuote.caption,
      hashtags: nextQuote.hashtags,
      category: nextQuote.category,
    });
    showToast('Swapped with a fresh quote & caption');
  };

  const handleTogglePosted = (postId) => {
    const target = batch.find((p) => p.id === postId) || library.find((p) => p.id === postId);
    if (!target) return;
    const nextStatus = target.status === 'posted' ? 'draft' : 'posted';
    const updated = { ...target, status: nextStatus, postedAt: new Date().toISOString() };

    setBatch((prev) => prev.map((p) => (p.id === postId ? updated : p)));
    setLibrary((prev) => {
      const exists = prev.some((p) => p.id === postId);
      if (exists) return prev.map((p) => (p.id === postId ? updated : p));
      return [updated, ...prev];
    });

    if (nextStatus === 'posted') {
      const nextStreak = recordPostedStreak(streak);
      setStreak(nextStreak);
      showToast('Marked as Posted ✓ — streak updated!');
    } else {
      showToast('Moved back to Draft');
    }
  };

  const handleSaveToLibrary = (post) => {
    setLibrary((prev) => {
      const exists = prev.some((p) => p.id === post.id);
      if (exists) return prev.map((p) => (p.id === post.id ? post : p));
      return [post, ...prev];
    });
    showToast('Saved to Library');
  };

  const handleRemoveFromLibrary = (id) => {
    setLibrary((prev) => prev.filter((p) => p.id !== id));
    showToast('Removed from archive');
  };

  const handleAddCustomPost = (post) => {
    setBatch((prev) => [post, ...prev]);
    showToast('Custom quote added to today’s batch');
  };

  const handleApplyStyleToAll = (templateId) => {
    setBatch((prev) => prev.map((p) => ({ ...p, templateId })));
  };

  const handleResetHistory = () => {
    setUsedIds([]);
    showToast('Quote freshness history reset');
  };

  return (
    <>
      {view === 'landing' ? (
        <LandingView
          brandSettings={brandSettings}
          onOpenStudio={openStudio}
          onSelectTemplate={handleSelectTemplateFromLanding}
        />
      ) : (
        <StudioView
          brandSettings={brandSettings}
          onUpdateBrand={setBrandSettings}
          batch={batch}
          library={library}
          streak={streak}
          isGeneratingAi={isGeneratingAi}
          onGenerateCurated={handleGenerateCurated}
          onGenerateAi={handleGenerateAi}
          onUpdatePost={handleUpdatePost}
          onDeletePost={handleDeletePost}
          onSwapQuote={handleSwapQuote}
          onTogglePosted={handleTogglePosted}
          onSaveToLibrary={handleSaveToLibrary}
          onRemoveFromLibrary={handleRemoveFromLibrary}
          onApplyStyleToAll={handleApplyStyleToAll}
          onClearBatch={() => {
            setBatch([]);
            showToast('Current batch cleared');
          }}
          onOpenCustomModal={() => setCustomModalOpen(true)}
          onOpenSettings={() => setSettingsOpen(true)}
          onBackToLanding={backToLanding}
          showToast={showToast}
        />
      )}

      <CustomQuoteModal
        isOpen={customModalOpen}
        onClose={() => setCustomModalOpen(false)}
        onAdd={handleAddCustomPost}
        brandSettings={brandSettings}
      />

      <SettingsModal
        isOpen={settingsOpen}
        onClose={() => setSettingsOpen(false)}
        brandSettings={brandSettings}
        onSaveBrand={(next) => {
          setBrandSettings(next);
          showToast('Brand settings saved');
        }}
        usedCount={usedIds.length}
        totalQuotes={CURATED_QUOTES.length}
        onResetHistory={handleResetHistory}
      />

      {toast && (
        <div className="toast" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </>
  );
}

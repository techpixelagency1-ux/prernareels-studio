import { useEffect, useMemo, useState } from 'react';
import { StatusBar, Style } from '@capacitor/status-bar';
import LandingView from './components/LandingView';
import StudioView from './components/StudioView';
import CustomQuoteModal from './components/CustomQuoteModal';
import SettingsModal from './components/SettingsModal';
import AccountsModal from './components/AccountsModal';
import { CURATED_QUOTES } from './data/quotes';
import { TEMPLATES } from './data/templates';
import { generateQuotesWithGemini } from './utils/aiGenerator';
import { isNativeApp } from './utils/nativeShare';
import {
  createDefaultAccount,
  deleteAccountData,
  loadAccounts,
  saveAccounts,
  loadActiveAccountId,
  saveActiveAccountId,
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

function initBatchForAccount(account) {
  const existing = loadCurrentBatch(account.id);
  if (Array.isArray(existing) && existing.length > 0) return existing;
  return CURATED_QUOTES.slice(0, 3).map((q, idx) => buildPostInstance(q, account, idx));
}

export default function App() {
  const [accounts, setAccounts] = useState(() => loadAccounts());
  const [activeAccountId, setActiveAccountId] = useState(() => loadActiveAccountId(loadAccounts()));

  const activeAccount = useMemo(
    () => accounts.find((a) => a.id === activeAccountId) || accounts[0],
    [accounts, activeAccountId]
  );

  // Open directly into Studio on the native Android APK for instant productivity
  const [view, setView] = useState(() => {
    if (isNativeApp()) return 'studio';
    return window.location.hash === '#studio' ? 'studio' : 'landing';
  });

  const [batch, setBatch] = useState(() => initBatchForAccount(activeAccount));
  const [library, setLibrary] = useState(() => loadLibrary(activeAccount.id));
  const [usedIds, setUsedIds] = useState(() => loadUsedIds(activeAccount.id));
  const [streak, setStreak] = useState(() => loadStreak(activeAccount.id));
  const [customModalOpen, setCustomModalOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [accountsModalOpen, setAccountsModalOpen] = useState(false);
  const [isGeneratingAi, setIsGeneratingAi] = useState(false);
  const [toast, setToast] = useState('');

  useEffect(() => {
    if (isNativeApp()) {
      StatusBar.setStyle({ style: Style.Light }).catch(() => {});
      StatusBar.setBackgroundColor({ color: '#fcfaf7' }).catch(() => {});
    }
  }, []);

  useEffect(() => {
    saveAccounts(accounts);
  }, [accounts]);

  useEffect(() => {
    saveActiveAccountId(activeAccountId);
  }, [activeAccountId]);

  useEffect(() => {
    saveCurrentBatch(activeAccount.id, batch);
  }, [activeAccount.id, batch]);

  useEffect(() => {
    saveLibrary(activeAccount.id, library);
  }, [activeAccount.id, library]);

  useEffect(() => {
    saveUsedIds(activeAccount.id, usedIds);
  }, [activeAccount.id, usedIds]);

  const showToast = (msg) => {
    setToast(msg);
    window.clearTimeout(window.__prernaToastTimer);
    window.__prernaToastTimer = window.setTimeout(() => setToast(''), 2700);
  };

  const updateActiveAccount = (nextBrandOrPatch) => {
    setAccounts((prev) =>
      prev.map((acc) =>
        acc.id === activeAccount.id
          ? typeof nextBrandOrPatch === 'function'
            ? nextBrandOrPatch(acc)
            : { ...acc, ...nextBrandOrPatch }
          : acc
      )
    );
  };

  const handleUpdateAccountById = (accountId, patch) => {
    setAccounts((prev) =>
      prev.map((acc) => (acc.id === accountId ? { ...acc, ...patch } : acc))
    );
  };

  const handleSwitchAccount = (accountId) => {
    if (accountId === activeAccount.id) return;
    const nextAcc = accounts.find((a) => a.id === accountId);
    if (!nextAcc) return;
    setActiveAccountId(accountId);
    setBatch(initBatchForAccount(nextAcc));
    setLibrary(loadLibrary(accountId));
    setUsedIds(loadUsedIds(accountId));
    setStreak(loadStreak(accountId));
  };

  const handleAddAccount = (overrides) => {
    const newAcc = createDefaultAccount(overrides);
    setAccounts((prev) => [...prev, newAcc]);
    setActiveAccountId(newAcc.id);
    setBatch(CURATED_QUOTES.slice(0, 3).map((q, idx) => buildPostInstance(q, newAcc, idx)));
    setLibrary([]);
    setUsedIds([]);
    setStreak({ count: 0, lastDate: null, totalPosted: 0 });
  };

  const handleDeleteAccount = (accountId) => {
    if (accounts.length <= 1) return;
    const remaining = accounts.filter((a) => a.id !== accountId);
    deleteAccountData(accountId);
    setAccounts(remaining);
    if (activeAccountId === accountId) {
      const next = remaining[0];
      setActiveAccountId(next.id);
      setBatch(initBatchForAccount(next));
      setLibrary(loadLibrary(next.id));
      setUsedIds(loadUsedIds(next.id));
      setStreak(loadStreak(next.id));
    }
    showToast('Instagram page removed');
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
    updateActiveAccount({ lockedTemplateId: templateId, lockDesign: true });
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
      fresh = [...pool];
      nextUsed = nextUsed.filter((id) => !pool.some((p) => p.id === id));
    }

    const picked = shuffleArray(fresh).slice(0, count);
    const newPosts = picked.map((q, idx) => buildPostInstance(q, activeAccount, idx));

    picked.forEach((q) => {
      if (!nextUsed.includes(q.id)) nextUsed.push(q.id);
    });

    setUsedIds(nextUsed);
    setBatch(newPosts);
    showToast(`Generated ${newPosts.length} fresh ${newPosts.length === 1 ? 'post' : 'posts'} for ${activeAccount.handle}`);
  };

  const handleGenerateAi = async (count = 3, category = 'all') => {
    setIsGeneratingAi(true);
    try {
      const generated = await generateQuotesWithGemini({
        apiKey: activeAccount.geminiApiKey,
        count,
        category,
        existingTexts: batch.map((p) => p.text),
      });
      const newPosts = generated.map((q, idx) => buildPostInstance(q, activeAccount, idx));
      setBatch(newPosts);
      showToast(`AI created ${newPosts.length} fresh Hindi posts`);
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
      const nextStreak = recordPostedStreak(activeAccount.id, streak);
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
          brandSettings={activeAccount}
          onOpenStudio={openStudio}
          onSelectTemplate={handleSelectTemplateFromLanding}
        />
      ) : (
        <StudioView
          accounts={accounts}
          activeAccount={activeAccount}
          brandSettings={activeAccount}
          onUpdateBrand={updateActiveAccount}
          onOpenAccounts={() => setAccountsModalOpen(true)}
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

      <AccountsModal
        isOpen={accountsModalOpen}
        onClose={() => setAccountsModalOpen(false)}
        accounts={accounts}
        activeAccountId={activeAccount.id}
        onSwitchAccount={handleSwitchAccount}
        onAddAccount={handleAddAccount}
        onUpdateAccount={handleUpdateAccountById}
        onDeleteAccount={handleDeleteAccount}
        showToast={showToast}
      />

      <CustomQuoteModal
        isOpen={customModalOpen}
        onClose={() => setCustomModalOpen(false)}
        onAdd={handleAddCustomPost}
        brandSettings={activeAccount}
      />

      <SettingsModal
        isOpen={settingsOpen}
        onClose={() => setSettingsOpen(false)}
        brandSettings={activeAccount}
        onSaveBrand={(next) => {
          updateActiveAccount(next);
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

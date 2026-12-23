import { useEffect, useMemo, useState } from 'react';
import { StatusBar, Style } from '@capacitor/status-bar';
import { App as CapApp } from '@capacitor/app';
import LandingView from './components/LandingView';
import StudioView from './components/StudioView';
import CustomQuoteModal from './components/CustomQuoteModal';
import SettingsModal from './components/SettingsModal';
import AccountsModal from './components/AccountsModal';
import AppLockModal from './components/AppLockModal';
import LockScreen from './components/LockScreen';
import UpdateBanner from './components/UpdateBanner';
import {
  CURATED_QUOTES,
  DAILY_POST_SLOTS,
  generateCaptionVariant,
  rotateHashtags,
} from './data/quotes';
import { TEMPLATES } from './data/templates';
import { generateQuotesWithGemini } from './utils/aiGenerator';
import { isNativeApp } from './utils/nativeShare';
import { checkForAppUpdate, BRAND_LOGO_URL } from './version';
import {
  loadLockSettings,
  saveLockSettings,
  markBackgroundTime,
  clearBackgroundTime,
  shouldAutoLockAfterResume,
} from './utils/appLock';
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

function getTodayIST() {
  try {
    return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Kolkata' }).format(new Date());
  } catch {
    return new Date().toISOString().slice(0, 10);
  }
}

function shuffleArray(list) {
  const arr = [...list];
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

function pickBalancedDailyQuotes(count, category, usedIds) {
  let nextUsed = [...usedIds];
  const picked = [];
  const usedInBatch = new Set();

  for (let i = 0; i < count; i++) {
    const slotCat = category === 'all' && count === 4 ? DAILY_POST_SLOTS[i]?.category : category;
    const pool =
      !slotCat || slotCat === 'all'
        ? CURATED_QUOTES
        : CURATED_QUOTES.filter((q) => q.category === slotCat);
    let candidates = pool.filter((q) => !nextUsed.includes(q.id) && !usedInBatch.has(q.id));
    if (candidates.length === 0) {
      candidates = pool.filter((q) => !usedInBatch.has(q.id));
    }
    if (candidates.length === 0) {
      candidates = CURATED_QUOTES.filter((q) => !usedInBatch.has(q.id));
    }
    const choice =
      candidates[Math.floor(Math.random() * candidates.length)] ||
      CURATED_QUOTES[i % CURATED_QUOTES.length];
    picked.push(choice);
    usedInBatch.add(choice.id);
    if (!nextUsed.includes(choice.id)) nextUsed.push(choice.id);
  }

  return { picked, nextUsed };
}

function buildPostInstance(quote, brandSettings, index = 0, useSlots = true) {
  const templateId = brandSettings.lockDesign
    ? brandSettings.lockedTemplateId
    : quote.suggestedTemplate || TEMPLATES[index % TEMPLATES.length].id;

  const slot = useSlots ? DAILY_POST_SLOTS[index % DAILY_POST_SLOTS.length] : null;
  const brandTags = rotateHashtags(quote.category, brandSettings.handle, index);

  return {
    id: `${quote.id}-${Date.now()}-${index}`,
    quoteId: quote.id,
    category: quote.category,
    text: quote.text,
    caption:
      quote.caption ||
      generateCaptionVariant(quote.text, quote.category, index % 4, brandSettings.handle),
    captionStyleIdx: 0,
    hashtagSeed: index,
    hashtags: brandTags,
    author: brandSettings.defaultAuthor || '',
    templateId,
    fontId: brandSettings.fontId,
    format: brandSettings.format,
    align: 'center',
    fontSizeScale: brandSettings.fontSizeScale,
    tint: 0,
    status: 'draft',
    slotTime: slot ? slot.time : '',
    slotLabel: slot ? slot.label : '',
    createdAt: new Date().toISOString(),
    source: quote.source || 'curated',
  };
}

function buildInitialBatchForAccount(account, existingUsed = []) {
  const count = account.dailyCount || 4;
  const { picked, nextUsed } = pickBalancedDailyQuotes(
    count,
    account.defaultCategory || 'all',
    existingUsed
  );
  const posts = picked.map((q, idx) => buildPostInstance(q, account, idx, count === 4));
  return { posts, nextUsed };
}

export default function App() {
  const [accounts, setAccounts] = useState(() => loadAccounts());
  const [activeAccountId, setActiveAccountId] = useState(() => loadActiveAccountId(loadAccounts()));
  const [lockSettings, setLockSettings] = useState(() => loadLockSettings());
  const [isLocked, setIsLocked] = useState(() => loadLockSettings().enabled);

  const activeAccount = useMemo(
    () => accounts.find((a) => a.id === activeAccountId) || accounts[0],
    [accounts, activeAccountId]
  );

  const [view, setView] = useState(() => {
    if (isNativeApp()) return 'studio';
    return window.location.hash === '#studio' ? 'studio' : 'landing';
  });

  const [batch, setBatch] = useState(() => {
    const today = getTodayIST();
    const existing = loadCurrentBatch(activeAccount.id);
    if (
      Array.isArray(existing) &&
      existing.length > 0 &&
      activeAccount.lastAutoBatchDate === today
    ) {
      return existing;
    }
    const { posts } = buildInitialBatchForAccount(activeAccount, loadUsedIds(activeAccount.id));
    return posts;
  });

  const [library, setLibrary] = useState(() => loadLibrary(activeAccount.id));
  const [usedIds, setUsedIds] = useState(() => loadUsedIds(activeAccount.id));
  const [streak, setStreak] = useState(() => loadStreak(activeAccount.id));
  const [customModalOpen, setCustomModalOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [accountsModalOpen, setAccountsModalOpen] = useState(false);
  const [appLockModalOpen, setAppLockModalOpen] = useState(false);
  const [isGeneratingAi, setIsGeneratingAi] = useState(false);
  const [updateInfo, setUpdateInfo] = useState(null);
  const [checkingUpdate, setCheckingUpdate] = useState(false);
  const [toast, setToast] = useState('');

  useEffect(() => {
    const today = getTodayIST();
    if (activeAccount.lastAutoBatchDate !== today) {
      setAccounts((prev) =>
        prev.map((acc) =>
          acc.id === activeAccount.id ? { ...acc, lastAutoBatchDate: today } : acc
        )
      );
    }
  }, [activeAccount.id, activeAccount.lastAutoBatchDate]);

  useEffect(() => {
    if (isNativeApp()) {
      StatusBar.setStyle({ style: isLocked ? Style.Dark : Style.Light }).catch(() => {});
      StatusBar.setBackgroundColor({ color: isLocked ? '#141210' : '#fcfaf7' }).catch(() => {});
    }
  }, [isLocked]);

  // Native Android app background/resume auto-lock listener
  useEffect(() => {
    saveLockSettings(lockSettings);
    if (!lockSettings.enabled) return;

    let sub = null;
    if (isNativeApp()) {
      CapApp.addListener('appStateChange', ({ isActive }) => {
        if (isLocked) return;
        if (!isActive) {
          markBackgroundTime();
        } else {
          const shouldLock = shouldAutoLockAfterResume(lockSettings);
          clearBackgroundTime();
          if (shouldLock) setIsLocked(true);
        }
      }).then((handle) => {
        sub = handle;
      });
    }

    const onVis = () => {
      if (isLocked) return;
      if (document.visibilityState === 'hidden') {
        markBackgroundTime();
      } else {
        const shouldLock = shouldAutoLockAfterResume(lockSettings);
        clearBackgroundTime();
        if (shouldLock) setIsLocked(true);
      }
    };
    document.addEventListener('visibilitychange', onVis);

    return () => {
      if (sub) sub.remove();
      document.removeEventListener('visibilitychange', onVis);
    };
  }, [lockSettings, isLocked]);

  // Silent in-app update check on launch & resume
  useEffect(() => {
    let mounted = true;
    const runCheck = async () => {
      const result = await checkForAppUpdate();
      if (mounted && result.updateAvailable) {
        setUpdateInfo(result);
      }
    };
    runCheck();
    const onVisibility = () => {
      if (document.visibilityState === 'visible') runCheck();
    };
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      mounted = false;
      document.removeEventListener('visibilitychange', onVisibility);
    };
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
    window.__prernaToastTimer = window.setTimeout(() => setToast(''), 2800);
  };

  const handleManualUpdateCheck = async () => {
    setCheckingUpdate(true);
    const result = await checkForAppUpdate();
    setCheckingUpdate(false);
    if (result.offline) {
      showToast('Offline — connect to internet to check updates');
    } else if (result.updateAvailable) {
      setUpdateInfo(result);
      showToast(`New version v${result.latestVersion} ready!`);
    } else {
      showToast(`Latest version active (v${result.currentVersion})`);
    }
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
    const today = getTodayIST();
    const existingBatch = loadCurrentBatch(accountId);
    const nextUsedIds = loadUsedIds(accountId);

    setActiveAccountId(accountId);
    setLibrary(loadLibrary(accountId));
    setStreak(loadStreak(accountId));

    if (Array.isArray(existingBatch) && existingBatch.length > 0 && nextAcc.lastAutoBatchDate === today) {
      setBatch(existingBatch);
      setUsedIds(nextUsedIds);
    } else {
      const { posts, nextUsed } = buildInitialBatchForAccount(nextAcc, nextUsedIds);
      setBatch(posts);
      setUsedIds(nextUsed);
      handleUpdateAccountById(accountId, { lastAutoBatchDate: today });
    }
  };

  const handleAddAccount = (overrides) => {
    const today = getTodayIST();
    const newAcc = createDefaultAccount({ dailyCount: 4, lastAutoBatchDate: today, ...overrides });
    const { posts, nextUsed } = buildInitialBatchForAccount(newAcc, []);
    setAccounts((prev) => [...prev, newAcc]);
    setActiveAccountId(newAcc.id);
    setBatch(posts);
    setLibrary([]);
    setUsedIds(nextUsed);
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
      const existing = loadCurrentBatch(next.id);
      setBatch(existing.length > 0 ? existing : buildInitialBatchForAccount(next, []).posts);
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

  const handleGenerateCurated = (count = 4, category = 'all') => {
    const { picked, nextUsed } = pickBalancedDailyQuotes(count, category, usedIds);
    const shuffled = category === 'all' && count === 4 ? picked : shuffleArray(picked);
    const newPosts = shuffled.map((q, idx) => buildPostInstance(q, activeAccount, idx, count === 4));
    setUsedIds(nextUsed);
    setBatch(newPosts);
    updateActiveAccount({ lastAutoBatchDate: getTodayIST() });
    showToast(`Generated ${newPosts.length} fresh ${newPosts.length === 1 ? 'post' : 'posts'} with captions`);
  };

  const handleGenerateAi = async (count = 4, category = 'all') => {
    setIsGeneratingAi(true);
    try {
      const generated = await generateQuotesWithGemini({
        apiKey: activeAccount.geminiApiKey,
        count,
        category,
        existingTexts: batch.map((p) => p.text),
      });
      const newPosts = generated.map((q, idx) => buildPostInstance(q, activeAccount, idx, count === 4));
      setBatch(newPosts);
      updateActiveAccount({ lastAutoBatchDate: getTodayIST() });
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
    const nextSeed = (target?.hashtagSeed || 0) + 1;
    const styleIdx = ((target?.captionStyleIdx || 0) + 1) % 4;
    handleUpdatePost(postId, {
      quoteId: nextQuote.id,
      text: nextQuote.text,
      caption: generateCaptionVariant(nextQuote.text, nextQuote.category, styleIdx, activeAccount.handle),
      captionStyleIdx: styleIdx,
      hashtagSeed: nextSeed,
      hashtags: rotateHashtags(nextQuote.category, activeAccount.handle, nextSeed),
      category: nextQuote.category,
    });
    showToast('Regenerated quote, caption & hashtags ✓');
  };

  const handleRegenerateCaption = (postId) => {
    const target = batch.find((p) => p.id === postId) || library.find((p) => p.id === postId);
    if (!target) return;
    const nextIdx = ((target.captionStyleIdx || 0) + 1) % 4;
    const nextCaption = generateCaptionVariant(
      target.text,
      target.category || 'zindagi',
      nextIdx,
      activeAccount.handle
    );
    handleUpdatePost(postId, { caption: nextCaption, captionStyleIdx: nextIdx });
    showToast('New growth caption generated ✓');
  };

  const handleRegenerateHashtags = (postId) => {
    const target = batch.find((p) => p.id === postId) || library.find((p) => p.id === postId);
    if (!target) return;
    const nextSeed = (target.hashtagSeed || 0) + 1;
    const nextTags = rotateHashtags(target.category || 'zindagi', activeAccount.handle, nextSeed);
    handleUpdatePost(postId, { hashtags: nextTags, hashtagSeed: nextSeed });
    showToast('Fresh hashtags generated ✓');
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
    showToast('Custom quote added');
  };

  const handleApplyStyleToAll = (templateId) => {
    setBatch((prev) => prev.map((p) => ({ ...p, templateId })));
  };

  const handleResetHistory = () => {
    setUsedIds([]);
    showToast('Quote freshness history reset');
  };

  if (isLocked && lockSettings.enabled) {
    return (
      <LockScreen
        lockSettings={lockSettings}
        brandLogo={BRAND_LOGO_URL}
        onUnlock={() => {
          clearBackgroundTime();
          setIsLocked(false);
        }}
      />
    );
  }

  return (
    <>
      <UpdateBanner updateInfo={updateInfo} onDismiss={() => setUpdateInfo(null)} />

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
          onRegenerateCaption={handleRegenerateCaption}
          onRegenerateHashtags={handleRegenerateHashtags}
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
          onOpenAppLock={() => setAppLockModalOpen(true)}
          onLockNow={() => setIsLocked(true)}
          lockEnabled={lockSettings.enabled}
          onCheckUpdate={handleManualUpdateCheck}
          checkingUpdate={checkingUpdate}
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

      <AppLockModal
        isOpen={appLockModalOpen}
        onClose={() => setAppLockModalOpen(false)}
        lockSettings={lockSettings}
        onSaveLockSettings={(next) => {
          setLockSettings(next);
          if (!next.enabled) setIsLocked(false);
        }}
        onLockNow={() => setIsLocked(true)}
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
        onCheckUpdate={handleManualUpdateCheck}
        checkingUpdate={checkingUpdate}
        updateInfo={updateInfo}
        onOpenAppLock={() => {
          setSettingsOpen(false);
          setAppLockModalOpen(true);
        }}
        lockEnabled={lockSettings.enabled}
      />

      {toast && (
        <div className="toast" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </>
  );
}

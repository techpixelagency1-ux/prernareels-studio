const KEYS = {
  accounts: 'prernareels_accounts_v2',
  activeAccountId: 'prernareels_active_account_v2',
  legacyBrand: 'prernareels_brand_v1',
  legacyBatch: 'prernareels_batch_v1',
  legacyLibrary: 'prernareels_library_v1',
  legacyUsedIds: 'prernareels_used_ids_v1',
  legacyStreak: 'prernareels_streak_v1',
};

export const AVATAR_COLORS = [
  { id: 'gold', label: 'Warm Gold', bg: 'linear-gradient(135deg, #f3d26c, #dca236)', fg: '#1e1a17' },
  { id: 'terracotta', label: 'Terracotta', bg: 'linear-gradient(135deg, #b85d4d, #8c3a2b)', fg: '#fffdf9' },
  { id: 'espresso', label: 'Espresso', bg: 'linear-gradient(135deg, #3c322c, #1e1916)', fg: '#f6efe4' },
  { id: 'sage', label: 'Sage Green', bg: 'linear-gradient(135deg, #5c8a72, #365a48)', fg: '#fffdf9' },
  { id: 'rose', label: 'Dusty Rose', bg: 'linear-gradient(135deg, #c98f8d, #9b6463)', fg: '#fffdf9' },
];

export const DEFAULT_BRAND_SETTINGS = {
  displayName: 'My Studio',
  handle: '@mystudio',
  bio: 'Daily quotes, thoughts & stories ✨\nCreate • Save • Share',
  avatarColor: 'gold',
  followersCount: 0,
  followingCount: 0,
  basePostCount: 0,
  lockDesign: true,
  lockedTemplateId: 'torn_blush',
  fontId: 'tiro',
  format: '1:1',
  showHeader: true,
  showQuoteMark: true,
  showWatermark: true,
  showSignature: true,
  fontSizeScale: 1,
  defaultAuthor: '',
  geminiApiKey: '',
  dailyCount: 4,
  defaultCategory: 'all',
  lastAutoBatchDate: '',
  language: 'en', // 'en' | 'hi'
  onboardingDone: false,
  instagramLink: '',
  websiteLink: '',
  youtubeLink: '',
  isAdminAccount: false,
  // Optional official Meta Instagram Graph API fields (Business/Creator account linked to FB Page)
  igUserId: '',
  igAccessToken: '',
  igConnectionStatus: 'manual', // 'manual' | 'connected'
  igConnectedUsername: '',
  igLastChecked: null,
};

export const ADMIN_PRERNA_SETTINGS = {
  ...DEFAULT_BRAND_SETTINGS,
  id: 'prernareels-main',
  displayName: 'प्रेरणा रील्स',
  handle: '@prernareels',
  bio: 'हर एहसास, हर सफ़र के लिए सच्चे हिंदी अल्फ़ाज़ ✍️\nदैनिक प्रेरणा • शायरी • जीवन की बातें',
  followersCount: 44,
  followingCount: 1,
  basePostCount: 50,
  language: 'hi',
  onboardingDone: true,
  instagramLink: 'https://instagram.com/prernareels',
  isAdminAccount: true,
};

function safeRead(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

function safeWrite(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors gracefully
  }
}

function accountKey(accountId, slice) {
  return `prernareels_acc_${accountId}_${slice}_v2`;
}

export function createDefaultAccount(overrides = {}) {
  const id = overrides.id || `acc-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
  return {
    id,
    createdAt: new Date().toISOString(),
    ...DEFAULT_BRAND_SETTINGS,
    ...overrides,
  };
}

function isPrernaAccount(acc) {
  if (!acc) return false;
  return Boolean(acc.isAdminAccount) || acc.id === 'prernareels-main';
}

export function loadAccounts(isAdminMode = false) {
  const raw = safeRead(KEYS.accounts, null);
  let all = Array.isArray(raw) ? raw.map((a) => ({ ...DEFAULT_BRAND_SETTINGS, ...a })) : [];

  // Ensure Admin PrernaReels account exists in storage (migrating legacy v1 if present)
  if (isAdminMode && !all.some((a) => isPrernaAccount(a))) {
    const legacyBrand = safeRead(KEYS.legacyBrand, null);
    const primary = createDefaultAccount({
      ...ADMIN_PRERNA_SETTINGS,
      ...(legacyBrand || {}),
      id: 'prernareels-main',
      isAdminAccount: true,
      onboardingDone: true,
    });
    all = [primary, ...all];
    safeWrite(KEYS.accounts, all);

    const legacyBatch = safeRead(KEYS.legacyBatch, null);
    const legacyLibrary = safeRead(KEYS.legacyLibrary, null);
    const legacyUsedIds = safeRead(KEYS.legacyUsedIds, null);
    const legacyStreak = safeRead(KEYS.legacyStreak, null);

    if (Array.isArray(legacyBatch) && legacyBatch.length > 0) {
      safeWrite(accountKey(primary.id, 'batch'), legacyBatch);
    }
    if (Array.isArray(legacyLibrary) && legacyLibrary.length > 0) {
      safeWrite(accountKey(primary.id, 'library'), legacyLibrary);
    }
    if (Array.isArray(legacyUsedIds) && legacyUsedIds.length > 0) {
      safeWrite(accountKey(primary.id, 'usedIds'), legacyUsedIds);
    }
    if (legacyStreak) {
      safeWrite(accountKey(primary.id, 'streak'), legacyStreak);
    }
  }

  if (isAdminMode) {
    return all;
  }

  // Customer mode: NEVER expose PrernaReels / admin account
  const customerAccounts = all.filter((a) => !isPrernaAccount(a));
  if (customerAccounts.length > 0) {
    return customerAccounts;
  }

  const freshCustomer = createDefaultAccount({
    id: 'customer-main',
    ...DEFAULT_BRAND_SETTINGS,
    onboardingDone: false,
    isAdminAccount: false,
  });
  safeWrite(KEYS.accounts, [...all, freshCustomer]);
  safeWrite(KEYS.activeAccountId, freshCustomer.id);
  return [freshCustomer];
}

export function saveAccounts(accounts, isAdminMode = false) {
  if (isAdminMode) {
    safeWrite(KEYS.accounts, accounts);
    return;
  }
  // Preserve hidden admin accounts in storage while updating customer accounts
  const existing = safeRead(KEYS.accounts, []);
  const hiddenAdmin = Array.isArray(existing) ? existing.filter((a) => isPrernaAccount(a)) : [];
  safeWrite(KEYS.accounts, [...hiddenAdmin, ...accounts]);
}

export function loadActiveAccountId(accounts = [], isAdminMode = false) {
  if (isAdminMode) {
    const prerna = accounts.find((a) => isPrernaAccount(a));
    if (prerna) return prerna.id;
  }
  const saved = safeRead(KEYS.activeAccountId, null);
  if (saved && accounts.some((a) => a.id === saved)) return saved;
  return accounts[0]?.id || (isAdminMode ? 'prernareels-main' : 'customer-main');
}

export function saveActiveAccountId(id) {
  safeWrite(KEYS.activeAccountId, id);
}

export function loadCurrentBatch(accountId = 'prernareels-main') {
  return safeRead(accountKey(accountId, 'batch'), []);
}

export function saveCurrentBatch(accountId, batch) {
  safeWrite(accountKey(accountId, 'batch'), batch);
}

export function loadLibrary(accountId = 'prernareels-main') {
  return safeRead(accountKey(accountId, 'library'), []);
}

export function saveLibrary(accountId, library) {
  safeWrite(accountKey(accountId, 'library'), library);
}

export function loadUsedIds(accountId = 'prernareels-main') {
  return safeRead(accountKey(accountId, 'usedIds'), []);
}

export function saveUsedIds(accountId, ids) {
  safeWrite(accountKey(accountId, 'usedIds'), ids);
}

export function loadStreak(accountId = 'prernareels-main') {
  return safeRead(accountKey(accountId, 'streak'), { count: 0, lastDate: null, totalPosted: 0 });
}

export function recordPostedStreak(accountId, current) {
  const today = new Date().toISOString().slice(0, 10);
  if (current.lastDate === today) {
    const next = { ...current, totalPosted: (current.totalPosted || 0) + 1 };
    safeWrite(accountKey(accountId, 'streak'), next);
    return next;
  }
  const yesterday = new Date(Date.now() - 86400000).toISOString().slice(0, 10);
  const nextCount = current.lastDate === yesterday ? (current.count || 0) + 1 : 1;
  const next = {
    count: nextCount,
    lastDate: today,
    totalPosted: (current.totalPosted || 0) + 1,
  };
  safeWrite(accountKey(accountId, 'streak'), next);
  return next;
}

export function deleteAccountData(accountId) {
  try {
    localStorage.removeItem(accountKey(accountId, 'batch'));
    localStorage.removeItem(accountKey(accountId, 'library'));
    localStorage.removeItem(accountKey(accountId, 'usedIds'));
    localStorage.removeItem(accountKey(accountId, 'streak'));
  } catch {
    // Ignore storage cleanup errors
  }
}

// Keep convenient avatar helper
export function getAvatarTheme(colorId) {
  return AVATAR_COLORS.find((c) => c.id === colorId) || AVATAR_COLORS[0];
}

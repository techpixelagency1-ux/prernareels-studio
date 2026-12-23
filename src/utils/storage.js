const KEYS = {
  brand: 'prernareels_brand_v1',
  batch: 'prernareels_batch_v1',
  library: 'prernareels_library_v1',
  usedIds: 'prernareels_used_ids_v1',
  streak: 'prernareels_streak_v1',
};

export const DEFAULT_BRAND_SETTINGS = {
  displayName: 'प्रेरणा रील्स',
  handle: '@prernareels',
  lockDesign: true,
  lockedTemplateId: 'torn_blush',
  fontId: 'tiro',
  format: '1:1',
  showHeader: true,
  showQuoteMark: true,
  showWatermark: true,
  fontSizeScale: 1,
  defaultAuthor: '',
  geminiApiKey: '',
  dailyCount: 3,
  defaultCategory: 'all',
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

export function loadBrandSettings() {
  return { ...DEFAULT_BRAND_SETTINGS, ...safeRead(KEYS.brand, {}) };
}

export function saveBrandSettings(settings) {
  safeWrite(KEYS.brand, settings);
}

export function loadCurrentBatch() {
  return safeRead(KEYS.batch, []);
}

export function saveCurrentBatch(batch) {
  safeWrite(KEYS.batch, batch);
}

export function loadLibrary() {
  return safeRead(KEYS.library, []);
}

export function saveLibrary(library) {
  safeWrite(KEYS.library, library);
}

export function loadUsedIds() {
  return safeRead(KEYS.usedIds, []);
}

export function saveUsedIds(ids) {
  safeWrite(KEYS.usedIds, ids);
}

export function loadStreak() {
  return safeRead(KEYS.streak, { count: 0, lastDate: null, totalPosted: 0 });
}

export function recordPostedStreak(current) {
  const today = new Date().toISOString().slice(0, 10);
  if (current.lastDate === today) {
    const next = { ...current, totalPosted: (current.totalPosted || 0) + 1 };
    safeWrite(KEYS.streak, next);
    return next;
  }
  const yesterday = new Date(Date.now() - 86400000).toISOString().slice(0, 10);
  const nextCount = current.lastDate === yesterday ? (current.count || 0) + 1 : 1;
  const next = {
    count: nextCount,
    lastDate: today,
    totalPosted: (current.totalPosted || 0) + 1,
  };
  safeWrite(KEYS.streak, next);
  return next;
}

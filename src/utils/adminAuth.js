import { LIVE_APP_URL } from '../version';
import { isNativeApp } from './nativeShare';

const ADMIN_STATE_KEY = 'creator_studio_admin_session_v1';
const ADMIN_HASH_KEY = 'creator_studio_admin_pwd_hash_v1';
const ADMIN_PWD_SESSION_KEY = 'creator_studio_admin_pwd_mem_v1';

const DEFAULT_ADMIN_PASSWORD = import.meta.env.VITE_ADMIN_PASSWORD || 'prerna@admin2026';

function getApiBase() {
  return isNativeApp() ? LIVE_APP_URL : '';
}

export async function hashAdminPassword(pwd) {
  const clean = String(pwd || '').trim();
  const encoder = new TextEncoder();
  const data = encoder.encode(`prerna_admin_gate::${clean}::v1`);
  if (window.crypto?.subtle) {
    const digest = await window.crypto.subtle.digest('SHA-256', data);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  let hash = 0;
  for (let i = 0; i < clean.length; i++) {
    hash = (hash * 31 + clean.charCodeAt(i)) | 0;
  }
  return `fb-${Math.abs(hash)}`;
}

async function getLocalExpectedHash() {
  const saved = localStorage.getItem(ADMIN_HASH_KEY);
  if (saved) return saved;
  return hashAdminPassword(DEFAULT_ADMIN_PASSWORD);
}

export function isAdminSessionActive() {
  try {
    return sessionStorage.getItem(ADMIN_STATE_KEY) === '1';
  } catch {
    return false;
  }
}

export function getSessionAdminPassword() {
  try {
    return sessionStorage.getItem(ADMIN_PWD_SESSION_KEY) || '';
  } catch {
    return '';
  }
}

export function lockAdminSession() {
  try {
    sessionStorage.removeItem(ADMIN_STATE_KEY);
    sessionStorage.removeItem(ADMIN_PWD_SESSION_KEY);
  } catch {
    // ignore
  }
}

export async function verifyAndUnlockAdmin(password) {
  const clean = String(password || '').trim();
  if (!clean) return { ok: false, error: 'Please enter the admin password.' };

  // Try server verification first
  try {
    const res = await fetch(`${getApiBase()}/api/admin/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: clean }),
    });
    if (res.ok) {
      const data = await res.json();
      if (data.ok) {
        sessionStorage.setItem(ADMIN_STATE_KEY, '1');
        sessionStorage.setItem(ADMIN_PWD_SESSION_KEY, clean);
        const h = await hashAdminPassword(clean);
        localStorage.setItem(ADMIN_HASH_KEY, h);
        return { ok: true };
      }
    } else if (res.status === 401) {
      return { ok: false, error: 'Incorrect admin password.' };
    }
  } catch {
    // Offline or local dev without API: fall back to local hash verification
  }

  const candidateHash = await hashAdminPassword(clean);
  const expectedHash = await getLocalExpectedHash();
  if (candidateHash === expectedHash) {
    sessionStorage.setItem(ADMIN_STATE_KEY, '1');
    sessionStorage.setItem(ADMIN_PWD_SESSION_KEY, clean);
    return { ok: true };
  }

  return { ok: false, error: 'Incorrect admin password.' };
}

export async function changeAdminPassword(currentPassword, newPassword) {
  const cur = String(currentPassword || '').trim();
  const next = String(newPassword || '').trim();
  if (next.length < 4) {
    return { ok: false, error: 'New password must be at least 4 characters.' };
  }

  const check = await verifyAndUnlockAdmin(cur);
  if (!check.ok) {
    return { ok: false, error: 'Current password is incorrect.' };
  }

  try {
    await fetch(`${getApiBase()}/api/admin/verify`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ password: cur, newPassword: next }),
    });
  } catch {
    // Local fallback still updates below
  }

  const nextHash = await hashAdminPassword(next);
  localStorage.setItem(ADMIN_HASH_KEY, nextHash);
  sessionStorage.setItem(ADMIN_PWD_SESSION_KEY, next);
  return { ok: true };
}

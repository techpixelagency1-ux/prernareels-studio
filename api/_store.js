import fs from 'node:fs';
import path from 'node:path';

// Shared storage & auth helpers for Vercel Serverless Functions
// Uses Upstash Redis / Vercel KV REST API when configured, with /tmp + in-memory fallback.

const DEFAULT_ADMIN_PASSWORD = process.env.ADMIN_PASSWORD || 'prerna@admin2026';
const TMP_STORE_PATH = path.join('/tmp', 'creator_studio_store.json');

function getKvConfig() {
  const url = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL || '';
  const token = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN || '';
  return url && token ? { url: url.replace(/\/+$/, ''), token } : null;
}

function getMemStore() {
  if (!globalThis.__creatorStudioStore) {
    let initialKv = {};
    let initialSets = {};
    try {
      if (fs.existsSync(TMP_STORE_PATH)) {
        const parsed = JSON.parse(fs.readFileSync(TMP_STORE_PATH, 'utf8'));
        if (parsed && typeof parsed === 'object') {
          initialKv = parsed.kv || {};
          initialSets = parsed.sets || {};
        }
      }
    } catch {
      // ignore tmp read errors
    }
    const kv = new Map(Object.entries(initialKv));
    const sets = new Map(
      Object.entries(initialSets).map(([k, arr]) => [k, new Set(Array.isArray(arr) ? arr : [])])
    );
    globalThis.__creatorStudioStore = { kv, sets };
  }
  return globalThis.__creatorStudioStore;
}

function flushMemStore() {
  try {
    const mem = globalThis.__creatorStudioStore;
    if (!mem) return;
    const payload = {
      kv: Object.fromEntries(mem.kv.entries()),
      sets: Object.fromEntries(Array.from(mem.sets.entries()).map(([k, s]) => [k, Array.from(s)])),
    };
    fs.writeFileSync(TMP_STORE_PATH, JSON.stringify(payload));
  } catch {
    // ignore tmp write errors
  }
}

async function kvCommand(args) {
  const cfg = getKvConfig();
  if (!cfg) return null;
  const res = await fetch(`${cfg.url}`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${cfg.token}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(args),
  });
  if (!res.ok) {
    throw new Error(`KV error ${res.status}`);
  }
  const data = await res.json();
  return data.result;
}

export function getStorageMode() {
  return getKvConfig() ? 'kv' : 'memory';
}

export async function storeGetJson(key, fallback = null) {
  if (getKvConfig()) {
    const raw = await kvCommand(['GET', key]);
    if (!raw) return fallback;
    try {
      return JSON.parse(raw);
    } catch {
      return fallback;
    }
  }
  const mem = getMemStore();
  return mem.kv.has(key) ? mem.kv.get(key) : fallback;
}

export async function storeSetJson(key, value) {
  if (getKvConfig()) {
    await kvCommand(['SET', key, JSON.stringify(value)]);
    return;
  }
  getMemStore().kv.set(key, value);
  flushMemStore();
}

export async function storeSetAdd(key, member) {
  if (getKvConfig()) {
    await kvCommand(['SADD', key, String(member)]);
    return;
  }
  const mem = getMemStore();
  if (!mem.sets.has(key)) mem.sets.set(key, new Set());
  mem.sets.get(key).add(String(member));
  flushMemStore();
}

export async function storeSetMembers(key) {
  if (getKvConfig()) {
    const res = await kvCommand(['SMEMBERS', key]);
    return Array.isArray(res) ? res : [];
  }
  const mem = getMemStore();
  return mem.sets.has(key) ? Array.from(mem.sets.get(key)) : [];
}

export async function getDeviceMessages(deviceId) {
  const list = await storeGetJson(`messages:${deviceId}`, []);
  return Array.isArray(list) ? list : [];
}

export async function saveDeviceMessages(deviceId, messages) {
  await storeSetJson(`messages:${deviceId}`, messages.slice(-200));
}

export function getClientIp(req) {
  const fwd = req.headers['x-forwarded-for'];
  if (typeof fwd === 'string' && fwd.trim()) {
    return fwd.split(',')[0].trim();
  }
  const realIp = req.headers['x-real-ip'];
  if (typeof realIp === 'string' && realIp.trim()) {
    return realIp.trim();
  }
  return req.socket?.remoteAddress || 'unknown';
}

export function setCors(res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, x-admin-password');
}

export async function getAdminPassword() {
  const custom = await storeGetJson('config:admin_password', null);
  return custom && typeof custom === 'string' ? custom : DEFAULT_ADMIN_PASSWORD;
}

export async function verifyAdminPassword(candidate) {
  if (!candidate || typeof candidate !== 'string') return false;
  const expected = await getAdminPassword();
  return candidate.trim() === expected;
}

export async function setAdminPassword(newPassword) {
  if (!newPassword || typeof newPassword !== 'string' || newPassword.trim().length < 4) {
    throw new Error('Password must be at least 4 characters.');
  }
  await storeSetJson('config:admin_password', newPassword.trim());
}

export async function clearAllStoreData() {
  if (getKvConfig()) {
    const ids = await storeSetMembers('devices:index');
    for (const id of ids) {
      const info = await storeGetJson(`device:${id}`, null);
      if (info?.ip) {
        await kvCommand(['DEL', `ip:${info.ip}`]);
      }
      await kvCommand(['DEL', `device:${id}`]);
      await kvCommand(['DEL', `messages:${id}`]);
    }
    await kvCommand(['DEL', 'devices:index']);
    return { clearedDevices: ids.length, mode: 'kv' };
  }

  const mem = getMemStore();
  let count = 0;
  for (const key of Array.from(mem.kv.keys())) {
    if (key.startsWith('device:') || key.startsWith('messages:')) {
      if (key.startsWith('device:')) count += 1;
      mem.kv.delete(key);
    }
  }
  for (const key of Array.from(mem.sets.keys())) {
    if (key === 'devices:index' || key.startsWith('ip:')) {
      mem.sets.delete(key);
    }
  }
  flushMemStore();
  return { clearedDevices: count, mode: 'memory' };
}

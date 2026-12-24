import { LIVE_APP_URL } from '../version';
import { isNativeApp } from './nativeShare';

const DEVICE_ID_KEY = 'creator_studio_device_id_v1';
const DEVICE_IP_KEY = 'creator_studio_device_ip_v1';
const LOCAL_DEVICES_KEY = 'creator_studio_local_devices_v1';
const LOCAL_MESSAGES_KEY = 'creator_studio_local_messages_v1';

function getApiBase() {
  return isNativeApp() ? LIVE_APP_URL : '';
}

export function getOrCreateDeviceId() {
  try {
    let id = localStorage.getItem(DEVICE_ID_KEY);
    if (!id) {
      const rand =
        window.crypto?.randomUUID?.() ||
        `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
      id = `dev-${rand}`;
      localStorage.setItem(DEVICE_ID_KEY, id);
    }
    return id;
  } catch {
    return `dev-${Date.now().toString(36)}`;
  }
}

export function getCachedDeviceIp() {
  try {
    return localStorage.getItem(DEVICE_IP_KEY) || '';
  } catch {
    return '';
  }
}

function readLocalJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch {
    return fallback;
  }
}

function writeLocalJson(key, val) {
  try {
    localStorage.setItem(key, JSON.stringify(val));
  } catch {
    // ignore
  }
}

export async function registerDevice({
  displayName = '',
  handle = '',
  links = {},
  language = 'en',
  isLoggedIn = false,
  isAdmin = false,
}) {
  const deviceId = getOrCreateDeviceId();
  const payload = {
    deviceId,
    displayName,
    handle,
    links,
    language,
    isLoggedIn,
    isAdmin,
    platform: isNativeApp() ? 'android' : 'web',
  };

  // Always keep local fallback updated for offline/dev testing
  const localDevices = readLocalJson(LOCAL_DEVICES_KEY, {});
  localDevices[deviceId] = {
    ...(localDevices[deviceId] || {}),
    ...payload,
    ip: getCachedDeviceIp() || 'local-device',
    firstSeen: localDevices[deviceId]?.firstSeen || new Date().toISOString(),
    lastSeen: new Date().toISOString(),
  };
  writeLocalJson(LOCAL_DEVICES_KEY, localDevices);

  try {
    const res = await fetch(`${getApiBase()}/api/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload),
    });
    if (res.ok) {
      const data = await res.json();
      if (data.ip) {
        try {
          localStorage.setItem(DEVICE_IP_KEY, data.ip);
        } catch {
          // ignore
        }
      }
      return { ok: true, ...data, offline: false };
    }
  } catch {
    // fall back to local
  }

  const localMsgs = readLocalJson(LOCAL_MESSAGES_KEY, {})[deviceId] || [];
  const unreadCount = localMsgs.filter((m) => m.sender === 'admin' && !m.readByUser).length;
  return { ok: true, deviceId, ip: getCachedDeviceIp() || 'local-device', unreadCount, offline: true };
}

export async function fetchDeviceMessages(deviceId, markRead = '', adminPassword = '') {
  try {
    const q = new URLSearchParams({ deviceId });
    if (markRead) q.set('markRead', markRead);
    const headers = {};
    if (adminPassword) headers['x-admin-password'] = adminPassword;

    const res = await fetch(`${getApiBase()}/api/messages?${q.toString()}`, { headers });
    if (res.ok) {
      const data = await res.json();
      if (Array.isArray(data.messages)) {
        const allLocal = readLocalJson(LOCAL_MESSAGES_KEY, {});
        allLocal[deviceId] = data.messages;
        writeLocalJson(LOCAL_MESSAGES_KEY, allLocal);
        return { ok: true, messages: data.messages, ip: data.ip };
      }
    }
  } catch {
    // fall back to local
  }

  const allLocal = readLocalJson(LOCAL_MESSAGES_KEY, {});
  let msgs = Array.isArray(allLocal[deviceId]) ? allLocal[deviceId] : [];
  if (markRead === 'user') {
    msgs = msgs.map((m) => (m.sender === 'admin' ? { ...m, readByUser: true } : m));
    allLocal[deviceId] = msgs;
    writeLocalJson(LOCAL_MESSAGES_KEY, allLocal);
  } else if (markRead === 'admin') {
    msgs = msgs.map((m) => (m.sender === 'user' ? { ...m, readByAdmin: true } : m));
    allLocal[deviceId] = msgs;
    writeLocalJson(LOCAL_MESSAGES_KEY, allLocal);
  }
  return { ok: true, messages: msgs, offline: true };
}

export async function sendDeviceMessage({
  sender,
  deviceId,
  targetDeviceId,
  text,
  adminPassword = '',
}) {
  const cleanText = String(text || '').trim();
  if (!cleanText) return { ok: false, error: 'Message cannot be empty.' };

  const target = sender === 'admin' ? targetDeviceId : deviceId;
  try {
    const headers = { 'Content-Type': 'application/json' };
    if (adminPassword) headers['x-admin-password'] = adminPassword;

    const res = await fetch(`${getApiBase()}/api/messages`, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        sender,
        deviceId,
        targetDeviceId,
        text: cleanText,
      }),
    });
    if (res.ok) {
      const data = await res.json();
      const allLocal = readLocalJson(LOCAL_MESSAGES_KEY, {});
      allLocal[target] = data.messages || [];
      writeLocalJson(LOCAL_MESSAGES_KEY, allLocal);
      return { ok: true, messages: data.messages, message: data.message };
    }
    const errData = await res.json().catch(() => ({}));
    if (res.status === 401) {
      return { ok: false, error: errData.error || 'Unauthorized' };
    }
  } catch {
    // fall back to local
  }

  const allLocal = readLocalJson(LOCAL_MESSAGES_KEY, {});
  const existing = Array.isArray(allLocal[target]) ? allLocal[target] : [];
  const msg = {
    id: `msg-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
    sender,
    text: cleanText,
    ip: getCachedDeviceIp() || 'local-device',
    createdAt: new Date().toISOString(),
    readByUser: sender === 'user',
    readByAdmin: sender === 'admin',
  };
  const next = [...existing, msg];
  allLocal[target] = next;
  writeLocalJson(LOCAL_MESSAGES_KEY, allLocal);
  return { ok: true, messages: next, message: msg, offline: true };
}

export async function fetchAdminDevices(adminPassword) {
  try {
    const res = await fetch(`${getApiBase()}/api/admin/devices`, {
      headers: { 'x-admin-password': adminPassword || '' },
    });
    if (res.ok) {
      const data = await res.json();
      return { ok: true, devices: data.devices || [], storageMode: data.storageMode || 'kv' };
    }
    if (res.status === 401) {
      return { ok: false, error: 'Invalid admin password.' };
    }
  } catch {
    // fall back to local
  }

  const localDevices = readLocalJson(LOCAL_DEVICES_KEY, {});
  const localMessages = readLocalJson(LOCAL_MESSAGES_KEY, {});
  const devices = Object.values(localDevices).map((d) => {
    const msgs = localMessages[d.deviceId] || [];
    return {
      ...d,
      messageCount: msgs.length,
      unreadFromUser: msgs.filter((m) => m.sender === 'user' && !m.readByAdmin).length,
      lastMessage: msgs.length > 0 ? msgs[msgs.length - 1] : null,
    };
  });
  return { ok: true, devices, storageMode: 'local', offline: true };
}

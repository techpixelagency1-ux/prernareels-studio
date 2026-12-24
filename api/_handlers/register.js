import {
  getClientIp,
  getDeviceMessages,
  getStorageMode,
  setCors,
  storeGetJson,
  storeSetAdd,
  storeSetJson,
} from '../_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'Method not allowed' });

  try {
    const body = typeof req.body === 'string' ? JSON.parse(req.body || '{}') : req.body || {};
    const deviceId = String(body.deviceId || '').trim();
    if (!deviceId) {
      return res.status(400).json({ error: 'deviceId is required' });
    }

    const ip = getClientIp(req);
    const existing = (await storeGetJson(`device:${deviceId}`, {})) || {};
    const now = new Date().toISOString();

    const record = {
      ...existing,
      deviceId,
      ip,
      displayName: String(body.displayName ?? existing.displayName ?? '').slice(0, 80),
      handle: String(body.handle ?? existing.handle ?? '').slice(0, 60),
      links: body.links && typeof body.links === 'object' ? body.links : existing.links || {},
      language: body.language === 'en' ? 'en' : body.language === 'hi' ? 'hi' : existing.language || 'en',
      isLoggedIn: Boolean(body.isLoggedIn ?? existing.isLoggedIn ?? false),
      isAdmin: Boolean(body.isAdmin ?? existing.isAdmin ?? false),
      platform: String(body.platform ?? existing.platform ?? 'web').slice(0, 30),
      firstSeen: existing.firstSeen || now,
      lastSeen: now,
    };

    await storeSetJson(`device:${deviceId}`, record);
    await storeSetAdd('devices:index', deviceId);
    if (ip && ip !== 'unknown') {
      await storeSetAdd(`ip:${ip}`, deviceId);
    }

    const messages = await getDeviceMessages(deviceId);
    const unreadCount = messages.filter((m) => m.sender === 'admin' && !m.readByUser).length;

    return res.status(200).json({
      ok: true,
      deviceId,
      ip,
      unreadCount,
      storageMode: getStorageMode(),
    });
  } catch (err) {
    return res.status(500).json({ error: err.message || 'Registration failed' });
  }
}

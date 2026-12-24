import {
  getClientIp,
  getDeviceMessages,
  saveDeviceMessages,
  setCors,
  verifyAdminPassword,
} from '../_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();

  try {
    if (req.method === 'GET') {
      const deviceId = String(req.query?.deviceId || '').trim();
      if (!deviceId) return res.status(400).json({ error: 'deviceId is required' });

      const markRead = String(req.query?.markRead || '');
      let messages = await getDeviceMessages(deviceId);

      if (markRead === 'user') {
        let changed = false;
        messages = messages.map((m) => {
          if (m.sender === 'admin' && !m.readByUser) {
            changed = true;
            return { ...m, readByUser: true };
          }
          return m;
        });
        if (changed) await saveDeviceMessages(deviceId, messages);
      } else if (markRead === 'admin') {
        const pwd = req.headers['x-admin-password'];
        if (!(await verifyAdminPassword(pwd))) {
          return res.status(401).json({ error: 'Invalid admin password' });
        }
        let changed = false;
        messages = messages.map((m) => {
          if (m.sender === 'user' && !m.readByAdmin) {
            changed = true;
            return { ...m, readByAdmin: true };
          }
          return m;
        });
        if (changed) await saveDeviceMessages(deviceId, messages);
      }

      return res.status(200).json({
        ok: true,
        deviceId,
        ip: getClientIp(req),
        messages,
      });
    }

    if (req.method === 'POST') {
      const body = typeof req.body === 'string' ? JSON.parse(req.body || '{}') : req.body || {};
      const sender = body.sender === 'admin' ? 'admin' : 'user';
      const text = String(body.text || '').trim();
      if (!text) return res.status(400).json({ error: 'Message text is required' });

      if (sender === 'admin') {
        const pwd = req.headers['x-admin-password'] || body.adminPassword;
        if (!(await verifyAdminPassword(pwd))) {
          return res.status(401).json({ error: 'Invalid admin password' });
        }
        const targetDeviceId = String(body.targetDeviceId || '').trim();
        if (!targetDeviceId) {
          return res.status(400).json({ error: 'targetDeviceId is required' });
        }
        const existing = await getDeviceMessages(targetDeviceId);
        const msg = {
          id: `msg-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
          sender: 'admin',
          text: text.slice(0, 1500),
          createdAt: new Date().toISOString(),
          readByUser: false,
          readByAdmin: true,
        };
        const next = [...existing, msg];
        await saveDeviceMessages(targetDeviceId, next);
        return res.status(200).json({ ok: true, message: msg, messages: next });
      }

      const deviceId = String(body.deviceId || '').trim();
      if (!deviceId) return res.status(400).json({ error: 'deviceId is required' });

      const existing = await getDeviceMessages(deviceId);
      const msg = {
        id: `msg-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        sender: 'user',
        text: text.slice(0, 1500),
        ip: getClientIp(req),
        createdAt: new Date().toISOString(),
        readByUser: true,
        readByAdmin: false,
      };
      const next = [...existing, msg];
      await saveDeviceMessages(deviceId, next);
      return res.status(200).json({ ok: true, message: msg, messages: next });
    }

    return res.status(405).json({ error: 'Method not allowed' });
  } catch (err) {
    return res.status(500).json({ error: err.message || 'Messaging failed' });
  }
}

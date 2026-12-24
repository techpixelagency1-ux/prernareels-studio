import {
  getDeviceMessages,
  getStorageMode,
  setCors,
  storeGetJson,
  storeSetMembers,
  verifyAdminPassword,
} from '../../_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'GET') return res.status(405).json({ error: 'Method not allowed' });

  try {
    const pwd = req.headers['x-admin-password'] || req.query?.password;
    if (!(await verifyAdminPassword(pwd))) {
      return res.status(401).json({ error: 'Unauthorized' });
    }

    const ids = await storeSetMembers('devices:index');
    const devices = await Promise.all(
      ids.map(async (id) => {
        const info = await storeGetJson(`device:${id}`, null);
        if (!info) return null;
        const msgs = await getDeviceMessages(id);
        const unreadFromUser = msgs.filter((m) => m.sender === 'user' && !m.readByAdmin).length;
        const lastMessage = msgs.length > 0 ? msgs[msgs.length - 1] : null;
        return {
          ...info,
          messageCount: msgs.length,
          unreadFromUser,
          lastMessage,
        };
      })
    );

    const sorted = devices
      .filter(Boolean)
      .sort((a, b) => new Date(b.lastSeen || 0) - new Date(a.lastSeen || 0));

    return res.status(200).json({
      ok: true,
      storageMode: getStorageMode(),
      devices: sorted,
    });
  } catch (err) {
    return res.status(500).json({ error: err.message || 'Failed to load devices' });
  }
}

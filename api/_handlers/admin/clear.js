import { clearAllStoreData, setCors, verifyAdminPassword } from '../../_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'Method not allowed' });

  try {
    const pwd = req.headers['x-admin-password'];
    if (!(await verifyAdminPassword(pwd))) {
      return res.status(401).json({ ok: false, error: 'Unauthorized' });
    }
    const result = await clearAllStoreData();
    return res.status(200).json({ ok: true, ...result });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err.message || 'Clear failed' });
  }
}

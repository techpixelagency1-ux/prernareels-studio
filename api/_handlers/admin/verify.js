import { setAdminPassword, setCors, verifyAdminPassword } from '../../_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();
  if (req.method !== 'POST') return res.status(405).json({ error: 'Method not allowed' });

  try {
    const body = typeof req.body === 'string' ? JSON.parse(req.body || '{}') : req.body || {};
    const password = String(body.password || '');
    const valid = await verifyAdminPassword(password);
    if (!valid) {
      return res.status(401).json({ ok: false, error: 'Incorrect admin password' });
    }

    if (body.newPassword) {
      await setAdminPassword(String(body.newPassword));
      return res.status(200).json({ ok: true, updated: true });
    }

    return res.status(200).json({ ok: true });
  } catch (err) {
    return res.status(500).json({ ok: false, error: err.message || 'Verification failed' });
  }
}

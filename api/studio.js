import registerHandler from './_handlers/register.js';
import messagesHandler from './_handlers/messages.js';
import adminDevicesHandler from './_handlers/admin/devices.js';
import adminVerifyHandler from './_handlers/admin/verify.js';
import adminClearHandler from './_handlers/admin/clear.js';
import { setCors } from './_store.js';

export default async function handler(req, res) {
  setCors(res);
  if (req.method === 'OPTIONS') return res.status(200).end();

  const rawUrl = String(req.url || '');
  const pathname = rawUrl.split('?')[0];

  if (pathname.endsWith('/api/register')) {
    return registerHandler(req, res);
  }
  if (pathname.endsWith('/api/messages')) {
    return messagesHandler(req, res);
  }
  if (pathname.endsWith('/api/admin/devices')) {
    return adminDevicesHandler(req, res);
  }
  if (pathname.endsWith('/api/admin/verify')) {
    return adminVerifyHandler(req, res);
  }
  if (pathname.endsWith('/api/admin/clear')) {
    return adminClearHandler(req, res);
  }

  return res.status(404).json({ error: 'Unknown API route', pathname });
}

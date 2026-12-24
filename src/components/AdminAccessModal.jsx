import { useState } from 'react';
import { X, Shield, KeyRound } from 'lucide-react';
import { verifyAndUnlockAdmin } from '../utils/adminAuth';

export default function AdminAccessModal({ isOpen, onClose, onUnlocked }) {
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    const res = await verifyAndUnlockAdmin(password);
    setLoading(false);
    if (res.ok) {
      setPassword('');
      onUnlocked();
      onClose();
    } else {
      setError(res.error || 'Incorrect password.');
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="admin-gate-title">
      <div className="modal-card" style={{ maxWidth: 400 }}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">OWNER ACCESS</p>
            <h2 id="admin-gate-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Shield size={18} /> Admin Verification
            </h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-body">
          <label className="field">
            <span>Enter Admin Password</span>
            <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
              <KeyRound size={15} style={{ position: 'absolute', left: 12, opacity: 0.6 }} />
              <input
                type="password"
                autoFocus
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                style={{ paddingLeft: 36, width: '100%' }}
              />
            </div>
          </label>

          {error && (
            <p style={{ color: '#c0392b', fontSize: 13, margin: '6px 0 0' }}>{error}</p>
          )}

          <div className="modal-footer" style={{ marginTop: 14 }}>
            <button type="button" className="btn-ghost" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn-primary" disabled={loading || !password.trim()}>
              {loading ? 'Verifying...' : 'Unlock'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

import { useEffect, useState } from 'react';
import {
  X,
  RefreshCw,
  Send,
  Shield,
  Lock,
  Smartphone,
  Globe,
  MessageSquare,
  KeyRound,
} from 'lucide-react';
import {
  fetchAdminDevices,
  fetchDeviceMessages,
  sendDeviceMessage,
} from '../utils/deviceMessaging';
import { changeAdminPassword, getSessionAdminPassword } from '../utils/adminAuth';

export default function AdminPanelModal({ isOpen, onClose, onLockAdmin, onToast }) {
  const [tab, setTab] = useState('devices'); // 'devices' | 'security'
  const [devices, setDevices] = useState([]);
  const [loadingDevices, setLoadingDevices] = useState(false);
  const [storageMode, setStorageMode] = useState('kv');
  const [selectedDevice, setSelectedDevice] = useState(null);
  const [thread, setThread] = useState([]);
  const [loadingThread, setLoadingThread] = useState(false);
  const [replyText, setReplyText] = useState('');
  const [sending, setSending] = useState(false);

  const [curPwd, setCurPwd] = useState('');
  const [newPwd, setNewPwd] = useState('');
  const [pwdMsg, setPwdMsg] = useState('');

  const loadDevices = async () => {
    setLoadingDevices(true);
    const res = await fetchAdminDevices(getSessionAdminPassword());
    setLoadingDevices(false);
    if (res.ok) {
      setDevices(res.devices || []);
      setStorageMode(res.storageMode || 'kv');
    } else if (res.error) {
      onToast?.(res.error);
    }
  };

  useEffect(() => {
    if (isOpen) {
      loadDevices();
    }
  }, [isOpen]);

  const openThread = async (dev) => {
    setSelectedDevice(dev);
    setLoadingThread(true);
    const res = await fetchDeviceMessages(dev.deviceId, 'admin', getSessionAdminPassword());
    setLoadingThread(false);
    if (res.ok) {
      setThread(res.messages || []);
      setDevices((prev) =>
        prev.map((d) => (d.deviceId === dev.deviceId ? { ...d, unreadFromUser: 0 } : d))
      );
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    if (!selectedDevice || !replyText.trim()) return;
    setSending(true);
    const res = await sendDeviceMessage({
      sender: 'admin',
      targetDeviceId: selectedDevice.deviceId,
      text: replyText.trim(),
      adminPassword: getSessionAdminPassword(),
    });
    setSending(false);
    if (res.ok) {
      setReplyText('');
      setThread(res.messages || []);
      onToast?.(`Message sent to ${selectedDevice.handle || selectedDevice.ip || selectedDevice.deviceId}`);
      loadDevices();
    } else {
      onToast?.(res.error || 'Failed to send message');
    }
  };

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setPwdMsg('');
    const res = await changeAdminPassword(curPwd, newPwd);
    if (res.ok) {
      setCurPwd('');
      setNewPwd('');
      setPwdMsg('Admin password updated successfully.');
    } else {
      setPwdMsg(res.error || 'Could not update password.');
    }
  };

  if (!isOpen) return null;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="admin-panel-title">
      <div className="modal-card modal-wide" style={{ maxWidth: 820 }}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">PRERNAREELS OWNER CONSOLE</p>
            <h2 id="admin-panel-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <Shield size={18} /> Admin Panel
            </h2>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <button
              type="button"
              className="btn-ghost btn-sm"
              onClick={() => {
                onLockAdmin();
                onClose();
              }}
              title="Exit Admin Mode and hide PrernaReels"
            >
              <Lock size={14} /> Lock Admin
            </button>
            <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
              <X size={18} />
            </button>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, padding: '0 20px 12px', borderBottom: '1px solid rgba(0,0,0,0.08)' }}>
          <button
            type="button"
            className={tab === 'devices' ? 'btn-primary btn-sm' : 'btn-ghost btn-sm'}
            onClick={() => setTab('devices')}
          >
            <MessageSquare size={14} /> Users &amp; Messages ({devices.length})
          </button>
          <button
            type="button"
            className={tab === 'security' ? 'btn-primary btn-sm' : 'btn-ghost btn-sm'}
            onClick={() => setTab('security')}
          >
            <KeyRound size={14} /> Admin Password
          </button>
          <span style={{ marginLeft: 'auto', fontSize: 12, opacity: 0.65, alignSelf: 'center' }}>
            Store: {storageMode === 'kv' ? 'Cloud KV' : 'Local Fallback'}
          </span>
        </div>

        <div className="modal-body" style={{ minHeight: 360 }}>
          {tab === 'devices' ? (
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1.2fr', gap: 16, minHeight: 340 }}>
              <div style={{ borderRight: '1px solid rgba(0,0,0,0.08)', paddingRight: 12, overflowY: 'auto', maxHeight: 380 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <strong style={{ fontSize: 13 }}>Tracked Devices / IPs</strong>
                  <button type="button" className="btn-ghost btn-sm" onClick={loadDevices} disabled={loadingDevices}>
                    <RefreshCw size={13} /> {loadingDevices ? '...' : 'Refresh'}
                  </button>
                </div>

                {devices.length === 0 ? (
                  <p style={{ fontSize: 13, opacity: 0.7 }}>No devices registered yet.</p>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {devices.map((dev) => {
                      const active = selectedDevice?.deviceId === dev.deviceId;
                      return (
                        <button
                          key={dev.deviceId}
                          type="button"
                          onClick={() => openThread(dev)}
                          style={{
                            textAlign: 'left',
                            padding: '10px 12px',
                            borderRadius: 10,
                            border: active ? '1.5px solid #b85d4d' : '1px solid rgba(0,0,0,0.1)',
                            background: active ? 'rgba(184,93,77,0.08)' : '#fff',
                            cursor: 'pointer',
                          }}
                        >
                          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                            <strong style={{ fontSize: 13 }}>
                              {dev.displayName || 'Unnamed User'} {dev.handle ? `(${dev.handle})` : ''}
                            </strong>
                            {dev.unreadFromUser > 0 && (
                              <span style={{ background: '#b85d4d', color: '#fff', borderRadius: 99, padding: '1px 7px', fontSize: 11 }}>
                                {dev.unreadFromUser}
                              </span>
                            )}
                          </div>
                          <div style={{ fontSize: 11, opacity: 0.7, marginTop: 4, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                            <span><Globe size={11} style={{ verticalAlign: 'middle' }} /> IP: {dev.ip || 'unknown'}</span>
                            <span><Smartphone size={11} style={{ verticalAlign: 'middle' }} /> {dev.platform || 'web'}</span>
                            <span>{dev.isLoggedIn ? 'Logged in' : 'Guest'}</span>
                            <span>Lang: {(dev.language || 'en').toUpperCase()}</span>
                          </div>
                          <div style={{ fontSize: 11, opacity: 0.55, marginTop: 2 }}>
                            ID: {dev.deviceId.slice(0, 18)}…
                          </div>
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', height: 380 }}>
                {!selectedDevice ? (
                  <div style={{ margin: 'auto', textAlign: 'center', opacity: 0.65, fontSize: 13 }}>
                    Select a user device/IP on the left to view or send a private message to that user only.
                  </div>
                ) : (
                  <>
                    <div style={{ paddingBottom: 8, borderBottom: '1px solid rgba(0,0,0,0.08)', marginBottom: 10 }}>
                      <div style={{ fontSize: 13, fontWeight: 600 }}>
                        {selectedDevice.displayName || 'User'} · {selectedDevice.ip || 'unknown IP'}
                      </div>
                      <div style={{ fontSize: 11, opacity: 0.65 }}>
                        Separate thread for Device {selectedDevice.deviceId}
                      </div>
                    </div>

                    <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 8, paddingRight: 4 }}>
                      {loadingThread ? (
                        <p style={{ fontSize: 13, opacity: 0.6 }}>Loading messages...</p>
                      ) : thread.length === 0 ? (
                        <p style={{ fontSize: 13, opacity: 0.6 }}>
                          No messages yet. Send a message below — only this user/device will see it.
                        </p>
                      ) : (
                        thread.map((m) => (
                          <div
                            key={m.id}
                            style={{
                              alignSelf: m.sender === 'admin' ? 'flex-end' : 'flex-start',
                              background: m.sender === 'admin' ? '#2c221e' : '#f3eee7',
                              color: m.sender === 'admin' ? '#fff' : '#1e1916',
                              padding: '8px 12px',
                              borderRadius: 12,
                              maxWidth: '82%',
                              fontSize: 13,
                            }}
                          >
                            <div>{m.text}</div>
                            <div style={{ fontSize: 10, opacity: 0.65, marginTop: 4 }}>
                              {m.sender === 'admin' ? 'You (Admin)' : 'User'} · {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                            </div>
                          </div>
                        ))
                      )}
                    </div>

                    <form onSubmit={handleSend} style={{ display: 'flex', gap: 8, marginTop: 10 }}>
                      <input
                        type="text"
                        placeholder="Write a message to this user..."
                        value={replyText}
                        onChange={(e) => setReplyText(e.target.value)}
                        style={{ flex: 1 }}
                      />
                      <button type="submit" className="btn-primary btn-sm" disabled={sending || !replyText.trim()}>
                        <Send size={14} /> Send
                      </button>
                    </form>
                  </>
                )}
              </div>
            </div>
          ) : (
            <form onSubmit={handlePasswordChange} style={{ maxWidth: 420 }}>
              <label className="field">
                <span>Current Admin Password</span>
                <input
                  type="password"
                  value={curPwd}
                  onChange={(e) => setCurPwd(e.target.value)}
                  required
                />
              </label>
              <label className="field">
                <span>New Admin Password (min 4 chars)</span>
                <input
                  type="password"
                  value={newPwd}
                  onChange={(e) => setNewPwd(e.target.value)}
                  required
                />
              </label>
              {pwdMsg && <p style={{ fontSize: 13, marginTop: 6 }}>{pwdMsg}</p>}
              <div style={{ marginTop: 14 }}>
                <button type="submit" className="btn-primary">
                  Update Admin Password
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}

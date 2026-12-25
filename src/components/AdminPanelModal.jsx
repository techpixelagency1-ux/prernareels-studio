import { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  RefreshCw,
  Send,
  Shield,
  Lock,
  Smartphone,
  Globe,
  MessageSquare,
  KeyRound,
  Trash2,
  CheckCheck,
} from 'lucide-react';
import {
  fetchAdminDevices,
  fetchDeviceMessages,
  sendDeviceMessage,
} from '../utils/deviceMessaging';
import { changeAdminPassword, getSessionAdminPassword } from '../utils/adminAuth';
import { LIVE_APP_URL } from '../version';
import { isNativeApp } from '../utils/nativeShare';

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
  const bottomRef = useRef(null);

  const [curPwd, setCurPwd] = useState('');
  const [newPwd, setNewPwd] = useState('');
  const [pwdMsg, setPwdMsg] = useState('');

  const loadDevices = async (silent = false) => {
    if (!silent) setLoadingDevices(true);
    const res = await fetchAdminDevices(getSessionAdminPassword());
    if (!silent) setLoadingDevices(false);
    if (res.ok) {
      setDevices(res.devices || []);
      setStorageMode(res.storageMode || 'kv');
    } else if (res.error && !silent) {
      onToast?.(res.error);
    }
  };

  useEffect(() => {
    if (!isOpen) return;
    loadDevices(false);
    const timer = window.setInterval(() => loadDevices(true), 8000);
    return () => window.clearInterval(timer);
  }, [isOpen]);

  useEffect(() => {
    if (!isOpen || !selectedDevice) return;
    const timer = window.setInterval(async () => {
      const res = await fetchDeviceMessages(
        selectedDevice.deviceId,
        'admin',
        getSessionAdminPassword()
      );
      if (res.ok) setThread(res.messages || []);
    }, 5000);
    return () => window.clearInterval(timer);
  }, [isOpen, selectedDevice?.deviceId]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [thread.length, selectedDevice?.deviceId]);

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
    if (!selectedDevice || !replyText.trim() || sending) return;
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
      loadDevices(true);
    } else {
      onToast?.(res.error || 'Failed to send message');
    }
  };

  const handleClearDb = async () => {
    if (!window.confirm('Clear all tracked devices and chat messages from the database?')) return;
    try {
      const base = isNativeApp() ? LIVE_APP_URL : '';
      const res = await fetch(`${base}/api/admin/clear`, {
        method: 'POST',
        headers: { 'x-admin-password': getSessionAdminPassword() },
      });
      if (res.ok) {
        setDevices([]);
        setSelectedDevice(null);
        setThread([]);
        onToast?.('Database cleared ✓');
      } else {
        onToast?.('Failed to clear database');
      }
    } catch {
      onToast?.('Network error clearing database');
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
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="admin-panel-title"
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 1200,
        background: '#faf7f2',
        display: 'flex',
        flexDirection: 'column',
        width: '100vw',
        height: '100dvh',
      }}
    >
      <div style={{ display: 'flex', flexDirection: 'column', flex: 1, width: '100%', height: '100%', overflow: 'hidden' }}>
        <div className="modal-header" style={{ padding: '14px 20px', background: '#1c1614', color: '#fff' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <button type="button" className="icon-btn" onClick={onClose} aria-label="Back" style={{ color: '#fff', background: 'rgba(255,255,255,0.08)' }}>
              <ArrowLeft size={18} />
            </button>
            <div>
              <p className="eyebrow" style={{ color: '#f3d26c', margin: 0 }}>PRERNAREELS OWNER CONSOLE</p>
              <h2 id="admin-panel-title" style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#fff', margin: 0 }}>
                <Shield size={18} /> Admin Messenger
              </h2>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <button
              type="button"
              className="btn-ghost btn-sm"
              style={{ color: '#ffb3ab', borderColor: 'rgba(255,179,171,0.3)' }}
              onClick={handleClearDb}
              title="Clear all tracked devices and messages"
            >
              <Trash2 size={14} /> Clear DB
            </button>
            <button
              type="button"
              className="btn-ghost btn-sm"
              style={{ color: '#fff', borderColor: 'rgba(255,255,255,0.25)' }}
              onClick={() => {
                onLockAdmin();
                onClose();
              }}
              title="Exit Admin Mode and hide PrernaReels"
            >
              <Lock size={14} /> Lock Admin
            </button>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, padding: '10px 20px', borderBottom: '1px solid rgba(0,0,0,0.08)', background: '#faf7f2' }}>
          <button
            type="button"
            className={tab === 'devices' ? 'btn-primary btn-sm' : 'btn-ghost btn-sm'}
            onClick={() => setTab('devices')}
          >
            <MessageSquare size={14} /> Chats ({devices.length})
          </button>
          <button
            type="button"
            className={tab === 'security' ? 'btn-primary btn-sm' : 'btn-ghost btn-sm'}
            onClick={() => setTab('security')}
          >
            <KeyRound size={14} /> Admin Password
          </button>
          <span style={{ marginLeft: 'auto', fontSize: 12, opacity: 0.7, alignSelf: 'center' }}>
            Store: {storageMode === 'kv' ? 'Cloud KV ✓' : 'Memory'}
          </span>
        </div>

        <div className="modal-body" style={{ padding: 0, flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
          {tab === 'devices' ? (
            <div style={{ display: 'grid', gridTemplateColumns: '300px 1fr', flex: 1, minHeight: 0 }}>
              {/* Left Contacts / Devices List */}
              <div style={{ borderRight: '1px solid rgba(0,0,0,0.08)', overflowY: 'auto', padding: 12, background: '#fff' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <strong style={{ fontSize: 12.5, opacity: 0.7 }}>ACTIVE USERS / IPS</strong>
                  <button type="button" className="btn-ghost btn-sm" onClick={() => loadDevices(false)} disabled={loadingDevices}>
                    <RefreshCw size={13} />
                  </button>
                </div>

                {devices.length === 0 ? (
                  <p style={{ fontSize: 13, opacity: 0.65, textAlign: 'center', marginTop: 40 }}>
                    No users tracked yet.
                  </p>
                ) : (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                    {devices.map((dev) => {
                      const active = selectedDevice?.deviceId === dev.deviceId;
                      const initial = (dev.displayName || dev.handle || 'U').replace(/^@/, '').charAt(0).toUpperCase();
                      return (
                        <button
                          key={dev.deviceId}
                          type="button"
                          onClick={() => openThread(dev)}
                          style={{
                            textAlign: 'left',
                            padding: '10px',
                            borderRadius: 12,
                            border: active ? '1.5px solid #2c221e' : '1px solid rgba(0,0,0,0.06)',
                            background: active ? '#f5efe6' : '#fff',
                            cursor: 'pointer',
                            display: 'flex',
                            alignItems: 'center',
                            gap: 10,
                          }}
                        >
                          <div style={{ position: 'relative', flexShrink: 0 }}>
                            <div
                              style={{
                                width: 38,
                                height: 38,
                                borderRadius: '50%',
                                background: '#2c221e',
                                color: '#f3d26c',
                                display: 'grid',
                                placeItems: 'center',
                                fontWeight: 700,
                                fontSize: 14,
                              }}
                            >
                              {initial}
                            </div>
                            <span
                              style={{
                                position: 'absolute',
                                bottom: 0,
                                right: 0,
                                width: 9,
                                height: 9,
                                borderRadius: '50%',
                                background: '#2ecc71',
                                border: '2px solid #fff',
                              }}
                            />
                          </div>

                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                              <strong style={{ fontSize: 13, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                                {dev.displayName || 'User'}
                              </strong>
                              {dev.unreadFromUser > 0 && (
                                <span style={{ background: '#b85d4d', color: '#fff', borderRadius: 99, padding: '1px 7px', fontSize: 10.5, fontWeight: 700 }}>
                                  {dev.unreadFromUser}
                                </span>
                              )}
                            </div>
                            <div style={{ fontSize: 11, opacity: 0.7, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                              {dev.lastMessage?.text || `${dev.handle || ''} · ${dev.ip || 'unknown'}`}
                            </div>
                            <div style={{ fontSize: 10, opacity: 0.5, marginTop: 2, display: 'flex', gap: 6 }}>
                              <span><Globe size={10} style={{ verticalAlign: 'middle' }} /> {dev.ip}</span>
                              <span><Smartphone size={10} style={{ verticalAlign: 'middle' }} /> {dev.platform}</span>
                            </div>
                          </div>
                        </button>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Right Messenger Thread */}
              <div style={{ display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0, background: '#f5f1eb' }}>
                {!selectedDevice ? (
                  <div style={{ margin: 'auto', textAlign: 'center', opacity: 0.65, fontSize: 13, maxWidth: 280 }}>
                    <div style={{ fontSize: 30, marginBottom: 8 }}>💬</div>
                    Select a user on the left to open their private Messenger thread.
                  </div>
                ) : (
                  <>
                    <div style={{ padding: '10px 16px', background: '#fff', borderBottom: '1px solid rgba(0,0,0,0.08)', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                      <div>
                        <div style={{ fontSize: 14, fontWeight: 700 }}>
                          {selectedDevice.displayName || 'User'} {selectedDevice.handle ? `(${selectedDevice.handle})` : ''}
                        </div>
                        <div style={{ fontSize: 11, opacity: 0.65 }}>
                          IP: {selectedDevice.ip} · {selectedDevice.platform} · {selectedDevice.isLoggedIn ? 'Logged in' : 'Guest'}
                        </div>
                      </div>
                    </div>

                    <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 10, padding: '14px 16px' }}>
                      {loadingThread ? (
                        <p style={{ fontSize: 13, opacity: 0.6, margin: 'auto' }}>Loading chat...</p>
                      ) : thread.length === 0 ? (
                        <p style={{ fontSize: 13, opacity: 0.6, margin: 'auto', textAlign: 'center' }}>
                          No messages yet. Send a message below — only this device will receive it.
                        </p>
                      ) : (
                        thread.map((m) => {
                          const isAdmin = m.sender === 'admin';
                          return (
                            <div
                              key={m.id}
                              style={{
                                alignSelf: isAdmin ? 'flex-end' : 'flex-start',
                                maxWidth: '76%',
                                display: 'flex',
                                flexDirection: 'column',
                                alignItems: isAdmin ? 'flex-end' : 'flex-start',
                              }}
                            >
                              <div
                                style={{
                                  background: isAdmin ? 'linear-gradient(135deg, #2c221e, #41322b)' : '#ffffff',
                                  color: isAdmin ? '#ffffff' : '#1e1916',
                                  padding: '9px 13px',
                                  borderRadius: isAdmin ? '16px 16px 4px 16px' : '16px 16px 16px 4px',
                                  boxShadow: '0 1px 2px rgba(0,0,0,0.08)',
                                  fontSize: 13.5,
                                  lineHeight: 1.42,
                                  whiteSpace: 'pre-wrap',
                                }}
                              >
                                {m.text}
                              </div>
                              <div style={{ fontSize: 10, opacity: 0.55, marginTop: 3, display: 'flex', alignItems: 'center', gap: 4 }}>
                                <span>
                                  {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                                </span>
                                {isAdmin && <CheckCheck size={12} color={m.readByUser ? '#2ecc71' : '#888'} />}
                              </div>
                            </div>
                          );
                        })
                      )}
                      <div ref={bottomRef} />
                    </div>

                    <form
                      onSubmit={handleSend}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: 8,
                        padding: '10px 14px',
                        background: '#fff',
                        borderTop: '1px solid rgba(0,0,0,0.08)',
                      }}
                    >
                      <input
                        type="text"
                        placeholder="Write a message to this user..."
                        value={replyText}
                        onChange={(e) => setReplyText(e.target.value)}
                        style={{
                          flex: 1,
                          borderRadius: 99,
                          padding: '10px 16px',
                          background: '#f3eee7',
                          border: '1px solid rgba(0,0,0,0.08)',
                          fontSize: 13.5,
                        }}
                      />
                      <button
                        type="submit"
                        disabled={sending || !replyText.trim()}
                        style={{
                          width: 40,
                          height: 40,
                          borderRadius: '50%',
                          border: 'none',
                          background: replyText.trim() ? '#2c221e' : '#d5cfc7',
                          color: '#fff',
                          display: 'grid',
                          placeItems: 'center',
                          cursor: replyText.trim() ? 'pointer' : 'default',
                          flexShrink: 0,
                        }}
                      >
                        <Send size={16} />
                      </button>
                    </form>
                  </>
                )}
              </div>
            </div>
          ) : (
            <form onSubmit={handlePasswordChange} style={{ maxWidth: 420, padding: 20 }}>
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

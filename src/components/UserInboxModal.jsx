import { useEffect, useState } from 'react';
import { X, Send, MessageCircle, RefreshCw } from 'lucide-react';
import {
  fetchDeviceMessages,
  getOrCreateDeviceId,
  sendDeviceMessage,
} from '../utils/deviceMessaging';

export default function UserInboxModal({ isOpen, onClose, language = 'en', onReadAll }) {
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const deviceId = getOrCreateDeviceId();

  const loadMessages = async () => {
    setLoading(true);
    const res = await fetchDeviceMessages(deviceId, 'user');
    setLoading(false);
    if (res.ok) {
      setMessages(res.messages || []);
      onReadAll?.();
    }
  };

  useEffect(() => {
    if (isOpen) {
      loadMessages();
    }
  }, [isOpen]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!text.trim()) return;
    setSending(true);
    const res = await sendDeviceMessage({
      sender: 'user',
      deviceId,
      text: text.trim(),
    });
    setSending(false);
    if (res.ok) {
      setText('');
      setMessages(res.messages || []);
    }
  };

  if (!isOpen) return null;

  const isHi = language === 'hi';

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="user-inbox-title">
      <div className="modal-card" style={{ maxWidth: 460 }}>
        <div className="modal-header">
          <div>
            <p className="eyebrow">{isHi ? 'व्यक्तिगत संदेश' : 'DIRECT MESSAGES'}</p>
            <h2 id="user-inbox-title" style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <MessageCircle size={18} /> {isHi ? 'आपका इनबॉक्स' : 'Your Inbox'}
            </h2>
          </div>
          <div style={{ display: 'flex', gap: 6 }}>
            <button type="button" className="icon-btn" onClick={loadMessages} title="Refresh">
              <RefreshCw size={15} />
            </button>
            <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">
              <X size={18} />
            </button>
          </div>
        </div>

        <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', height: 340 }}>
          <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 8, paddingRight: 4 }}>
            {loading ? (
              <p style={{ fontSize: 13, opacity: 0.65 }}>{isHi ? 'लोड हो रहा है...' : 'Loading messages...'}</p>
            ) : messages.length === 0 ? (
              <p style={{ fontSize: 13, opacity: 0.65, margin: 'auto', textAlign: 'center' }}>
                {isHi
                  ? 'अभी कोई संदेश नहीं है। आप यहाँ से सीधे सहायता टीम को लिख सकते हैं।'
                  : 'No messages yet. Any private message sent to your device will appear here.'}
              </p>
            ) : (
              messages.map((m) => (
                <div
                  key={m.id}
                  style={{
                    alignSelf: m.sender === 'user' ? 'flex-end' : 'flex-start',
                    background: m.sender === 'user' ? '#2c221e' : '#f3eee7',
                    color: m.sender === 'user' ? '#fff' : '#1e1916',
                    padding: '8px 12px',
                    borderRadius: 12,
                    maxWidth: '82%',
                    fontSize: 13,
                  }}
                >
                  <div>{m.text}</div>
                  <div style={{ fontSize: 10, opacity: 0.65, marginTop: 4 }}>
                    {m.sender === 'admin' ? (isHi ? 'एडमिन' : 'Support') : isHi ? 'आप' : 'You'} ·{' '}
                    {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                  </div>
                </div>
              ))
            )}
          </div>

          <form onSubmit={handleSend} style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <input
              type="text"
              placeholder={isHi ? 'संदेश लिखें...' : 'Write a message...'}
              value={text}
              onChange={(e) => setText(e.target.value)}
              style={{ flex: 1 }}
            />
            <button type="submit" className="btn-primary btn-sm" disabled={sending || !text.trim()}>
              <Send size={14} /> {isHi ? 'भेजें' : 'Send'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

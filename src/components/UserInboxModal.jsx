import { useEffect, useRef, useState } from 'react';
import { ArrowLeft, Send, CheckCheck, RefreshCw } from 'lucide-react';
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
  const bottomRef = useRef(null);
  const deviceId = getOrCreateDeviceId();

  const loadMessages = async (silent = false) => {
    if (!silent) setLoading(true);
    const res = await fetchDeviceMessages(deviceId, 'user');
    if (!silent) setLoading(false);
    if (res.ok) {
      setMessages(res.messages || []);
      onReadAll?.();
    }
  };

  useEffect(() => {
    if (!isOpen) return;
    loadMessages(false);
    const timer = window.setInterval(() => loadMessages(true), 5000);
    return () => window.clearInterval(timer);
  }, [isOpen]);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length, isOpen]);

  const handleSend = async (e) => {
    e.preventDefault();
    if (!text.trim() || sending) return;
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
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="user-inbox-title"
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 1200,
        background: '#f5f1eb',
        display: 'flex',
        flexDirection: 'column',
        width: '100vw',
        height: '100dvh',
      }}
    >
      <div
        style={{
          display: 'flex',
          flexDirection: 'column',
          flex: 1,
          width: '100%',
          maxWidth: 760,
          margin: '0 auto',
          background: '#fff',
          boxShadow: '0 0 32px rgba(0,0,0,0.08)',
          height: '100%',
        }}
      >
        {/* Messenger Header */}
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 12,
            padding: '14px 16px',
            background: '#1c1614',
            color: '#fff',
            borderBottom: '1px solid rgba(255,255,255,0.08)',
          }}
        >
          <button
            type="button"
            className="icon-btn"
            onClick={onClose}
            aria-label="Back"
            style={{ color: '#fff', background: 'rgba(255,255,255,0.08)' }}
          >
            <ArrowLeft size={18} />
          </button>
          <div style={{ position: 'relative' }}>
            <div
              style={{
                width: 40,
                height: 40,
                borderRadius: '50%',
                background: 'linear-gradient(135deg, #f3d26c, #dca236)',
                color: '#1e1916',
                display: 'grid',
                placeItems: 'center',
                fontWeight: 800,
                fontSize: 16,
              }}
            >
              S
            </div>
            <span
              style={{
                position: 'absolute',
                bottom: 0,
                right: 0,
                width: 11,
                height: 11,
                borderRadius: '50%',
                background: '#2ecc71',
                border: '2px solid #1c1614',
              }}
            />
          </div>
          <div style={{ flex: 1 }}>
            <div id="user-inbox-title" style={{ fontWeight: 700, fontSize: 15 }}>
              {isHi ? 'सहायता और संदेश' : 'Studio Support'}
            </div>
            <div style={{ fontSize: 11, opacity: 0.72 }}>
              {isHi ? 'ऑनलाइन • लाइव चैट' : 'Active now • Direct private chat'}
            </div>
          </div>
          <button
            type="button"
            className="icon-btn"
            onClick={() => loadMessages(false)}
            title="Refresh"
            style={{ color: '#fff', background: 'rgba(255,255,255,0.08)' }}
          >
            <RefreshCw size={15} />
          </button>
        </div>

        {/* Chat Wallpaper / Thread */}
        <div
          style={{
            flex: 1,
            overflowY: 'auto',
            padding: '16px 14px',
            background: '#f5f1eb',
            display: 'flex',
            flexDirection: 'column',
            gap: 10,
          }}
        >
          {loading ? (
            <p style={{ fontSize: 13, opacity: 0.65, margin: 'auto' }}>
              {isHi ? 'संदेश लोड हो रहे हैं...' : 'Loading conversation...'}
            </p>
          ) : messages.length === 0 ? (
            <div style={{ margin: 'auto', textAlign: 'center', maxWidth: 260, opacity: 0.7 }}>
              <div style={{ fontSize: 28, marginBottom: 6 }}>💬</div>
              <div style={{ fontSize: 13, fontWeight: 600 }}>
                {isHi ? 'नमस्ते! हम आपकी क्या मदद कर सकते हैं?' : 'Say hello!'}
              </div>
              <div style={{ fontSize: 12, marginTop: 4 }}>
                {isHi
                  ? 'यहाँ भेजे गए संदेश केवल आपके डिवाइस पर दिखते हैं।'
                  : 'Messages here are private to your device.'}
              </div>
            </div>
          ) : (
            messages.map((m) => {
              const isMe = m.sender === 'user';
              return (
                <div
                  key={m.id}
                  style={{
                    alignSelf: isMe ? 'flex-end' : 'flex-start',
                    maxWidth: '78%',
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: isMe ? 'flex-end' : 'flex-start',
                  }}
                >
                  <div
                    style={{
                      background: isMe ? 'linear-gradient(135deg, #2c221e, #41322b)' : '#ffffff',
                      color: isMe ? '#ffffff' : '#1e1916',
                      padding: '9px 13px',
                      borderRadius: isMe ? '16px 16px 4px 16px' : '16px 16px 16px 4px',
                      boxShadow: '0 1px 2px rgba(0,0,0,0.08)',
                      fontSize: 13.5,
                      lineHeight: 1.42,
                      whiteSpace: 'pre-wrap',
                      wordBreak: 'break-word',
                    }}
                  >
                    {m.text}
                  </div>
                  <div
                    style={{
                      fontSize: 10,
                      opacity: 0.55,
                      marginTop: 3,
                      display: 'flex',
                      alignItems: 'center',
                      gap: 4,
                      padding: '0 4px',
                    }}
                  >
                    <span>
                      {new Date(m.createdAt).toLocaleTimeString([], {
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </span>
                    {isMe && <CheckCheck size={12} color="#2ecc71" />}
                  </div>
                </div>
              );
            })
          )}
          <div ref={bottomRef} />
        </div>

        {/* Pill Message Composer */}
        <form
          onSubmit={handleSend}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8,
            padding: '10px 12px',
            background: '#fff',
            borderTop: '1px solid rgba(0,0,0,0.08)',
          }}
        >
          <input
            type="text"
            placeholder={isHi ? 'संदेश लिखें...' : 'Type a message...'}
            value={text}
            onChange={(e) => setText(e.target.value)}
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
            disabled={sending || !text.trim()}
            aria-label="Send message"
            style={{
              width: 40,
              height: 40,
              borderRadius: '50%',
              border: 'none',
              background: text.trim() ? '#2c221e' : '#d5cfc7',
              color: '#fff',
              display: 'grid',
              placeItems: 'center',
              cursor: text.trim() ? 'pointer' : 'default',
              flexShrink: 0,
            }}
          >
            <Send size={16} />
          </button>
        </form>
      </div>
    </div>
  );
}

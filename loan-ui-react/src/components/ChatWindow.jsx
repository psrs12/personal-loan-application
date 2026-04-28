import React, { useRef, useEffect } from 'react';

export default function ChatWindow({ messages, loading }) {
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  return (
    <div style={styles.container} role="log" aria-live="polite" aria-label="Chat messages">
      {messages.map((msg, i) => (
        <div key={i} style={{ ...styles.bubble, ...(msg.role === 'user' ? styles.user : styles.assistant) }}>
          <span style={styles.label}>{msg.role === 'user' ? 'You' : 'Loan Assistant'}</span>
          <p style={styles.text}>{msg.content}</p>
        </div>
      ))}
      {loading && (
        <div style={{ ...styles.bubble, ...styles.assistant }}>
          <span style={styles.typing}>Typing...</span>
        </div>
      )}
      <div ref={bottomRef} />
    </div>
  );
}

const styles = {
  container: { flex: 1, overflowY: 'auto', padding: '16px', display: 'flex', flexDirection: 'column', gap: '12px' },
  bubble: { maxWidth: '75%', padding: '12px 16px', borderRadius: '12px', wordWrap: 'break-word' },
  user: { alignSelf: 'flex-end', backgroundColor: '#0066ff', color: '#fff' },
  assistant: { alignSelf: 'flex-start', backgroundColor: '#f0f0f0', color: '#333' },
  label: { fontSize: '11px', fontWeight: 600, opacity: 0.7, display: 'block', marginBottom: '4px' },
  text: { margin: 0, fontSize: '14px', lineHeight: '1.5', whiteSpace: 'pre-wrap' },
  typing: { fontSize: '13px', fontStyle: 'italic', opacity: 0.6 },
};

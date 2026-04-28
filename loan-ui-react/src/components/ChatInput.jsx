import React, { useState } from 'react';

export default function ChatInput({ onSend, disabled }) {
  const [text, setText] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!text.trim() || disabled) return;
    onSend(text.trim());
    setText('');
  };

  return (
    <form onSubmit={handleSubmit} style={styles.form}>
      <label htmlFor="chat-input" style={styles.srOnly}>Type your message</label>
      <input
        id="chat-input"
        type="text"
        value={text}
        onChange={(e) => setText(e.target.value)}
        placeholder="Type your response..."
        disabled={disabled}
        style={styles.input}
        autoComplete="off"
        aria-label="Chat message input"
      />
      <button type="submit" disabled={disabled || !text.trim()} style={styles.button} aria-label="Send message">
        Send
      </button>
    </form>
  );
}

const styles = {
  form: { display: 'flex', gap: '8px', padding: '16px', borderTop: '1px solid #e0e0e0' },
  input: { flex: 1, padding: '12px', borderRadius: '8px', border: '1px solid #ccc', fontSize: '14px', outline: 'none' },
  button: { padding: '12px 24px', borderRadius: '8px', border: 'none', backgroundColor: '#0066ff', color: '#fff', fontSize: '14px', cursor: 'pointer', fontWeight: 600 },
  srOnly: { position: 'absolute', width: '1px', height: '1px', padding: 0, margin: '-1px', overflow: 'hidden', clip: 'rect(0,0,0,0)', border: 0 },
};

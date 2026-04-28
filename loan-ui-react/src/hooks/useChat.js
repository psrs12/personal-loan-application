import { useState, useCallback } from 'react';
import { startSession, sendMessage } from '../services/mockApi';

export function useChat() {
  const [sessionId, setSessionId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const start = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await startSession('WEB');
      setSessionId(data.sessionId);
      setMessages([{ role: 'assistant', content: data.message }]);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }, []);

  const send = useCallback(async (text) => {
    if (!sessionId || !text.trim()) return;
    setMessages((prev) => [...prev, { role: 'user', content: text }]);
    setLoading(true);
    setError(null);
    try {
      const data = await sendMessage(sessionId, text);
      setMessages((prev) => [...prev, { role: 'assistant', content: data.response }]);
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  }, [sessionId]);

  return { sessionId, messages, loading, error, start, send };
}

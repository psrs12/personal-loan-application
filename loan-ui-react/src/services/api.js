const API_BASE = process.env.REACT_APP_API_URL || '';

export async function startSession(channel = 'WEB') {
  const res = await fetch(`${API_BASE}/api/v1/chat/start?channel=${channel}`, { method: 'POST' });
  if (!res.ok) throw new Error('Failed to start session');
  return res.json();
}

export async function sendMessage(sessionId, message) {
  const res = await fetch(`${API_BASE}/api/v1/chat/message`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ sessionId, message }),
  });
  if (!res.ok) throw new Error('Failed to send message');
  return res.json();
}

export async function getApplicationStatus(applicationId) {
  const res = await fetch(`${API_BASE}/api/v1/applications/${applicationId}`);
  if (!res.ok) throw new Error('Failed to get status');
  return res.json();
}

export function connectWebSocket(onMessage) {
  const wsUrl = `${window.location.protocol === 'https:' ? 'wss' : 'ws'}://${window.location.host}/ws/chat`;
  const ws = new WebSocket(wsUrl);
  ws.onmessage = (event) => onMessage(JSON.parse(event.data));
  ws.onerror = (e) => console.error('WebSocket error:', e);
  return ws;
}

import React, { useState } from 'react';
import { useChat } from './hooks/useChat';
import ChatWindow from './components/ChatWindow';
import ChatInput from './components/ChatInput';
import ApplicationTracker from './components/ApplicationTracker';

export default function App() {
  const { sessionId, messages, loading, error, start, send } = useChat();
  const [tab, setTab] = useState('apply');

  return (
    <div style={styles.app}>
      <header style={styles.header}>
        <h1 style={styles.logo}>LoanApp</h1>
        <nav style={styles.nav} role="navigation" aria-label="Main navigation">
          <button onClick={() => setTab('apply')} style={styles.tab(tab === 'apply')} aria-current={tab === 'apply' ? 'page' : undefined}>
            Apply
          </button>
          <button onClick={() => setTab('track')} style={styles.tab(tab === 'track')} aria-current={tab === 'track' ? 'page' : undefined}>
            Track
          </button>
        </nav>
      </header>

      <main style={styles.main}>
        {tab === 'apply' ? (
          <div style={styles.chatContainer}>
            {!sessionId ? (
              <div style={styles.welcome}>
                <h2 style={styles.welcomeTitle}>Personal Loan Application</h2>
                <p style={styles.welcomeText}>Apply for a personal loan through our guided chat assistant.</p>
                <button onClick={start} style={styles.startButton} disabled={loading}>
                  {loading ? 'Starting...' : 'Start Application'}
                </button>
              </div>
            ) : (
              <>
                <ChatWindow messages={messages} loading={loading} />
                <ChatInput onSend={send} disabled={loading} />
              </>
            )}
            {error && <p style={styles.error} role="alert">{error}</p>}
          </div>
        ) : (
          <ApplicationTracker />
        )}
      </main>
    </div>
  );
}

const styles = {
  app: { height: '100vh', display: 'flex', flexDirection: 'column', fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif' },
  header: { display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '12px 24px', borderBottom: '1px solid #e0e0e0', backgroundColor: '#fff' },
  logo: { margin: 0, fontSize: '20px', fontWeight: 700, color: '#0066ff' },
  nav: { display: 'flex', gap: '4px' },
  tab: (active) => ({
    padding: '8px 16px', border: 'none', borderRadius: '8px', cursor: 'pointer', fontSize: '14px', fontWeight: 500,
    backgroundColor: active ? '#0066ff' : 'transparent', color: active ? '#fff' : '#666',
  }),
  main: { flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' },
  chatContainer: { flex: 1, display: 'flex', flexDirection: 'column' },
  welcome: { flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: '16px' },
  welcomeTitle: { margin: 0, fontSize: '24px', fontWeight: 600 },
  welcomeText: { margin: 0, color: '#666', fontSize: '16px' },
  startButton: { padding: '14px 32px', borderRadius: '8px', border: 'none', backgroundColor: '#0066ff', color: '#fff', fontSize: '16px', cursor: 'pointer', fontWeight: 600 },
  error: { color: '#d32f2f', textAlign: 'center', padding: '8px' },
};

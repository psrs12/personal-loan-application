import React, { useState } from 'react';
import { getApplicationStatus } from '../services/mockApi';

const STATE_STEPS = [
  { key: 'KYC', label: 'Identity Verification' },
  { key: 'DOCUMENT', label: 'Document Review' },
  { key: 'FRAUD', label: 'Security Check' },
  { key: 'CREDIT', label: 'Credit Assessment' },
  { key: 'UNDERWRITING', label: 'Underwriting' },
  { key: 'PRICING', label: 'Offer Generation' },
];

function getStepStatus(state, stepKey) {
  const stateStr = state || '';
  if (stateStr.startsWith(stepKey) && stateStr.endsWith('_PENDING')) return 'active';
  if (stateStr.startsWith(stepKey) && stateStr.endsWith('_COMPLETED')) return 'done';
  if (['OFFER_GENERATED', 'OFFER_ACCEPTED', 'COMPLETED'].includes(stateStr) && stepKey === 'PRICING') return 'done';
  const order = STATE_STEPS.map(s => s.key);
  const currentIdx = order.findIndex(k => stateStr.startsWith(k));
  const stepIdx = order.indexOf(stepKey);
  if (currentIdx > stepIdx) return 'done';
  return 'pending';
}

export default function ApplicationTracker() {
  const [appId, setAppId] = useState('');
  const [application, setApplication] = useState(null);
  const [error, setError] = useState(null);

  const handleTrack = async (e) => {
    e.preventDefault();
    if (!appId.trim()) return;
    setError(null);
    try {
      const data = await getApplicationStatus(appId.trim());
      setApplication(data);
    } catch (err) {
      setError('Application not found');
      setApplication(null);
    }
  };

  return (
    <div style={styles.container}>
      <h2 style={styles.title}>Track Your Application</h2>
      <form onSubmit={handleTrack} style={styles.form}>
        <label htmlFor="app-id-input" style={styles.srOnly}>Application ID</label>
        <input
          id="app-id-input"
          type="text"
          value={appId}
          onChange={(e) => setAppId(e.target.value)}
          placeholder="Enter Application ID"
          style={styles.input}
          aria-label="Application ID"
        />
        <button type="submit" style={styles.button}>Track</button>
      </form>

      {error && <p style={styles.error} role="alert">{error}</p>}

      {application && (
        <div style={styles.tracker}>
          <div style={styles.statusHeader}>
            <span style={styles.statusBadge(application.state)}>{application.state}</span>
            <span style={styles.amount}>
              {application.currency} {application.requestedAmount?.toLocaleString()}
            </span>
          </div>

          <div style={styles.steps} role="list" aria-label="Application progress">
            {STATE_STEPS.map((step) => {
              const status = getStepStatus(application.state, step.key);
              return (
                <div key={step.key} style={styles.step} role="listitem">
                  <div style={styles.dot(status)} aria-hidden="true">
                    {status === 'done' ? '✓' : status === 'active' ? '●' : '○'}
                  </div>
                  <span style={styles.stepLabel(status)}>{step.label}</span>
                </div>
              );
            })}
          </div>

          {application.errorReason && (
            <p style={styles.error} role="alert">Reason: {application.errorReason}</p>
          )}
        </div>
      )}
    </div>
  );
}

const styles = {
  container: { padding: '24px' },
  title: { margin: '0 0 16px', fontSize: '18px', fontWeight: 600 },
  form: { display: 'flex', gap: '8px', marginBottom: '16px' },
  input: { flex: 1, padding: '10px', borderRadius: '8px', border: '1px solid #ccc', fontSize: '14px' },
  button: { padding: '10px 20px', borderRadius: '8px', border: 'none', backgroundColor: '#0066ff', color: '#fff', cursor: 'pointer', fontWeight: 600 },
  error: { color: '#d32f2f', fontSize: '14px' },
  tracker: { padding: '16px', backgroundColor: '#f9f9f9', borderRadius: '12px' },
  statusHeader: { display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' },
  statusBadge: (state) => ({
    padding: '4px 12px', borderRadius: '16px', fontSize: '12px', fontWeight: 600,
    backgroundColor: state === 'COMPLETED' ? '#4caf50' : state === 'REJECTED' ? '#d32f2f' : state === 'ERROR' ? '#ff9800' : '#2196f3',
    color: '#fff',
  }),
  amount: { fontSize: '16px', fontWeight: 600 },
  steps: { display: 'flex', flexDirection: 'column', gap: '12px' },
  step: { display: 'flex', alignItems: 'center', gap: '12px' },
  dot: (status) => ({
    width: '24px', height: '24px', borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '14px', fontWeight: 600,
    backgroundColor: status === 'done' ? '#4caf50' : status === 'active' ? '#2196f3' : '#e0e0e0',
    color: status === 'pending' ? '#999' : '#fff',
  }),
  stepLabel: (status) => ({
    fontSize: '14px',
    fontWeight: status === 'active' ? 600 : 400,
    color: status === 'pending' ? '#999' : '#333',
  }),
  srOnly: { position: 'absolute', width: '1px', height: '1px', padding: 0, margin: '-1px', overflow: 'hidden', clip: 'rect(0,0,0,0)', border: 0 },
};

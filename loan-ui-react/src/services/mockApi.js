const FLOW = [
  { state: 'GREETING', response: "Welcome! I'll help you apply for a personal loan. What is your full name?" },
  { state: 'COLLECTING_NAME', response: "Thanks, John Doe. How much would you like to borrow?" },
  { state: 'COLLECTING_AMOUNT', response: "What currency? (e.g., USD, EUR, GBP)" },
  { state: 'COLLECTING_CURRENCY', response: "Over how many months would you like to repay? (e.g., 12, 24, 36, 60)" },
  { state: 'COLLECTING_TENURE', response: "What is your monthly income?" },
  { state: 'COLLECTING_INCOME', response: "What is your employment type? (Salaried, Self-Employed, Business Owner, Other)" },
  { state: 'COLLECTING_EMPLOYMENT', response: `Please confirm your application details:\n- Name: John Doe\n- Amount: USD 50,000.00\n- Tenure: 36 months\n- Monthly Income: 8,500.00\n- Employment: Salaried\n\nType 'yes' to submit or 'no' to start over.` },
  { state: 'CONFIRMING', response: "Your loan application has been submitted successfully! We'll process it through our verification pipeline and notify you at each step.\n\nYour Application ID: app-demo-12345" },
];

let stepIndex = 0;
const MOCK_APP_ID = 'app-demo-12345';

const MOCK_APPLICATION_STATES = [
  { state: 'KYC_PENDING', delay: 0 },
  { state: 'KYC_COMPLETED', delay: 1 },
  { state: 'DOCUMENT_PENDING', delay: 2 },
  { state: 'DOCUMENT_COMPLETED', delay: 3 },
  { state: 'FRAUD_CHECK_PENDING', delay: 4 },
  { state: 'FRAUD_CHECK_COMPLETED', delay: 5 },
  { state: 'CREDIT_CHECK_PENDING', delay: 6 },
  { state: 'CREDIT_CHECK_COMPLETED', delay: 7 },
  { state: 'UNDERWRITING_PENDING', delay: 8 },
  { state: 'UNDERWRITING_COMPLETED', delay: 9 },
  { state: 'PRICING_PENDING', delay: 10 },
  { state: 'OFFER_GENERATED', delay: 11 },
];

let trackerCallCount = 0;

export async function startSession(channel = 'WEB') {
  await delay(500);
  stepIndex = 0;
  trackerCallCount = 0;
  const greeting = FLOW[stepIndex];
  stepIndex++;
  return { sessionId: 'mock-session-001', message: greeting.response };
}

export async function sendMessage(sessionId, message) {
  await delay(800);
  if (stepIndex >= FLOW.length) {
    return { response: "Your application has been submitted and is being processed. You'll receive updates shortly." };
  }
  const step = FLOW[stepIndex];
  stepIndex++;
  return { response: step.response };
}

export async function getApplicationStatus(applicationId) {
  await delay(600);
  const idx = Math.min(trackerCallCount, MOCK_APPLICATION_STATES.length - 1);
  trackerCallCount++;
  const current = MOCK_APPLICATION_STATES[idx];

  return {
    id: MOCK_APP_ID,
    applicantId: 'mock-session-001',
    state: current.state,
    requestedAmount: 50000,
    currency: 'USD',
    tenureMonths: 36,
    kycResult: idx >= 1 ? '{"verified":true,"riskLevel":"LOW"}' : null,
    fraudResult: idx >= 5 ? '{"fraudScore":0.12,"riskCategory":"LOW"}' : null,
    creditResult: idx >= 7 ? '{"creditScore":720,"grade":"A"}' : null,
    underwritingResult: idx >= 9 ? '{"decision":"APPROVED","approvedAmount":50000}' : null,
    pricingResult: idx >= 11 ? '{"interestRate":8.5,"monthlyEmi":1580.25}' : null,
    errorReason: null,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  };
}

export function connectWebSocket(onMessage) {
  return { close: () => {} };
}

function delay(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

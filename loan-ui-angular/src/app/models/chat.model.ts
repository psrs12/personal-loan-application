export interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}

export interface StartSessionResponse {
  sessionId: string;
  message: string;
}

export interface SendMessageResponse {
  response: string;
}

export interface LoanApplication {
  id: string;
  applicantId: string;
  state: string;
  requestedAmount: number;
  currency: string;
  tenureMonths: number;
  kycResult?: string;
  fraudResult?: string;
  creditResult?: string;
  underwritingResult?: string;
  pricingResult?: string;
  errorReason?: string;
  createdAt: string;
  updatedAt: string;
}

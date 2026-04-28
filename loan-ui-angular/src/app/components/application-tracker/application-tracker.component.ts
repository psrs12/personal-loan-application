import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatService } from '../../services/chat.service';
import { LoanApplication } from '../../models/chat.model';

interface Step { key: string; label: string; }

@Component({
  selector: 'app-application-tracker',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <h2 class="title">Track Your Application</h2>
      <form (ngSubmit)="track()" class="form">
        <label for="app-id" class="sr-only">Application ID</label>
        <input id="app-id" type="text" [(ngModel)]="appId" name="appId" placeholder="Enter Application ID" class="input" aria-label="Application ID" />
        <button type="submit" class="button">Track</button>
      </form>

      <p *ngIf="error" class="error" role="alert">{{ error }}</p>

      <div *ngIf="application" class="tracker">
        <div class="status-header">
          <span class="badge" [style.background-color]="getBadgeColor(application.state)">{{ application.state }}</span>
          <span class="amount">{{ application.currency }} {{ application.requestedAmount | number }}</span>
        </div>

        <div class="steps" role="list" aria-label="Application progress">
          <div *ngFor="let step of steps" class="step" role="listitem">
            <div class="dot" [style.background-color]="getDotColor(step.key)" [style.color]="getDotTextColor(step.key)">
              {{ getStepIcon(step.key) }}
            </div>
            <span [style.font-weight]="getStepStatus(step.key) === 'active' ? 600 : 400"
                  [style.color]="getStepStatus(step.key) === 'pending' ? '#999' : '#333'">
              {{ step.label }}
            </span>
          </div>
        </div>

        <p *ngIf="application.errorReason" class="error" role="alert">Reason: {{ application.errorReason }}</p>
      </div>
    </div>
  `,
  styles: [`
    .container { padding: 24px; }
    .title { margin: 0 0 16px; font-size: 18px; font-weight: 600; }
    .form { display: flex; gap: 8px; margin-bottom: 16px; }
    .input { flex: 1; padding: 10px; border-radius: 8px; border: 1px solid #ccc; font-size: 14px; }
    .button { padding: 10px 20px; border-radius: 8px; border: none; background-color: #0066ff; color: #fff; cursor: pointer; font-weight: 600; }
    .error { color: #d32f2f; font-size: 14px; }
    .tracker { padding: 16px; background-color: #f9f9f9; border-radius: 12px; }
    .status-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
    .badge { padding: 4px 12px; border-radius: 16px; font-size: 12px; font-weight: 600; color: #fff; }
    .amount { font-size: 16px; font-weight: 600; }
    .steps { display: flex; flex-direction: column; gap: 12px; }
    .step { display: flex; align-items: center; gap: 12px; }
    .dot { width: 24px; height: 24px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 14px; font-weight: 600; }
    .sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0,0,0,0); border: 0; }
  `],
})
export class ApplicationTrackerComponent {
  appId = '';
  application: LoanApplication | null = null;
  error: string | null = null;

  steps: Step[] = [
    { key: 'KYC', label: 'Identity Verification' },
    { key: 'DOCUMENT', label: 'Document Review' },
    { key: 'FRAUD', label: 'Security Check' },
    { key: 'CREDIT', label: 'Credit Assessment' },
    { key: 'UNDERWRITING', label: 'Underwriting' },
    { key: 'PRICING', label: 'Offer Generation' },
  ];

  constructor(private chatService: ChatService) {}

  track(): void {
    if (!this.appId.trim()) return;
    this.error = null;
    this.chatService.getApplicationStatus(this.appId.trim()).subscribe({
      next: (data) => this.application = data,
      error: () => { this.error = 'Application not found'; this.application = null; },
    });
  }

  getStepStatus(key: string): string {
    const state = this.application?.state || '';
    if (state.startsWith(key) && state.endsWith('_PENDING')) return 'active';
    if (state.startsWith(key) && state.endsWith('_COMPLETED')) return 'done';
    if (['OFFER_GENERATED', 'OFFER_ACCEPTED', 'COMPLETED'].includes(state) && key === 'PRICING') return 'done';
    const order = this.steps.map(s => s.key);
    const currentIdx = order.findIndex(k => state.startsWith(k));
    const stepIdx = order.indexOf(key);
    if (currentIdx > stepIdx) return 'done';
    return 'pending';
  }

  getStepIcon(key: string): string {
    const s = this.getStepStatus(key);
    return s === 'done' ? '✓' : s === 'active' ? '●' : '○';
  }

  getDotColor(key: string): string {
    const s = this.getStepStatus(key);
    return s === 'done' ? '#4caf50' : s === 'active' ? '#2196f3' : '#e0e0e0';
  }

  getDotTextColor(key: string): string {
    return this.getStepStatus(key) === 'pending' ? '#999' : '#fff';
  }

  getBadgeColor(state: string): string {
    if (state === 'COMPLETED') return '#4caf50';
    if (state === 'REJECTED') return '#d32f2f';
    if (state === 'ERROR') return '#ff9800';
    return '#2196f3';
  }
}

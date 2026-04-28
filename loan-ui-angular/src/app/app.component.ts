import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ChatService } from './services/chat.service';
import { ChatWindowComponent } from './components/chat-window/chat-window.component';
import { ChatInputComponent } from './components/chat-input/chat-input.component';
import { ApplicationTrackerComponent } from './components/application-tracker/application-tracker.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, ChatWindowComponent, ChatInputComponent, ApplicationTrackerComponent],
  template: `
    <div class="app">
      <header class="header">
        <h1 class="logo">LoanApp</h1>
        <nav class="nav" role="navigation" aria-label="Main navigation">
          <button (click)="tab = 'apply'" [class.active]="tab === 'apply'" [attr.aria-current]="tab === 'apply' ? 'page' : null">Apply</button>
          <button (click)="tab = 'track'" [class.active]="tab === 'track'" [attr.aria-current]="tab === 'track' ? 'page' : null">Track</button>
        </nav>
      </header>

      <main class="main">
        <ng-container *ngIf="tab === 'apply'">
          <div class="chat-container">
            <div *ngIf="!chatService.hasSession" class="welcome">
              <h2>Personal Loan Application</h2>
              <p class="subtitle">Apply for a personal loan through our guided chat assistant.</p>
              <button (click)="chatService.startSession()" class="start-btn" [disabled]="(chatService.loading$ | async)">
                {{ (chatService.loading$ | async) ? 'Starting...' : 'Start Application' }}
              </button>
            </div>

            <ng-container *ngIf="chatService.hasSession">
              <app-chat-window
                [messages]="(chatService.messages$ | async) || []"
                [loading]="(chatService.loading$ | async) || false">
              </app-chat-window>
              <app-chat-input
                (messageSent)="chatService.sendMessage($event)"
                [disabled]="(chatService.loading$ | async) || false">
              </app-chat-input>
            </ng-container>
          </div>
        </ng-container>

        <app-application-tracker *ngIf="tab === 'track'"></app-application-tracker>
      </main>
    </div>
  `,
  styles: [`
    .app { height: 100vh; display: flex; flex-direction: column; }
    .header { display: flex; align-items: center; justify-content: space-between; padding: 12px 24px; border-bottom: 1px solid #e0e0e0; background: #fff; }
    .logo { margin: 0; font-size: 20px; font-weight: 700; color: #0066ff; }
    .nav { display: flex; gap: 4px; }
    .nav button { padding: 8px 16px; border: none; border-radius: 8px; cursor: pointer; font-size: 14px; font-weight: 500; background: transparent; color: #666; }
    .nav button.active { background-color: #0066ff; color: #fff; }
    .main { flex: 1; display: flex; flex-direction: column; overflow: hidden; }
    .chat-container { flex: 1; display: flex; flex-direction: column; }
    .welcome { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 16px; }
    .welcome h2 { margin: 0; font-size: 24px; font-weight: 600; }
    .subtitle { margin: 0; color: #666; font-size: 16px; }
    .start-btn { padding: 14px 32px; border-radius: 8px; border: none; background-color: #0066ff; color: #fff; font-size: 16px; cursor: pointer; font-weight: 600; }
    .start-btn:disabled { opacity: 0.5; cursor: not-allowed; }
  `],
})
export class AppComponent {
  tab = 'apply';
  constructor(public chatService: ChatService) {}
}

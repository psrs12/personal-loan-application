import { Component, Input, ElementRef, ViewChild, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ChatMessage } from '../../models/chat.model';

@Component({
  selector: 'app-chat-window',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="chat-container" role="log" aria-live="polite" aria-label="Chat messages" #scrollContainer>
      <div *ngFor="let msg of messages" [class]="'bubble ' + msg.role">
        <span class="label">{{ msg.role === 'user' ? 'You' : 'Loan Assistant' }}</span>
        <p class="text">{{ msg.content }}</p>
      </div>
      <div *ngIf="loading" class="bubble assistant">
        <span class="typing">Typing...</span>
      </div>
    </div>
  `,
  styles: [`
    .chat-container { flex: 1; overflow-y: auto; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
    .bubble { max-width: 75%; padding: 12px 16px; border-radius: 12px; word-wrap: break-word; }
    .user { align-self: flex-end; background-color: #0066ff; color: #fff; }
    .assistant { align-self: flex-start; background-color: #f0f0f0; color: #333; }
    .label { font-size: 11px; font-weight: 600; opacity: 0.7; display: block; margin-bottom: 4px; }
    .text { margin: 0; font-size: 14px; line-height: 1.5; white-space: pre-wrap; }
    .typing { font-size: 13px; font-style: italic; opacity: 0.6; }
  `],
})
export class ChatWindowComponent implements AfterViewChecked {
  @Input() messages: ChatMessage[] = [];
  @Input() loading = false;
  @ViewChild('scrollContainer') private scrollContainer!: ElementRef;

  ngAfterViewChecked(): void {
    const el = this.scrollContainer?.nativeElement;
    if (el) el.scrollTop = el.scrollHeight;
  }
}

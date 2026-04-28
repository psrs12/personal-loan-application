import { Component, Output, EventEmitter, Input } from '@angular/core';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-chat-input',
  standalone: true,
  imports: [FormsModule],
  template: `
    <form (ngSubmit)="handleSubmit()" class="form">
      <label for="chat-input" class="sr-only">Type your message</label>
      <input
        id="chat-input"
        type="text"
        [(ngModel)]="text"
        name="message"
        placeholder="Type your response..."
        [disabled]="disabled"
        class="input"
        autocomplete="off"
        aria-label="Chat message input"
      />
      <button type="submit" [disabled]="disabled || !text.trim()" class="button" aria-label="Send message">Send</button>
    </form>
  `,
  styles: [`
    .form { display: flex; gap: 8px; padding: 16px; border-top: 1px solid #e0e0e0; }
    .input { flex: 1; padding: 12px; border-radius: 8px; border: 1px solid #ccc; font-size: 14px; outline: none; }
    .button { padding: 12px 24px; border-radius: 8px; border: none; background-color: #0066ff; color: #fff; font-size: 14px; cursor: pointer; font-weight: 600; }
    .button:disabled { opacity: 0.5; cursor: not-allowed; }
    .sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0,0,0,0); border: 0; }
  `],
})
export class ChatInputComponent {
  @Output() messageSent = new EventEmitter<string>();
  @Input() disabled = false;
  text = '';

  handleSubmit(): void {
    if (!this.text.trim() || this.disabled) return;
    this.messageSent.emit(this.text.trim());
    this.text = '';
  }
}

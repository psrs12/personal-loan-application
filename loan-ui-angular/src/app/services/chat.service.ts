import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable } from 'rxjs';
import { ChatMessage, StartSessionResponse, SendMessageResponse, LoanApplication } from '../models/chat.model';

@Injectable({ providedIn: 'root' })
export class ChatService {
  private sessionId: string | null = null;
  private messagesSubject = new BehaviorSubject<ChatMessage[]>([]);
  private loadingSubject = new BehaviorSubject<boolean>(false);

  messages$ = this.messagesSubject.asObservable();
  loading$ = this.loadingSubject.asObservable();

  constructor(private http: HttpClient) {}

  startSession(): void {
    this.loadingSubject.next(true);
    this.http.post<StartSessionResponse>('/api/v1/chat/start?channel=WEB', {}).subscribe({
      next: (res) => {
        this.sessionId = res.sessionId;
        this.messagesSubject.next([{ role: 'assistant', content: res.message }]);
        this.loadingSubject.next(false);
      },
      error: () => this.loadingSubject.next(false),
    });
  }

  sendMessage(text: string): void {
    if (!this.sessionId || !text.trim()) return;

    const current = this.messagesSubject.value;
    this.messagesSubject.next([...current, { role: 'user', content: text }]);
    this.loadingSubject.next(true);

    this.http.post<SendMessageResponse>('/api/v1/chat/message', {
      sessionId: this.sessionId, message: text,
    }).subscribe({
      next: (res) => {
        const msgs = this.messagesSubject.value;
        this.messagesSubject.next([...msgs, { role: 'assistant', content: res.response }]);
        this.loadingSubject.next(false);
      },
      error: () => this.loadingSubject.next(false),
    });
  }

  getApplicationStatus(id: string): Observable<LoanApplication> {
    return this.http.get<LoanApplication>(`/api/v1/applications/${id}`);
  }

  get hasSession(): boolean {
    return this.sessionId !== null;
  }
}

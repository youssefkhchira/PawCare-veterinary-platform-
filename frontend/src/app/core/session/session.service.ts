import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface UserSession {
  id: string;
  email: string;
  name: string;
  role: 'ADMIN' | 'VETERINARIAN';
  subscriptionStatus: string;
}

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);

  getCurrentSession(): Observable<UserSession> {
    return this.http.get<UserSession>('/api/session');
  }
}

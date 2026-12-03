import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  getPublicConfig(): Observable<{ googleSignInEnabled: boolean }> {
    return this.http.get<{ googleSignInEnabled: boolean }>('/api/config');
  }

  initializeCsrf(): Observable<{ token: string }> {
    return this.http.get<{ token: string }>('/api/csrf');
  }

  signIn(email: string, password: string): Observable<string> {
    const body = new HttpParams().set('email', email.trim()).set('password', password);
    return this.http.post('/login/email', body.toString(), {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      responseType: 'text',
    });
  }

  register(name: string, email: string, password: string): Observable<{
    message: string;
    verificationUrl?: string | null;
  }> {
    return this.http.post<{ message: string; verificationUrl?: string | null }>('/api/auth/register', {
      name: name.trim(),
      email: email.trim(),
      password,
    });
  }

  verifyEmail(token: string): Observable<void> {
    return this.http.post<void>('/api/auth/verify-email', { token });
  }

  signOut(): Observable<void> {
    return this.http.post<void>('/logout', null);
  }
}

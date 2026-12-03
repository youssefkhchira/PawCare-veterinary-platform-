import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { AuthService } from './core/auth/auth.service';

@Component({
  selector: 'app-verify-email-page',
  imports: [RouterLink],
  template: `
    <main class="verify-layout">
      <section class="verify-card">
        <a class="verify-brand" routerLink="/login">pawcare</a>
        @if (verifying()) {
          <h1>Verifying your email…</h1>
          <p>Just a moment while we securely confirm your address.</p>
        } @else if (verified()) {
          <h1>Your email is verified</h1>
          <p>Your PawCare account is ready. Sign in with your email and password to continue.</p>
          <a class="verify-action" routerLink="/login">Go to sign in →</a>
        } @else {
          <h1>We couldn’t verify that link</h1>
          <p>{{ error() }}</p>
          <a class="verify-action" routerLink="/login">Back to sign in →</a>
        }
      </section>
    </main>
  `,
  styles: [`
    :host { display: block; min-height: 100vh; background: #fbfaff; color: #302544; }
    .verify-layout { min-height: 100vh; display: grid; place-items: center; padding: 24px; }
    .verify-card { width: min(100%, 480px); padding: 40px; border: 1px solid #e7e0f5; border-radius: 16px; background: #fff; box-shadow: 0 20px 60px rgb(75 48 129 / 10%); }
    .verify-brand { display: inline-block; margin-bottom: 30px; color: #6245a0; font: 800 24px Manrope, sans-serif; }
    h1 { margin: 0 0 12px; font: 700 30px Manrope, sans-serif; letter-spacing: -1px; }
    p { margin: 0; color: #736b7e; font-size: 16px; line-height: 1.6; }
    .verify-action { display: inline-flex; margin-top: 24px; padding: 14px 18px; border-radius: 8px; color: white; background: #6846b5; font-weight: 700; }
    @media (max-width: 520px) { .verify-card { padding: 28px 22px; } h1 { font-size: 26px; } }
  `],
})
export class VerifyEmailPage {
  private readonly auth = inject(AuthService);
  protected readonly verifying = signal(true);
  protected readonly verified = signal(false);
  protected readonly error = signal('This link may have expired or already been used.');

  constructor(route: ActivatedRoute) {
    const token = route.snapshot.queryParamMap.get('token');
    if (!token) {
      this.verifying.set(false);
      return;
    }
    this.auth.initializeCsrf().pipe(
      switchMap(() => this.auth.verifyEmail(token)),
    ).subscribe({
      next: () => {
        this.verifying.set(false);
        this.verified.set(true);
      },
      error: () => this.verifying.set(false),
    });
  }
}

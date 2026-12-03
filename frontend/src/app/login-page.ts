import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from './core/auth/auth.service';

@Component({
  selector: 'app-login-page',
  imports: [FormsModule, RouterLink],
  templateUrl: './login-page.html',
  styleUrl: './login-page.scss',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  protected readonly googleLoginUrl = '/oauth2/authorization/google';
  protected readonly googleLoginEnabled = signal(false);
  protected readonly mode = signal<'signin' | 'register'>('signin');
  protected readonly name = signal('');
  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly error = signal('');
  protected readonly registrationMessage = signal('');
  protected readonly registrationComplete = signal(false);
  protected readonly registeredEmail = signal('');
  protected readonly verificationUrl = signal('');
  protected readonly loading = signal(false);

  constructor() {
    this.auth.getPublicConfig().subscribe({
      next: (config) => this.googleLoginEnabled.set(config.googleSignInEnabled),
    });
    this.auth.initializeCsrf().subscribe({
      error: () => this.error.set('Could not initialize secure sign-in. Please refresh the page.'),
    });
  }

  protected submit(): void {
    this.error.set('');
    this.registrationMessage.set('');
    this.loading.set(true);

    if (this.mode() === 'register') {
      this.register();
      return;
    }

    this.auth.signIn(this.email(), this.password()).subscribe({
      next: () => (window.location.href = '/dashboard'),
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        if (error.status === 401) {
          this.error.set('The email address or password is incorrect.');
        } else if (error.status === 403) {
          this.error.set('Please verify your email address before signing in.');
        } else {
          this.error.set('Sign-in is unavailable right now. Please try again.');
        }
      },
    });
  }

  protected toggleMode(): void {
    this.mode.update((mode) => mode === 'signin' ? 'register' : 'signin');
    this.error.set('');
    this.registrationMessage.set('');
    this.registrationComplete.set(false);
    this.verificationUrl.set('');
  }

  protected backToSignIn(): void {
    this.mode.set('signin');
    this.error.set('');
    this.registrationMessage.set('');
    this.registrationComplete.set(false);
    this.verificationUrl.set('');
  }

  private register(): void {
    this.auth.register(this.name(), this.email(), this.password()).subscribe({
      next: (response) => {
        this.loading.set(false);
        this.registeredEmail.set(this.email().trim());
        this.registrationMessage.set(response.message);
        this.verificationUrl.set(response.verificationUrl ?? '');
        this.registrationComplete.set(true);
        this.password.set('');
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        if (error.status === 409) {
          this.error.set('This email cannot be registered. If you already have an account or are the administrator, sign in instead.');
        } else if (error.status === 400) {
          this.error.set('Please check your name, email, and password. Passwords must be at least 12 characters.');
        } else {
          this.error.set('Account creation is unavailable right now. Please try again later.');
        }
      },
    });
  }
}

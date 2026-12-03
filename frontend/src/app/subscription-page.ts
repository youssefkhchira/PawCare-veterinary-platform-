import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { BillingApiService } from './billing/billing-api.service';

@Component({
  selector: 'app-subscription-page',
  imports: [RouterLink],
  templateUrl: './subscription-page.html',
  styleUrl: './subscription-page.scss',
})
export class SubscriptionPage {
  private readonly auth = inject(AuthService);
  private readonly billing = inject(BillingApiService);
  protected readonly error = signal('');
  protected readonly loading = signal(false);

  constructor() {
    this.auth.initializeCsrf().subscribe({
      error: () => this.error.set('Could not prepare secure checkout. Please sign in again.'),
    });
  }

  protected subscribe(): void {
    this.loading.set(true);
    this.error.set('');
    this.billing.createCheckout().subscribe({
      next: ({ checkoutUrl }) => (window.location.href = checkoutUrl),
      error: () => {
        this.loading.set(false);
        this.error.set('Subscription checkout is unavailable right now. Please try again or contact your administrator.');
      },
    });
  }
}

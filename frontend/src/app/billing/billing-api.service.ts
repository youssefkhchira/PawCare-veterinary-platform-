import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface CheckoutSession {
  checkoutUrl: string;
}

@Injectable({ providedIn: 'root' })
export class BillingApiService {
  private readonly http = inject(HttpClient);

  createCheckout(): Observable<CheckoutSession> {
    return this.http.post<CheckoutSession>('/api/billing/checkout', {});
  }
}

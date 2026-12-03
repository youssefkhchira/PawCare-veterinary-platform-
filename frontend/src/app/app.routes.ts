import { Routes } from '@angular/router';
import { LoginPage } from './login-page';
import { sessionGuard } from './session-guard';
import { SubscriptionPage } from './subscription-page';
import { VerifyEmailPage } from './verify-email-page';
import { WorkspacePage } from './workspace-page';

export const routes: Routes = [
  { path: 'login', component: LoginPage },
  { path: 'verify-email', component: VerifyEmailPage },
  { path: 'subscription', component: SubscriptionPage, canActivate: [sessionGuard] },
  { path: 'dashboard', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'dashboard' } },
  { path: 'appointments', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'appointments' } },
  { path: 'patients', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'patients' } },
  { path: 'records', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'records' } },
  { path: 'billing', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'billing' } },
  { path: 'inventory', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'inventory' } },
  { path: 'reports', component: WorkspacePage, canActivate: [sessionGuard], data: { page: 'reports' } },
  { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
  { path: '**', redirectTo: 'dashboard' },
];

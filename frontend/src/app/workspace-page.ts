import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink, RouterLinkActive } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { AuthService } from './core/auth/auth.service';
import { SessionService } from './core/session/session.service';
import { PracticeRecordApiService } from './records/practice-record-api.service';
import { PracticeRecord } from './records/practice-record';

interface PageDefinition {
  title: string;
  subtitle: string;
  action: string;
  columns: [string, string, string, string];
  rows: PracticeRecord[];
}

const pageDefinitions: Record<string, PageDefinition> = {
  appointments: {
    title: 'Appointments',
    subtitle: 'Keep your day running smoothly.',
    action: 'New appointment',
    columns: ['PATIENT', 'VISIT', 'TIME', 'STATUS'],
    rows: [
      { name: 'Milo Parker', detail: 'Golden Retriever · Emma Parker', status: 'Confirmed', meta: '09:30 AM' },
      { name: 'Luna Chen', detail: 'Domestic Shorthair · David Chen', status: 'Checked in', meta: '10:15 AM' },
      { name: 'Biscuit Johnson', detail: 'Beagle · Maya Johnson', status: 'Confirmed', meta: '11:00 AM' },
      { name: 'Cleo Williams', detail: 'Persian · Olivia Williams', status: 'Follow-up', meta: '01:30 PM' },
      { name: 'Archie Brown', detail: 'Border Collie · Noah Brown', status: 'Confirmed', meta: '02:45 PM' },
    ],
  },
  patients: {
    title: 'Patients & clients',
    subtitle: 'The people and pets who make your practice.',
    action: 'Add patient',
    columns: ['PATIENT', 'OWNER', 'LAST VISIT', 'STATUS'],
    rows: [
      { name: 'Milo Parker', detail: 'Golden Retriever · 4 yrs', status: 'Active', meta: 'Today' },
      { name: 'Luna Chen', detail: 'Domestic Shorthair · 2 yrs', status: 'Active', meta: 'Today' },
      { name: 'Biscuit Johnson', detail: 'Beagle · 7 yrs', status: 'Active', meta: 'Today' },
      { name: 'Cleo Williams', detail: 'Persian · 5 yrs', status: 'Active', meta: 'Mar 08' },
      { name: 'Archie Brown', detail: 'Border Collie · 3 yrs', status: 'Follow-up', meta: 'Mar 02' },
    ],
  },
  records: {
    title: 'Medical records',
    subtitle: 'A complete history for every patient.',
    action: 'New visit note',
    columns: ['PATIENT', 'RECORD TYPE', 'VETERINARIAN', 'UPDATED'],
    rows: [
      { name: 'Milo Parker', detail: 'Annual wellness exam', status: 'Dr. Sarah Chen', meta: 'Today, 9:42 AM' },
      { name: 'Luna Chen', detail: 'Vaccination · FVRCP', status: 'Dr. Sarah Chen', meta: 'Today, 10:28 AM' },
      { name: 'Cleo Williams', detail: 'Dental follow-up', status: 'Dr. Alex Rivera', meta: 'Mar 08, 2:10 PM' },
      { name: 'Archie Brown', detail: 'Skin allergy review', status: 'Dr. Alex Rivera', meta: 'Mar 02, 11:35 AM' },
    ],
  },
  billing: {
    title: 'Billing',
    subtitle: 'Invoices, payments, and a healthier bottom line.',
    action: 'Create invoice',
    columns: ['INVOICE', 'CLIENT', 'AMOUNT', 'STATUS'],
    rows: [
      { name: 'INV-2048', detail: 'Emma Parker · Mar 14', status: '$128.00', meta: 'Paid' },
      { name: 'INV-2047', detail: 'David Chen · Mar 14', status: '$86.50', meta: 'Due today' },
      { name: 'INV-2046', detail: 'Maya Johnson · Mar 13', status: '$214.00', meta: 'Paid' },
      { name: 'INV-2045', detail: 'Olivia Williams · Mar 12', status: '$56.00', meta: 'Overdue' },
    ],
  },
  inventory: {
    title: 'Inventory',
    subtitle: 'Know what you have. Reorder before you run out.',
    action: 'Add item',
    columns: ['ITEM', 'CATEGORY', 'IN STOCK', 'STATUS'],
    rows: [
      { name: 'NexGard Chewables', detail: 'NDC-041 · 68 mg', status: '24 units', meta: 'In stock' },
      { name: 'Rabies Vaccine', detail: 'Biologics · 1 year', status: '8 doses', meta: 'Low stock' },
      { name: 'Hill’s Prescription Diet', detail: 'Canine · Digestive care', status: '31 bags', meta: 'In stock' },
      { name: 'FVRCP Vaccine', detail: 'Biologics · 3 year', status: '4 doses', meta: 'Low stock' },
    ],
  },
  reports: {
    title: 'Reports',
    subtitle: 'A clearer picture of how your practice is doing.',
    action: 'Export report',
    columns: ['REPORT', 'PERIOD', 'UPDATED', ''],
    rows: [
      { name: 'Practice overview', detail: 'Appointments, revenue, retention', status: 'This month', meta: 'Ready' },
      { name: 'Revenue summary', detail: 'Payments and outstanding invoices', status: 'This month', meta: 'Ready' },
      { name: 'Patient activity', detail: 'New patients and return visits', status: 'Last 30 days', meta: 'Ready' },
    ],
  },
};

@Component({
  selector: 'app-workspace-page',
  imports: [RouterLink, RouterLinkActive, FormsModule],
  templateUrl: './workspace-page.html',
  styleUrl: './workspace-page.scss',
})
export class WorkspacePage {
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly sessions = inject(SessionService);
  private readonly recordsApi = inject(PracticeRecordApiService);
  protected readonly pageKey = signal('dashboard');
  protected readonly search = signal('');
  protected readonly showModal = signal(false);
  protected readonly saveError = signal('');
  protected readonly dataError = signal('');
  protected readonly logoutError = signal('');
  protected readonly newName = signal('');
  protected readonly newDetail = signal('');
  protected readonly profileName = signal('Dr. Sarah Chen');
  protected readonly profileInitials = signal('SC');
  protected readonly profileRole = signal('Veterinarian');
  protected readonly greetingName = computed(() => this.profileName().replace(/^Dr\.\s*/i, '').split(/\s+/)[0]);
  protected readonly rows = signal<Record<string, PracticeRecord[]>>({ reports: pageDefinitions['reports'].rows });
  protected readonly currentPage = computed(() => pageDefinitions[this.pageKey()]);
  protected readonly visibleRows = computed(() => {
    const definition = this.currentPage();
    if (!definition) return [];
    const query = this.search().trim().toLowerCase();
    const currentRows = this.rows()[this.pageKey()] ?? [];
    return query
      ? currentRows.filter((row) => `${row.name} ${row.detail} ${row.status} ${row.meta}`.toLowerCase().includes(query))
      : currentRows;
  });
  protected readonly today = new Intl.DateTimeFormat('en', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
  }).format(new Date());
  protected readonly navigation = [
    { label: 'Overview', path: '/dashboard', icon: '⌂', key: 'dashboard' },
    { label: 'Appointments', path: '/appointments', icon: '◷', key: 'appointments', badge: '5' },
    { label: 'Patients', path: '/patients', icon: '♡', key: 'patients' },
    { label: 'Medical records', path: '/records', icon: '▤', key: 'records' },
    { label: 'Billing', path: '/billing', icon: '＄', key: 'billing' },
    { label: 'Inventory', path: '/inventory', icon: '◈', key: 'inventory' },
    { label: 'Reports', path: '/reports', icon: '▥', key: 'reports' },
  ];

  constructor() {
    this.route.data.subscribe((data) => {
      const key = String(data['page'] ?? 'dashboard');
      this.pageKey.set(key);
      if (key !== 'dashboard' && key !== 'reports') this.loadRecords(key);
    });
    this.sessions.getCurrentSession().subscribe({
      next: (session) => {
        this.profileName.set(session.name);
        const displayName = session.name.replace(/^Dr\.\s*/i, '');
        this.profileInitials.set(displayName.split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase());
        this.profileRole.set(session.role === 'ADMIN' ? 'Administrator' : 'Veterinarian');
      },
    });
    this.auth.initializeCsrf().subscribe({
      error: () => this.logoutError.set('Secure sign-out could not be initialized. Refresh and try again.'),
    });
  }

  protected openCreate(): void {
    if (this.pageKey() === 'reports') {
      window.print();
      return;
    }
    this.newName.set('');
    this.newDetail.set('');
    this.saveError.set('');
    this.showModal.set(true);
  }

  protected saveRecord(): void {
    const name = this.newName().trim();
    if (!name) {
      this.saveError.set('Please enter a name before saving.');
      return;
    }
    const key = this.pageKey();
    const definition = pageDefinitions[key];
    if (!definition) return;
    const record = {
      name,
      detail: this.newDetail().trim() || 'Added just now',
      status: key === 'billing' ? '$0.00' : 'New',
      meta: key === 'appointments' ? 'Unscheduled' : 'Just now',
    };
    this.recordsApi.create(key, record).subscribe({
      next: (row) => {
        this.rows.update((allRows) => ({ ...allRows, [key]: [row, ...(allRows[key] ?? [])] }));
        this.showModal.set(false);
      },
      error: () => this.saveError.set('Could not save this item. Please try again.'),
    });
  }

  protected deleteRecord(row: PracticeRecord): void {
    if (!row.id) return;
    const key = this.pageKey();
    this.recordsApi.delete(key, row.id).subscribe({
      next: () => this.rows.update((allRows) => ({
        ...allRows,
        [key]: (allRows[key] ?? []).filter((item) => item.id !== row.id),
      })),
      error: () => this.dataError.set('Could not delete this record. Please refresh and try again.'),
    });
  }

  private loadRecords(key: string): void {
    this.dataError.set('');
    this.recordsApi.list(key).subscribe({
      next: (rows) => this.rows.update((allRows) => ({ ...allRows, [key]: rows })),
      error: () => this.dataError.set('Could not load these records. Please refresh and try again.'),
    });
  }

  protected logout(): void {
    this.auth.signOut().subscribe({
      next: () => (window.location.href = '/login'),
      error: () => this.logoutError.set('Sign-out failed. Check your connection and try again.'),
    });
  }
}

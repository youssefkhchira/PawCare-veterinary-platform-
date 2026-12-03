import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LoginPage } from './login-page';

describe('LoginPage', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('submits the email address and password to Spring Security', async () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    http.expectOne('/api/config').flush({ googleSignInEnabled: false });
    http.expectOne('/api/csrf').flush({ token: 'csrf-token' });
    fixture.detectChanges();
    await fixture.whenStable();

    const email = fixture.nativeElement.querySelector('input[name=email]') as HTMLInputElement;
    const password = fixture.nativeElement.querySelector('input[name=password]') as HTMLInputElement;
    email.value = 'vet@example.com';
    email.dispatchEvent(new Event('input', { bubbles: true }));
    password.value = 'secure-password-123';
    password.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.nativeElement.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );

    const request = http.expectOne('/login/email');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBe('email=vet@example.com&password=secure-password-123');
    request.flush('', { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('The email address or password is incorrect.');
  });

  it('creates an account and shows the email verification guidance', async () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    http.expectOne('/api/config').flush({ googleSignInEnabled: false });
    http.expectOne('/api/csrf').flush({ token: 'csrf-token' });
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('.mode-toggle').click();
    fixture.detectChanges();
    await fixture.whenStable();

    const name = fixture.nativeElement.querySelector('input[name=name]') as HTMLInputElement;
    const email = fixture.nativeElement.querySelector('input[name=email]') as HTMLInputElement;
    const password = fixture.nativeElement.querySelector('input[name=password]') as HTMLInputElement;
    name.value = 'Dr. Alex Morgan';
    name.dispatchEvent(new Event('input', { bubbles: true }));
    email.value = 'alex@example.com';
    email.dispatchEvent(new Event('input', { bubbles: true }));
    password.value = 'a-secure-password-123';
    password.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.nativeElement.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );

    const request = http.expectOne('/api/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Dr. Alex Morgan',
      email: 'alex@example.com',
      password: 'a-secure-password-123',
    });
    request.flush({
      message: 'Account created. Open the verification link to confirm your email.',
      verificationUrl: 'http://localhost:4200/verify-email?token=local-token',
    }, { status: 202, statusText: 'Accepted' });
    fixture.detectChanges();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Open the verification link');
    expect(fixture.nativeElement.querySelector('.verification-link').getAttribute('href'))
      .toBe('http://localhost:4200/verify-email?token=local-token');
    expect(fixture.nativeElement.querySelector('[role=status]')).not.toBeNull();
  });

  it('explains when an account already exists for the registration email', async () => {
    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    http.expectOne('/api/config').flush({ googleSignInEnabled: false });
    http.expectOne('/api/csrf').flush({ token: 'csrf-token' });
    fixture.detectChanges();
    await fixture.whenStable();

    fixture.nativeElement.querySelector('.mode-toggle').click();
    fixture.detectChanges();

    const name = fixture.nativeElement.querySelector('input[name=name]') as HTMLInputElement;
    const email = fixture.nativeElement.querySelector('input[name=email]') as HTMLInputElement;
    const password = fixture.nativeElement.querySelector('input[name=password]') as HTMLInputElement;
    name.value = 'Dr. Alex Morgan';
    name.dispatchEvent(new Event('input', { bubbles: true }));
    email.value = 'alex@example.com';
    email.dispatchEvent(new Event('input', { bubbles: true }));
    password.value = 'a-secure-password-123';
    password.dispatchEvent(new Event('input', { bubbles: true }));
    fixture.detectChanges();
    fixture.nativeElement.querySelector('form').dispatchEvent(
      new Event('submit', { bubbles: true, cancelable: true }),
    );

    http.expectOne('/api/auth/register').flush(
      { message: 'An account with this email already exists.' },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('This email cannot be registered.');
  });
});

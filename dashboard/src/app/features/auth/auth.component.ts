import { Component, DestroyRef, ElementRef, inject, ViewChild } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { combineLatest, finalize, Observable, Subject, takeUntil } from 'rxjs';
import { ApiResponse, AuthService, authErrorMessage } from '../../core/auth.service';
import { IconComponent } from '../../shared/icon.component';
import { PreviewComponent } from './preview.component';

type Mode = 'login' | 'register' | 'verify' | 'resend' | 'help';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, IconComponent, PreviewComponent],
  templateUrl: './auth.component.html'
})
export class AuthComponent {
  @ViewChild('resendDialog') private resendDialog?: ElementRef<HTMLDialogElement>;
  @ViewChild('googleDemoDialog') private googleDemoDialog?: ElementRef<HTMLDialogElement>;
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroy = inject(DestroyRef);
  private readonly routeChanged = new Subject<void>();

  readonly form = this.fb.nonNullable.group({
    firstName: [''],
    lastName: [''],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', [Validators.required]],
    token: ['']
  });
  mode: Mode = 'login';
  showPassword = false;
  busy = false;
  error = '';
  notice = '';
  verified = false;
  registrationComplete = false;
  verificationEmail = '';
  pendingResendEmail = '';

  constructor() {
    this.form.controls.email.valueChanges.pipe(takeUntilDestroyed(this.destroy)).subscribe(email => {
      if (this.mode === 'login' && this.verificationEmail && email.trim() !== this.verificationEmail) {
        this.verificationEmail = '';
        this.pendingResendEmail = '';
        this.resendDialog?.nativeElement.close();
        this.googleDemoDialog?.nativeElement.close();
        this.error = '';
        this.notice = '';
      }
    });
    combineLatest([this.route.data, this.route.queryParamMap])
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe(([data, query]) => {
        this.routeChanged.next();
        this.mode = data['mode'] as Mode;
        this.error = '';
        this.notice = '';
        this.verified = false;
        this.registrationComplete = false;
        this.verificationEmail = '';
        this.showPassword = false;
        this.form.reset();
        if (this.mode === 'verify') this.form.controls.token.setValue(query.get('token') || '');
        this.form.controls.password.setValidators(this.mode === 'register'
          ? [Validators.required, Validators.minLength(8), Validators.maxLength(72)]
          : [Validators.required]);
        this.form.controls.password.updateValueAndValidity();
      });
  }

  get title(): string {
    if (this.registrationComplete) return 'Check your email';
    return {
      login: 'Welcome to Job Tracker',
      register: 'Create your account',
      verify: 'Verify your email',
      resend: 'Resend verification',
      help: 'Having trouble signing in?'
    }[this.mode];
  }

  get subtitle(): string {
    if (this.registrationComplete) return 'Your account has been created.';
    return {
      login: 'Sign in to keep your job search organized.',
      register: 'Start tracking your applications and resumes.',
      verify: 'Confirm your email address to activate your account.',
      resend: 'Enter your email to receive a new verification link.',
      help: 'Check your email and password, then try signing in again.'
    }[this.mode];
  }

  get showLoginResend(): boolean {
    return this.mode === 'login' && !!this.verificationEmail &&
      this.form.controls.email.value.trim() === this.verificationEmail;
  }

  openGoogleDemo(): void {
    this.googleDemoDialog?.nativeElement.showModal();
  }

  closeGoogleDemo(): void {
    this.googleDemoDialog?.nativeElement.close();
  }

  requestResend(email = this.verificationEmail): void {
    if (this.busy || !email) return;
    this.pendingResendEmail = email;
    this.resendDialog?.nativeElement.showModal();
  }

  cancelResend(): void {
    this.pendingResendEmail = '';
    this.resendDialog?.nativeElement.close();
  }

  confirmResend(): void {
    const email = this.pendingResendEmail;
    if (this.busy || !email) return;
    this.cancelResend();
    this.busy = true;
    this.error = '';
    this.notice = '';
    this.auth.resend(email)
      .pipe(takeUntil(this.routeChanged), finalize(() => this.busy = false), takeUntilDestroyed(this.destroy))
      .subscribe({
        next: response => this.notice = response.message || 'A new verification email has been sent.',
        error: err => this.error = authErrorMessage(err)
      });
  }

  invalid(field: 'email' | 'password' | 'token' | 'firstName' | 'lastName'): boolean {
    const control = this.form.controls[field];
    return control.invalid && control.touched;
  }

  submit(): void {
    if (this.busy) return;
    this.error = '';
    this.notice = '';
    this.verificationEmail = '';
    const fields = this.mode === 'register' ? ['email', 'password'] as const
      : this.mode === 'login' ? ['email', 'password'] as const
      : this.mode === 'resend' ? ['email'] as const : [];
    for (const field of fields) this.form.controls[field].markAsTouched();
    if (fields.some(field => this.form.controls[field].invalid)) return;
    const value = this.form.getRawValue();
    const email = value.email.trim();
    if (this.mode === 'help') return;
    if (this.mode === 'resend') {
      this.requestResend(email);
      return;
    }
    if (this.mode === 'verify' && !value.token.trim()) {
      this.error = 'This link is missing its verification token. Request a new link.';
      return;
    }
    this.busy = true;
    const request: Observable<ApiResponse<unknown>> = this.mode === 'login' ? this.auth.login(email, value.password)
      : this.mode === 'register' ? this.auth.register({
        firstName: value.firstName.trim(), lastName: value.lastName.trim(), email, password: value.password
      })
      : this.auth.verify(value.token);
    request.pipe(takeUntil(this.routeChanged), finalize(() => this.busy = false), takeUntilDestroyed(this.destroy)).subscribe({
      next: response => {
        if (this.mode === 'login') {
          void this.router.navigate(['/home']);
        } else if (this.mode === 'verify') {
          this.verified = true;
          this.notice = response.message || 'Email verified. You can now sign in.';
        } else if (this.mode === 'register') {
          this.registrationComplete = true;
          this.verificationEmail = email;
          this.form.controls.password.reset();
          this.notice = response.message || 'A verification email has been sent. Check your inbox.';
        } else {
          this.notice = response.message || 'Check your inbox for a verification link.';
        }
      },
      error: err => {
        this.error = authErrorMessage(err);
        if (this.mode === 'login' && err instanceof HttpErrorResponse &&
          err.status === 422 && /verify your email/i.test(this.error)) {
          this.verificationEmail = email;
        }
      }
    });
  }
}

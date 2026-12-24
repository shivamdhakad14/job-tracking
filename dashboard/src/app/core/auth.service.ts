import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  detail?: string;
  errors?: Record<string, string>;
  data?: T;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  userId: string;
  email: string;
}

export interface RegisterRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly base = '/api/v1/auth';
  readonly account = signal<AuthResponse | null>(null);

  login(email: string, password: string): Observable<ApiResponse<AuthResponse>> {
    return this.http.post<ApiResponse<AuthResponse>>(this.base + '/login', { email, password })
      .pipe(tap(response => {
        if (response.data) this.account.set(response.data);
      }));
  }

  register(request: RegisterRequest): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(this.base + '/register', request);
  }

  verify(token: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(this.base + '/verify', null, {
      params: new HttpParams().set('token', token)
    });
  }

  resend(email: string): Observable<ApiResponse<void>> {
    return this.http.post<ApiResponse<void>>(this.base + '/resend-verification', null, {
      params: new HttpParams().set('email', email)
    });
  }

  signOut(): void {
    this.account.set(null);
  }
}

export function authErrorMessage(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Something went wrong. Please try again.';
  if (error.status === 0) return 'Cannot connect to the server. Please try again shortly.';
  const body = error.error as Partial<ApiResponse<unknown>> | null;
  if (body && typeof body === 'object') {
    if (body.errors && Object.keys(body.errors).length) return Object.values(body.errors).join(' ');
    return body.message || body.detail || 'Something went wrong. Please try again.';
  }
  return 'Something went wrong. Please try again.';
}

import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  template: `
    <main class="home-page">
      <div class="home-card">
        <div class="brand-mark" aria-hidden="true">JT</div>
        <p class="eyebrow">JOB TRACKER</p>
        <h1>Welcome to your workspace</h1>
        <p>Your account is signed in as <strong>{{ auth.account()?.email }}</strong>.</p>
        <p class="muted">Application and resume tools will appear here when those features are available.</p>
        <button class="primary-button" (click)="signOut()">Sign out</button>
      </div>
    </main>
  `
})
export class HomeComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  constructor() {
    if (!this.auth.account()) void this.router.navigate(['/login']);
  }

  signOut(): void {
    this.auth.signOut();
    void this.router.navigate(['/login']);
  }
}

import { Routes } from '@angular/router';
import { AuthComponent } from './features/auth/auth.component';
import { HomeComponent } from './features/applications/home.component';

export const routes: Routes = [
  { path: 'login', component: AuthComponent, data: { mode: 'login' } },
  { path: 'register', component: AuthComponent, data: { mode: 'register' } },
  { path: 'verify-email', component: AuthComponent, data: { mode: 'verify' } },
  { path: 'resend-verification', component: AuthComponent, data: { mode: 'resend' } },
  { path: 'help', component: AuthComponent, data: { mode: 'help' } },
  { path: 'home', component: HomeComponent },
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: '**', redirectTo: 'login' }
];

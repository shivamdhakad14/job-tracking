import { CommonModule } from '@angular/common';
import { Component, ElementRef, ViewChild, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { IconComponent } from '../../shared/icon.component';

type Status = 'Saved' | 'Applied' | 'Interviewing' | 'Offer' | 'Rejected';
type Page = 'Dashboard' | 'Applications' | 'Interviews' | 'Resume vault' | 'Insights' | 'Settings';
interface Application {
  id: number;
  company: string;
  role: string;
  status: Status;
  appliedAt: string;
  interviewAt: string;
}
interface ResumeFile { name: string; url: string; size: number }

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css'
})
export class HomeComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  @ViewChild('applicationDialog') private dialog?: ElementRef<HTMLDialogElement>;
  readonly statuses: Status[] = ['Saved', 'Applied', 'Interviewing', 'Offer', 'Rejected'];
  readonly navigation: { label: string; items: { page: Page; icon: string }[] }[] = [
    { label: 'Workspace', items: [
      { page: 'Dashboard', icon: 'grid' }, { page: 'Applications', icon: 'briefcase' },
      { page: 'Interviews', icon: 'calendar' }
    ] },
    { label: 'Career assets', items: [{ page: 'Resume vault', icon: 'file' }] },
    { label: 'Reports', items: [{ page: 'Insights', icon: 'chart' }] },
    { label: 'Account', items: [{ page: 'Settings', icon: 'settings' }] }
  ];
  page: Page = 'Dashboard';
  collapsed = window.matchMedia('(max-width: 760px)').matches;
  readonly closedGroups = new Set<string>();
  query = '';
  statusFilter = 'All statuses';
  companyQuery = '';
  sessionTab: 'Upcoming' | 'Past' | 'All' = 'Upcoming';
  pageIndex = 0;
  readonly pageSize = 8;
  readonly resumes: ResumeFile[] = [];
  resumeError = '';
  private nextId = 20;
  private readonly now = Date.now();
  private dateOffset(days: number, hour = 10): string {
    const d = new Date(this.now);
    d.setDate(d.getDate() + days);
    d.setHours(hour, 30, 0, 0);
    return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  }
  applications: Application[] = [
    { id: 1, company: 'Microsoft', role: 'Software Engineer', status: 'Interviewing', appliedAt: this.dateOffset(-8), interviewAt: this.dateOffset(2, 14) },
    { id: 2, company: 'Apple', role: 'Frontend Engineer', status: 'Applied', appliedAt: this.dateOffset(-6), interviewAt: '' },
    { id: 3, company: 'Amazon', role: 'Backend Developer', status: 'Interviewing', appliedAt: this.dateOffset(-12), interviewAt: this.dateOffset(4, 11) },
    { id: 4, company: 'Google', role: 'Product Engineer', status: 'Offer', appliedAt: this.dateOffset(-18), interviewAt: '' },
    { id: 5, company: 'Stripe', role: 'Full Stack Engineer', status: 'Applied', appliedAt: this.dateOffset(-4), interviewAt: '' },
    { id: 6, company: 'Figma', role: 'UI Engineer', status: 'Saved', appliedAt: this.dateOffset(-2), interviewAt: '' },
    { id: 7, company: 'Atlassian', role: 'Java Developer', status: 'Interviewing', appliedAt: this.dateOffset(-10), interviewAt: this.dateOffset(6, 15) },
    { id: 8, company: 'Notion', role: 'Platform Engineer', status: 'Rejected', appliedAt: this.dateOffset(-20), interviewAt: this.dateOffset(-3) },
    { id: 9, company: 'Microsoft', role: 'Data Engineer', status: 'Applied', appliedAt: this.dateOffset(-5), interviewAt: '' },
    { id: 10, company: 'Amazon', role: 'Cloud Engineer', status: 'Saved', appliedAt: this.dateOffset(-1), interviewAt: '' },
    { id: 11, company: 'Google', role: 'Infrastructure Engineer', status: 'Applied', appliedAt: this.dateOffset(-7), interviewAt: '' }
  ];
  draft: Application = this.emptyDraft();
  editingId: number | null = null;
  dialogError = '';

  private emptyDraft(): Application {
    return { id: 0, company: '', role: '', status: 'Applied', appliedAt: this.dateOffset(0).slice(0, 10), interviewAt: '' };
  }

  navigate(page: Page): void {
    this.page = page;
    this.query = '';
    this.statusFilter = 'All statuses';
    this.pageIndex = 0;
  }

  toggleGroup(group: string): void {
    if (this.closedGroups.has(group)) this.closedGroups.delete(group);
    else this.closedGroups.add(group);
  }

  get filteredApplications(): Application[] {
    const q = this.query.trim().toLowerCase();
    return this.applications.filter(a =>
      (this.statusFilter === 'All statuses' || a.status === this.statusFilter) &&
      (!q || [a.company, a.role, a.status].some(v => v.toLowerCase().includes(q))));
  }

  get visibleApplications(): Application[] {
    return this.filteredApplications.slice(this.pageIndex * this.pageSize, (this.pageIndex + 1) * this.pageSize);
  }

  get pageCount(): number { return Math.max(1, Math.ceil(this.filteredApplications.length / this.pageSize)); }
  get interviewCount(): number {
    return this.applications.filter(a => a.interviewAt && new Date(a.interviewAt).getTime() >= this.now).length;
  }
  get inProgressCount(): number { return this.applications.filter(a => a.status === 'Applied' || a.status === 'Interviewing').length; }

  get sessions(): Application[] {
    const q = this.query.trim().toLowerCase();
    return this.applications.filter(a => a.interviewAt &&
      (this.sessionTab === 'All' || (this.sessionTab === 'Upcoming'
        ? new Date(a.interviewAt).getTime() >= this.now : new Date(a.interviewAt).getTime() < this.now)) &&
      (!q || (a.company + ' ' + a.role).toLowerCase().includes(q)))
      .sort((a, b) => a.interviewAt.localeCompare(b.interviewAt));
  }

  get companies(): { name: string; count: number; initials: string }[] {
    const counts = new Map<string, number>();
    for (const app of this.applications) counts.set(app.company, (counts.get(app.company) || 0) + 1);
    return [...counts].map(([name, count]) => ({ name, count, initials: this.initials(name) }))
      .filter(c => c.name.toLowerCase().includes(this.companyQuery.trim().toLowerCase()))
      .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name));
  }

  get distribution(): { status: Status; count: number; percent: number }[] {
    return this.statuses.map(status => {
      const count = this.applications.filter(a => a.status === status).length;
      return { status, count, percent: this.applications.length ? count / this.applications.length * 100 : 0 };
    });
  }

  initials(name: string): string {
    return name.trim().split(/\s+/).slice(0, 2).map(s => s[0] || '').join('').toUpperCase();
  }

  statusClass(status: Status): string { return status.toLowerCase(); }

  searchChanged(): void { this.pageIndex = 0; }

  globalSearchChanged(value: string): void {
    if (this.page !== 'Dashboard' && this.page !== 'Applications') this.navigate('Applications');
    this.query = value;
    this.searchChanged();
  }

  setSessionTab(tab: string): void {
    if (tab === 'Upcoming' || tab === 'Past' || tab === 'All') this.sessionTab = tab;
  }


  openApplication(app?: Application): void {
    this.editingId = app?.id ?? null;
    this.draft = app ? { ...app, appliedAt: app.appliedAt.slice(0, 10) } : this.emptyDraft();
    this.dialogError = '';
    this.dialog?.nativeElement.showModal();
  }

  closeApplication(): void { this.dialog?.nativeElement.close(); }

  saveApplication(): void {
    if (!this.draft.company.trim() || !this.draft.role.trim() || !this.draft.appliedAt) {
      this.dialogError = 'Enter a company, role and application date.';
      return;
    }
    const saved = { ...this.draft, company: this.draft.company.trim(), role: this.draft.role.trim(), id: this.editingId ?? this.nextId++ };
    this.applications = this.editingId === null ? [saved, ...this.applications]
      : this.applications.map(a => a.id === this.editingId ? saved : a);
    this.pageIndex = 0;
    this.closeApplication();
  }

  addResume(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (!file.name.toLowerCase().endsWith('.pdf')) {
      this.resumeError = 'Choose a PDF file.';
    } else {
      this.resumes.push({ name: file.name, size: file.size, url: URL.createObjectURL(file) });
      this.resumeError = '';
    }
    input.value = '';
  }

  removeResume(file: ResumeFile): void {
    URL.revokeObjectURL(file.url);
    const index = this.resumes.indexOf(file);
    if (index >= 0) this.resumes.splice(index, 1);
  }

  ngOnDestroy(): void { this.resumes.forEach(file => URL.revokeObjectURL(file.url)); }

  showCompany(company: string): void {
    this.navigate('Applications');
    this.query = company;
  }

  constructor() {
    if (!this.auth.account()) void this.router.navigate(['/login']);
  }

  signOut(): void {
    this.auth.signOut();
    void this.router.navigate(['/login']);
  }
}

import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, ElementRef, ViewChild, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import {
  APPLICATION_STATUSES, ApplicationInput, ApplicationStatus, JobApplication, Resume, WorkspaceApiService
} from '../../core/workspace-api.service';
import { IconComponent } from '../../shared/icon.component';

type Page = 'Dashboard' | 'Applications' | 'Interviews' | 'Resume vault' | 'Insights' | 'Settings';
type SortColumn = 'company' | 'role' | 'status' | 'appliedAt' | 'salary' | 'source' | 'jobUrl' | 'contact' | 'resumeLabel';
interface Draft {
  company: string; role: string; status: ApplicationStatus; appliedAt: string;
  jobUrl: string; description: string; resumeId: string; source: string; salary: string; contact: string;
}

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, IconComponent],
  templateUrl: './home.component.html',
  styleUrl: './home.component.css'
})
export class HomeComponent {
  readonly auth = inject(AuthService);
  private readonly api = inject(WorkspaceApiService);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  @ViewChild('applicationDialog') private dialog?: ElementRef<HTMLDialogElement>;
  @ViewChild('resumeInput') private resumeInput?: ElementRef<HTMLInputElement>;
  readonly statuses = APPLICATION_STATUSES;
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
  companyQuery = '';
  statusFilter = 'All statuses';
  pageIndex = 0;
  sortColumn: SortColumn = 'company';
  sortAscending = true;
  readonly tableColumns: { key: SortColumn; label: string; icon: string }[] = [
    { key: 'company', label: 'Company', icon: 'building' },
    { key: 'role', label: 'Position', icon: 'briefcase' },
    { key: 'status', label: 'Status', icon: 'check' },
    { key: 'appliedAt', label: 'Application date', icon: 'calendar' },
    { key: 'salary', label: 'Salary', icon: 'dollar' },
    { key: 'source', label: 'Source', icon: 'layers' },
    { key: 'jobUrl', label: 'Website', icon: 'link' },
    { key: 'contact', label: 'Contact', icon: 'users' },
    { key: 'resumeLabel', label: 'Resume', icon: 'file' }
  ];
  readonly pageSize = 8;
  applications: JobApplication[] = [];
  resumes: Resume[] = [];
  total = 0;
  counts: Partial<Record<ApplicationStatus, number>> = {};
  loading = false;
  saving = false;
  uploading = false;
  error = '';
  dialogError = '';
  uploadError = '';
  uploadLabel = '';
  uploadFile: File | null = null;
  editingId: string | null = null;
  confirmingDelete = false;
  draft = this.emptyDraft();

  private get userId(): string { return this.auth.account()?.userId || ''; }

  constructor() {
    if (!this.userId) {
      void this.router.navigate(['/login']);
      return;
    }
    this.loadWorkspace();
  }

  loadWorkspace(): void {
    if (!this.userId || this.loading) return;
    this.loading = true;
    this.error = '';
    forkJoin({
      applications: this.api.listApplications(this.userId),
      resumes: this.api.listResumes(this.userId),
      total: this.api.countApplications(this.userId),
      counts: forkJoin(this.statuses.map(status => this.api.countApplications(this.userId, status)))
    }).pipe(finalize(() => this.loading = false), takeUntilDestroyed(this.destroy)).subscribe({
      next: data => {
        this.applications = data.applications;
        this.resumes = data.resumes;
        this.total = data.total;
        this.counts = Object.fromEntries(this.statuses.map((status, index) => [status, data.counts[index]]));
        this.pageIndex = Math.min(this.pageIndex, this.pageCount - 1);
      },
      error: err => this.error = this.message(err)
    });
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

  globalSearchChanged(value: string): void {
    if (this.page !== 'Dashboard' && this.page !== 'Applications') this.navigate('Applications');
    this.query = value;
    this.pageIndex = 0;
  }

  get filteredApplications(): JobApplication[] {
    const q = this.query.trim().toLowerCase();
    return this.applications.filter(a =>
      (this.statusFilter === 'All statuses' || a.status === this.statusFilter) &&
      (!q || [a.company, a.role, a.status].some(v => v.toLowerCase().includes(q))))
      .sort((a, b) => {
        const x = a[this.sortColumn] || '';
        const y = b[this.sortColumn] || '';
        return (this.sortAscending ? 1 : -1) * x.localeCompare(y, undefined, { numeric: true });
      });
  }

  sortBy(column: SortColumn): void {
    if (this.sortColumn === column) this.sortAscending = !this.sortAscending;
    else { this.sortColumn = column; this.sortAscending = true; }
    this.pageIndex = 0;
  }

  get visibleApplications(): JobApplication[] {
    return this.filteredApplications.slice(this.pageIndex * this.pageSize, (this.pageIndex + 1) * this.pageSize);
  }

  get pageCount(): number { return Math.max(1, Math.ceil(this.filteredApplications.length / this.pageSize)); }
  get interviewCount(): number { return this.counts.INTERVIEW || 0; }
  get inProgressCount(): number { return (this.counts.APPLIED || 0) + (this.counts.ASSESSMENT || 0) + this.interviewCount; }
  get interviews(): JobApplication[] { return this.applications.filter(a => a.status === 'INTERVIEW'); }

  get companies(): { name: string; count: number }[] {
    const counts = new Map<string, number>();
    for (const app of this.applications) counts.set(app.company, (counts.get(app.company) || 0) + 1);
    return [...counts].map(([name, count]) => ({ name, count }))
      .filter(c => c.name.toLowerCase().includes(this.companyQuery.trim().toLowerCase()))
      .sort((a, b) => b.count - a.count || a.name.localeCompare(b.name));
  }

  get distribution(): { status: ApplicationStatus; count: number; percent: number }[] {
    return this.statuses.map(status => ({
      status, count: this.counts[status] || 0,
      percent: this.total ? (this.counts[status] || 0) / this.total * 100 : 0
    }));
  }

  statusLabel(status: ApplicationStatus): string {
    return status.charAt(0) + status.slice(1).toLowerCase();
  }

  initials(name: string): string {
    return name.trim().split(/\s+/).slice(0, 2).map(s => s[0] || '').join('').toUpperCase();
  }

  private emptyDraft(): Draft {
    return { company: '', role: '', status: 'SAVED', appliedAt: '', jobUrl: '', description: '',
      resumeId: '', source: '', salary: '', contact: '' };
  }

  private localDateTime(value: string | null): string {
    if (!value) return '';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return '';
    return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
  }

  openApplication(app?: JobApplication): void {
    this.dialogError = '';
    this.confirmingDelete = false;
    this.editingId = app?.id || null;
    if (!app) {
      this.draft = this.emptyDraft();
      this.dialog?.nativeElement.showModal();
      return;
    }
    this.api.getApplication(this.userId, app.id).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: current => {
        this.draft = {
          company: current.company, role: current.role, status: current.status,
          appliedAt: this.localDateTime(current.appliedAt), jobUrl: current.jobUrl || '',
          description: current.description || '', resumeId: current.resumeId || '',
          source: current.source || '', salary: current.salary || '', contact: current.contact || ''
        };
        this.dialog?.nativeElement.showModal();
      },
      error: err => this.error = this.message(err)
    });
  }

  closeApplication(): void { this.dialog?.nativeElement.close(); }

  saveApplication(): void {
    if (this.saving) return;
    if (!this.draft.company.trim() || !this.draft.role.trim()) {
      this.dialogError = 'Enter a company and role.';
      return;
    }
    const d = this.draft;
    const appliedAt = d.appliedAt ? new Date(d.appliedAt) : null;
    if (appliedAt && Number.isNaN(appliedAt.getTime())) {
      this.dialogError = 'Enter a valid application date.';
      return;
    }
    const input: ApplicationInput = {
      company: d.company.trim(), role: d.role.trim(), status: d.status,
      appliedAt: appliedAt?.toISOString() || null, jobUrl: d.jobUrl.trim() || null,
      description: d.description.trim() || null, resumeId: d.resumeId || null,
      source: d.source.trim() || null, salary: d.salary.trim() || null, contact: d.contact.trim() || null
    };
    this.saving = true;
    this.dialogError = '';
    const request = this.editingId ? this.api.updateApplication(this.userId, this.editingId, input)
      : this.api.createApplication(this.userId, input);
    request.pipe(finalize(() => this.saving = false), takeUntilDestroyed(this.destroy)).subscribe({
      next: () => { this.closeApplication(); this.pageIndex = 0; this.loadWorkspace(); },
      error: err => this.dialogError = this.message(err)
    });
  }

  deleteApplication(): void {
    if (!this.editingId || this.saving) return;
    if (!this.confirmingDelete) { this.confirmingDelete = true; return; }
    this.saving = true;
    this.api.deleteApplication(this.userId, this.editingId)
      .pipe(finalize(() => this.saving = false), takeUntilDestroyed(this.destroy)).subscribe({
        next: () => { this.closeApplication(); this.pageIndex = 0; this.loadWorkspace(); },
        error: err => this.dialogError = this.message(err)
      });
  }

  chooseResume(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.uploadFile = input.files?.[0] || null;
    this.uploadError = '';
    if (this.uploadFile && !/\.(pdf|docx)$/i.test(this.uploadFile.name)) {
      this.uploadError = 'Choose a PDF or DOCX file.';
      this.uploadFile = null;
      input.value = '';
    }
    if (this.uploadFile && !this.uploadLabel) this.uploadLabel = this.uploadFile.name.replace(/\.[^.]+$/, '').slice(0, 100);
  }

  uploadResume(): void {
    if (this.uploading) return;
    if (!this.uploadFile || !this.uploadLabel.trim()) { this.uploadError = 'Choose a file and enter a label.'; return; }
    this.uploading = true;
    this.uploadError = '';
    this.api.uploadResume(this.userId, this.uploadLabel.trim(), this.uploadFile)
      .pipe(finalize(() => this.uploading = false), takeUntilDestroyed(this.destroy)).subscribe({
        next: () => {
          this.uploadFile = null;
          this.uploadLabel = '';
          if (this.resumeInput) this.resumeInput.nativeElement.value = '';
          this.loadWorkspace();
        },
        error: err => this.uploadError = this.message(err)
      });
  }

  downloadResume(resume: Resume): void {
    const tab = window.open('', '_blank');
    this.api.downloadResume(this.userId, resume.id).pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: url => {
        if (tab) { tab.opener = null; tab.location.href = url; }
        else this.error = 'Allow pop-ups to open the resume download.';
      },
      error: err => { tab?.close(); this.error = this.message(err); }
    });
  }

  showCompany(company: string): void { this.navigate('Applications'); this.query = company; }

  private message(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) return 'Cannot connect to the server. Please try again.';
      return err.error?.message || err.error?.detail || 'The request could not be completed.';
    }
    return err instanceof Error ? err.message : 'The request could not be completed.';
  }

  signOut(): void { this.auth.signOut(); void this.router.navigate(['/login']); }
}

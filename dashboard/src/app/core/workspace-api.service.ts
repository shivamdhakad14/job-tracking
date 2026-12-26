import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { EMPTY, Observable, expand, map, reduce } from 'rxjs';
import { ApiResponse } from './auth.service';

export const APPLICATION_STATUSES = ['SAVED', 'APPLIED', 'ASSESSMENT', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN'] as const;
export type ApplicationStatus = typeof APPLICATION_STATUSES[number];

export interface Resume {
  id: string;
  label: string;
  fileName: string;
  createdAt: string;
}

export interface ApplicationInput {
  company: string;
  role: string;
  jobUrl: string | null;
  description: string | null;
  resumeId: string | null;
  status: ApplicationStatus;
  source: string | null;
  appliedAt: string | null;
  salary: string | null;
  contact: string | null;
}

export interface JobApplication extends ApplicationInput {
  id: string;
  userId: string;
  resumeLabel: string | null;
  createdAt: string;
  updatedAt: string;
}

interface ApplicationPage {
  content: JobApplication[];
  number: number;
  totalPages: number;
}

@Injectable({ providedIn: 'root' })
export class WorkspaceApiService {
  private readonly http = inject(HttpClient);
  private readonly applications = '/api/v1/applications';
  private readonly resumes = '/api/v1/resumes';

  private params(userId: string): HttpParams {
    return new HttpParams().set('userId', userId);
  }

  listApplications(userId: string): Observable<JobApplication[]> {
    const page = (number: number) => this.http.get<ApplicationPage>(this.applications, {
      params: this.params(userId).set('page', number).set('size', 100)
    });
    return page(0).pipe(
      expand(result => result.number + 1 < result.totalPages ? page(result.number + 1) : EMPTY),
      reduce((all: JobApplication[], result) => [...all, ...result.content], [])
    );
  }

  getApplication(userId: string, id: string): Observable<JobApplication> {
    return this.http.get<JobApplication>(this.applications + '/' + id, { params: this.params(userId) });
  }

  createApplication(userId: string, input: ApplicationInput): Observable<JobApplication> {
    return this.http.post<JobApplication>(this.applications, input, { params: this.params(userId) });
  }

  updateApplication(userId: string, id: string, input: ApplicationInput): Observable<JobApplication> {
    return this.http.put<JobApplication>(this.applications + '/' + id, input, { params: this.params(userId) });
  }

  deleteApplication(userId: string, id: string): Observable<void> {
    return this.http.delete<void>(this.applications + '/' + id, { params: this.params(userId) });
  }

  countApplications(userId: string, status?: ApplicationStatus): Observable<number> {
    const path = status ? '/stats/count/' + status : '/stats/count';
    return this.http.get<number>(this.applications + path, { params: this.params(userId) });
  }

  listResumes(userId: string): Observable<Resume[]> {
    return this.http.get<ApiResponse<Resume[]>>(this.resumes, { params: this.params(userId) })
      .pipe(map(response => response.data || []));
  }

  uploadResume(userId: string, label: string, file: File): Observable<Resume> {
    const body = new FormData();
    body.append('multipartFile', file, file.name);
    return this.http.post<ApiResponse<Resume>>(this.resumes, body, {
      params: this.params(userId).set('label', label)
    }).pipe(map(response => {
      if (!response.data) throw new Error('The server did not return the uploaded resume.');
      return response.data;
    }));
  }

  downloadResume(userId: string, id: string): Observable<string> {
    return this.http.get<ApiResponse<string>>(this.resumes + '/' + id + '/download', { params: this.params(userId) })
      .pipe(map(response => {
        if (!response.data) throw new Error('The server did not return a download link.');
        return response.data;
      }));
  }
}

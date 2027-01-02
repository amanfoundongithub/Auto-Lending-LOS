import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ApplicationResponse,
  NewApplicationRequest,
  UpdateApplicationRequest,
} from '../../../shared/models/application.model';

@Injectable({ providedIn: 'root' })
export class ApplicationService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/applications';

  createDraft(
    request: NewApplicationRequest,
    idempotencyKey?: string
  ): Observable<ApplicationResponse> {
    const key = idempotencyKey?.trim() || this.generateIdempotencyKey();
    const headers = new HttpHeaders({ 'Idempotency-Key': key });
    return this.http.post<ApplicationResponse>(this.baseUrl, request, {
      headers,
    });
  }

  patchDraft(
    id: string,
    request: UpdateApplicationRequest
  ): Observable<ApplicationResponse> {
    return this.http.patch<ApplicationResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}`,
      request
    );
  }

  submit(
    id: string,
    idempotencyKey?: string
  ): Observable<ApplicationResponse> {
    const key = idempotencyKey?.trim() || this.generateIdempotencyKey();
    const headers = new HttpHeaders({ 'Idempotency-Key': key });
    return this.http.post<ApplicationResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}/submit`,
      null,
      { headers }
    );
  }

  getById(id: string): Observable<ApplicationResponse> {
    return this.http.get<ApplicationResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}`
    );
  }

  private generateIdempotencyKey(): string {
    if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
      return crypto.randomUUID();
    }
    return `idem-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  }

}

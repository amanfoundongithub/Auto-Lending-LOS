import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  CreditBureauPullRequest,
  CreditBureauReportResponse,
} from '../../../shared/models/credit.model';

@Injectable({ providedIn: 'root' })
export class CreditService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/credit';

  pullReport(
    request: CreditBureauPullRequest
  ): Observable<CreditBureauReportResponse> {
    return this.http.post<CreditBureauReportResponse>(
      `${this.baseUrl}/bureau-pull`,
      request
    );
  }
}

import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  FraudAssessmentResponse,
  FraudCaseDocument,
  FraudDisposition,
  FraudEvaluateRequest,
  ResolveFraudCaseRequest,
} from '../../../shared/models/fraud.model';

@Injectable({ providedIn: 'root' })
export class FraudService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/fraud';

  evaluate(request: FraudEvaluateRequest): Observable<FraudAssessmentResponse> {
    return this.http.post<FraudAssessmentResponse>(
      `${this.baseUrl}/evaluate`,
      request
    );
  }

  requestReview(
    request: FraudEvaluateRequest
  ): Observable<FraudAssessmentResponse> {
    return this.http.post<FraudAssessmentResponse>(
      `${this.baseUrl}/review`,
      request
    );
  }

  getByApplicationId(
    applicationId: string
  ): Observable<FraudAssessmentResponse> {
    return this.http.get<FraudAssessmentResponse>(
      `${this.baseUrl}/applications/${encodeURIComponent(applicationId)}`
    );
  }

  listCases(status?: FraudDisposition | null): Observable<FraudCaseDocument[]> {
    let params = new HttpParams();
    if (status) {
      params = params.set('status', status);
    }
    return this.http.get<FraudCaseDocument[]>(`${this.baseUrl}/cases`, {
      params,
    });
  }

  resolveCase(
    caseId: string,
    request: ResolveFraudCaseRequest,
    analystUserId?: string
  ): Observable<FraudAssessmentResponse> {
    let headers = new HttpHeaders();
    if (analystUserId) {
      headers = headers.set('X-User-Id', analystUserId);
    }
    return this.http.post<FraudAssessmentResponse>(
      `${this.baseUrl}/cases/${encodeURIComponent(caseId)}/resolve`,
      request,
      { headers }
    );
  }
}

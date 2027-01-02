import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  ApplicantDto,
  Customer,
  CustomerExposureResponse,
  CustomerRequest,
  LinkRelationshipsRequest,
  MergeCustomersRequest,
  VerificationRequest,
} from '../../../shared/models/customer.model';

@Injectable({ providedIn: 'root' })
export class CustomerService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/customers';

  search(query?: string): Observable<Customer[]> {
    let params = new HttpParams();
    if (query?.trim()) {
      params = params.set('q', query.trim());
    }
    return this.http.get<Customer[]>(this.baseUrl, { params });
  }

  getById(id: string): Observable<Customer> {
    return this.http.get<Customer>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  getExposure(id: string): Observable<CustomerExposureResponse> {
    return this.http.get<CustomerExposureResponse>(
      `${this.baseUrl}/${encodeURIComponent(id)}/exposure`
    );
  }

  create(request: CustomerRequest): Observable<Customer> {
    return this.http.post<Customer>(this.baseUrl, request);
  }

  update(id: string, request: CustomerRequest): Observable<Customer> {
    return this.http.put<Customer>(
      `${this.baseUrl}/${encodeURIComponent(id)}`,
      request
    );
  }

  deactivate(id: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${encodeURIComponent(id)}`);
  }

  resolve(request: ApplicantDto): Observable<Customer> {
    return this.http.post<Customer>(`${this.baseUrl}/resolve`, request);
  }

  linkRelationships(request: LinkRelationshipsRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/relationships/link`, request);
  }

  merge(request: MergeCustomersRequest): Observable<Customer> {
    return this.http.post<Customer>(`${this.baseUrl}/merge`, request);
  }

  /** Sends multipart/form-data to POST /api/v1/customers/verify */
  verify(file: File, request: VerificationRequest): Observable<string> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append(
      'request',
      new Blob([JSON.stringify(request)], { type: 'application/json' })
    );

    return this.http.post(`${this.baseUrl}/verify`, formData, {
      responseType: 'text',
    });
  }
}

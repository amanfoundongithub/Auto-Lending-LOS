import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { UserPrincipalSummary } from '../../../shared/models/auth.model';
import {
  ChangePasswordRequest,
  CreateUserRequest,
  UpdateUserAccessRequest,
} from '../../../shared/models/iam-user.model';

@Injectable({ providedIn: 'root' })
export class IamUserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/iam/users';

  listUsers(dealerId?: string): Observable<UserPrincipalSummary[]> {
    let params = new HttpParams();
    if (dealerId?.trim()) {
      params = params.set('dealerId', dealerId.trim());
    }
    return this.http.get<UserPrincipalSummary[]>(this.baseUrl, { params });
  }

  getUser(userId: string): Observable<UserPrincipalSummary> {
    return this.http.get<UserPrincipalSummary>(`${this.baseUrl}/${userId}`);
  }

  createUser(request: CreateUserRequest): Observable<UserPrincipalSummary> {
    return this.http.post<UserPrincipalSummary>(this.baseUrl, request);
  }

  updateUserAccess(
    userId: string,
    request: UpdateUserAccessRequest
  ): Observable<UserPrincipalSummary> {
    return this.http.patch<UserPrincipalSummary>(
      `${this.baseUrl}/${userId}/access`,
      request
    );
  }

  changePassword(userId: string, request: ChangePasswordRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${userId}/password`, request);
  }

  revokeSessions(userId: string): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${userId}/revoke-sessions`, {});
  }
}

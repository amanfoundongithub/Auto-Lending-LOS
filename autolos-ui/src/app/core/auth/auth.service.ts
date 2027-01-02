import {computed, inject, Injectable, PLATFORM_ID, signal} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {isPlatformBrowser} from '@angular/common';
import {LoginRequest, RefreshTokenRequest, TokenResponse, UserPrincipalSummary} from '../../shared/models/auth.model';
import {Observable, tap} from 'rxjs';

@Injectable({
  providedIn : 'root'
})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly isBrowser = isPlatformBrowser(inject(PLATFORM_ID));

  private readonly accessTokenKey = 'autolos_access_token';
  private readonly refreshTokenKey = 'autolos_refresh_token';
  private readonly userKey = 'autolos_user';

  readonly currentUser = signal<UserPrincipalSummary | null>(this.loadStoredUser());
  readonly isAuthenticated = computed(() => !!this.getAccessToken() && !!this.currentUser());

  login(request: LoginRequest): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>('/api/v1/iam/login', request)
      .pipe(tap((res) => this.persistSession(res)));
  }

  refresh(): Observable<TokenResponse> {
    const refreshToken = this.getRefreshToken() ?? '';
    const payload: RefreshTokenRequest = { refreshToken };
    return this.http
      .post<TokenResponse>('/api/v1/iam/refresh', payload)
      .pipe(tap((res) => this.persistSession(res)));
  }

  logout(): Observable<void> {
    const refreshToken = this.getRefreshToken() ?? '';
    return this.http
      .post<void>('/api/v1/iam/logout', { refreshToken })
      .pipe(tap(() => this.clearSession()));
  }

  getAccessToken(): string | null {
    return this.isBrowser ? localStorage.getItem(this.accessTokenKey) : null;
  }

  getRefreshToken(): string | null {
    return this.isBrowser ? localStorage.getItem(this.refreshTokenKey) : null;
  }

  hasAnyRole(allowedRoles: readonly string[]): boolean {
    const user = this.currentUser();
    if (!user || !user.roles?.length) return false;
    return user.roles.some((role) => allowedRoles.includes(role));
  }

  clearSession(): void {
    if (this.isBrowser) {
      localStorage.removeItem(this.accessTokenKey);
      localStorage.removeItem(this.refreshTokenKey);
      localStorage.removeItem(this.userKey);
    }
    this.currentUser.set(null);
  }

  private persistSession(res: TokenResponse): void {
    if (this.isBrowser) {
      localStorage.setItem(this.accessTokenKey, res.accessToken);
      localStorage.setItem(this.refreshTokenKey, res.refreshToken);
      localStorage.setItem(this.userKey, JSON.stringify(res.user));
    }
    this.currentUser.set(res.user);
  }

  private loadStoredUser(): UserPrincipalSummary | null {
    if (!this.isBrowser) return null;
    const raw = localStorage.getItem(this.userKey);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as UserPrincipalSummary;
    } catch {
      return null;
    }
  }

}

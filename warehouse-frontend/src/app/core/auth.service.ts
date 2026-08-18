import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { tap } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { AuthResponse } from '../models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly roleSignal = signal<string | null>(localStorage.getItem('wms_role'));
  private readonly usernameSignal = signal<string | null>(localStorage.getItem('wms_username'));

  readonly role = this.roleSignal.asReadonly();
  readonly username = this.usernameSignal.asReadonly();

  constructor(private readonly http: HttpClient) {}

  login(username: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${environment.apiUrl}/auth/login`, { username, password })
      .pipe(
        tap((res) => {
          localStorage.setItem('wms_token', res.token);
          localStorage.setItem('wms_role', res.role);
          localStorage.setItem('wms_username', res.username);
          this.roleSignal.set(res.role);
          this.usernameSignal.set(res.username);
        })
      );
  }

  logout(): void {
    localStorage.removeItem('wms_token');
    localStorage.removeItem('wms_role');
    localStorage.removeItem('wms_username');
    this.roleSignal.set(null);
    this.usernameSignal.set(null);
  }
  forgotPassword(email: string): Observable<any> {
    return this.http.post<any>(
      `${environment.apiUrl}/auth/forgot-password`,
       { email }
    );
  }

  resetPassword(
    token: string,
    newPassword: string
  ): Observable<any> {

    return this.http.post<any>(
      `${environment.apiUrl}/auth/reset-password`,
      {
        token,
        newPassword
      }
    );
  }
  getToken(): string | null {
    return localStorage.getItem('wms_token');
  }

  getRole(): string | null {
    return this.roleSignal();
  }

  getUsername(): string | null {
    return this.usernameSignal();
  }

  isLoggedIn(): boolean {
    return this.getToken() !== null;
  }
}

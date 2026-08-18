import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { UserRole } from '../../models';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule,RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css'
})
export class LoginComponent {
  readonly error = signal<string>('');
  readonly loading = signal(false);
  readonly loginForm: FormGroup;

  constructor(private readonly auth: AuthService, private readonly router: Router, private readonly fb: FormBuilder) {
    this.loginForm = this.createLoginForm();

    // Set by the auth interceptor when a request came back 401/403, so a token that
    // expired mid-session explains itself instead of looking like a random logout.
    if (this.router.parseUrl(this.router.url).queryParams['expired']) {
      this.error.set('Your session has expired. Please sign in again.');
    }
  }

  private createLoginForm() {
    return this.fb.group({
      username: ['', [Validators.required, Validators.minLength(3)]],
      password: ['', [Validators.required, Validators.minLength(6)]]
    });
  }

  login(): void {
    if (this.loginForm.invalid) return;

    this.error.set('');
    this.loading.set(true);

    const { username, password } = this.loginForm.getRawValue();
    this.auth.login(username || '', password || '').subscribe({
      next: (res) => {
        this.loading.set(false);
        this.navigateByRole(res.role);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err.error?.message || 'Login failed. Check your username and password.');
      }
    });
  }

  private navigateByRole(role: string): void {
    const navigationMap: Record<string, string> = {
      [UserRole.CLIENT]: '/client/orders',
      [UserRole.WAREHOUSE_MANAGER]: '/manager/orders',
      [UserRole.SYSTEM_ADMIN]: '/admin/users'
    };
    this.router.navigate([navigationMap[role] || '/login']);
  }

  fillDemo(role: 'client' | 'manager' | 'admin'): void {
    const credentials = {
      client: { username: 'client', password: 'client123' },
      manager: { username: 'manager', password: 'manager123' },
      admin: { username: 'admin', password: 'admin123' }
    };
    this.loginForm.patchValue(credentials[role]);
  }
}

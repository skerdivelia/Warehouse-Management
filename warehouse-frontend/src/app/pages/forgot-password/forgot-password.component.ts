import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

/**
 * Two-step reset, because the email alone must never be enough to change a password:
 *  1. request a single-use token for the account
 *  2. present that token together with the new password
 *
 * There is no SMTP server in this application, so the backend writes the token to its
 * log instead of emailing it.
 */
@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink
  ],
  templateUrl: './forgot-password.component.html',
  styleUrl: './forgot-password.component.css'
})
export class ForgotPasswordComponent {

  readonly loading = signal(false);
  readonly error = signal('');
  readonly success = signal(false);

  /** 'request' = asking for a token, 'reset' = redeeming it. */
  readonly step = signal<'request' | 'reset'>('request');

  readonly requestForm: FormGroup;
  readonly resetForm: FormGroup;

  constructor(
    private readonly fb: FormBuilder,
    private readonly auth: AuthService,
    private readonly router: Router
  ) {
    this.requestForm = this.fb.group({
      email: [
        '',
        [
          Validators.required,
          Validators.email
        ]
      ]
    });

    this.resetForm = this.fb.group({
      token: [
        '',
        [
          Validators.required
        ]
      ],
      password: [
        '',
        [
          Validators.required,
          Validators.minLength(6)
        ]
      ],
      confirmPassword: [
        '',
        [
          Validators.required
        ]
      ]
    });
  }

  requestToken(): void {
    this.error.set('');

    if (this.requestForm.invalid) {
      this.requestForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);

    const { email } = this.requestForm.getRawValue();

    this.auth.forgotPassword(email).subscribe({
      next: () => {
        this.loading.set(false);
        this.step.set('reset');
      },

      error: (err) => {
        this.loading.set(false);

        this.error.set(
          err.error?.message ||
          'Unable to request a reset token.'
        );
      }
    });
  }

  submitReset(): void {
    this.error.set('');

    if (this.resetForm.invalid) {
      this.resetForm.markAllAsTouched();
      return;
    }

    const {
      token,
      password,
      confirmPassword
    } = this.resetForm.getRawValue();

    if (password !== confirmPassword) {
      this.error.set('Passwords do not match.');
      return;
    }

    this.loading.set(true);

    this.auth.resetPassword(
      token,
      password
    ).subscribe({
      next: () => {
        this.loading.set(false);
        this.success.set(true);
      },

      error: (err) => {
        this.loading.set(false);

        this.error.set(
          err.error?.message ||
          'Unable to reset password.'
        );
      }
    });
  }

  backToRequest(): void {
    this.error.set('');
    this.step.set('request');
  }

  goToLogin(): void {
    this.router.navigate(['/login']);
  }
}

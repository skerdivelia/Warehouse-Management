import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ConfigService } from '../../services/config.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { FlashMessageComponent } from '../../shared/flash-message.component';
import { parseApiError } from '../../core/api-error';

@Component({
  selector: 'app-admin-settings',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent, FlashMessageComponent],
  templateUrl: './settings.component.html'
})
export class AdminSettingsComponent {
  readonly currentWindow = signal<number | null>(null);
  readonly flashMessage = signal('');
  readonly flashType = signal<'error' | 'success'>('error');
  windowForm: FormGroup;

  constructor(private readonly configService: ConfigService, private readonly fb: FormBuilder) {
    this.windowForm = this.fb.group({
      days: [7, [Validators.required, Validators.min(1), Validators.max(30)]]
    });
    this.load();
  }

  private load(): void {
    this.configService.getSchedulingWindowDays().subscribe({
      next: (days) => {
        this.currentWindow.set(days);
        this.windowForm.patchValue({ days });
      },
      error: (err) => this.showError(parseApiError(err, 'Failed to load scheduling window.'))
    });
  }

  save(): void {
    if (this.windowForm.invalid) return;
    const days = this.windowForm.get('days')?.value as number;
    this.configService.setSchedulingWindowDays(days).subscribe({
      next: (saved) => {
        this.currentWindow.set(saved);
        this.flashType.set('success');
        this.flashMessage.set(`Scheduling window updated to ${saved} day(s). Managers can now offer delivery dates within the next ${saved} weekdays (excluding weekends), starting tomorrow.`);
      },
      error: (err) => this.showError(parseApiError(err, 'Failed to update scheduling window.'))
    });
  }

  private showError(message: string): void {
    this.flashType.set('error');
    this.flashMessage.set(message);
  }
}

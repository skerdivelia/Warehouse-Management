import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';

export type FlashType = 'error' | 'success' | 'warning' | 'info';

@Component({
  selector: 'app-flash-message',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (message()) {
      <div class="flash-banner" [attr.data-type]="type()" role="alert">
        <div class="flash-icon">{{ icon() }}</div>
        <div class="flash-content">
          @if (title()) {
            <div class="flash-title">{{ title() }}</div>
          }
          <div class="flash-body">{{ message() }}</div>
        </div>
      </div>
    }
  `
})
export class FlashMessageComponent {
  readonly message = input('');
  readonly title = input('');
  readonly type = input<FlashType>('error');

  icon(): string {
    switch (this.type()) {
      case 'success':
        return '✓';
      case 'warning':
        return '!';
      case 'info':
        return 'i';
      default:
        return '✕';
    }
  }
}

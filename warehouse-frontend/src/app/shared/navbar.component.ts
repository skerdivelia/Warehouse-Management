import { Component, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive, Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { UserRole } from '../models';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.css'
})
export class NavbarComponent {
  readonly UserRole = UserRole;
  username = computed(() => this.auth.username() as unknown as string); // signal<string | null>('');
  role = computed(() => this.auth.role() as unknown as UserRole); // signal<string | null>('');
  constructor(private readonly auth: AuthService, private readonly router: Router) {
    // this.username.set(this.auth.username());
    // this.role.set(this.auth.role());
  }

  logout(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }
}

import { Component } from '@angular/core';
import { CommonModule , Location } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink
  ],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent {

  constructor(
    public readonly auth: AuthService,
    private readonly router: Router,
    private readonly location: Location
  ) {}

    goBack(): void {
    this.location.back();
    }
  changePassword(): void {
    this.router.navigate(['/forgot-password']);
  }

  logout(): void {
    this.auth.logout();
  }
}
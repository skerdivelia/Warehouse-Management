import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { UserService } from '../../services/user.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { User, UserRole } from '../../models';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent],
  templateUrl: './users.component.html',
  styleUrl: './users.component.css'
})
export class AdminUsersComponent {
  readonly users = signal<User[]>([]);
  readonly deleteError = signal('');
  readonly UserRole = UserRole;
  userForm: FormGroup;

  constructor(private readonly userService: UserService, private readonly fb: FormBuilder) {
    this.userForm = this.createUserForm();
    this.load();
  }

  private createUserForm() {
    return this.fb.group({
      username: ['', [Validators.required, Validators.minLength(3)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      role: [UserRole.CLIENT, Validators.required]
    });
  }

  private load(): void {
    this.userService.getAll().subscribe({
      next: (data) => this.users.set(data)
    });
  }

  create(): void {
    if (this.userForm.invalid) return;

    this.userService.create(this.userForm.getRawValue()).subscribe({
      next: () => {
        this.userForm.reset({ role: UserRole.CLIENT });
        this.load();
      }
    });
  }

  delete(id: number): void {
    this.deleteError.set('');
    this.userService.delete(id).subscribe({
      next: () => this.load(),
      error: (err) => this.deleteError.set(err?.error?.message || 'Failed to delete user.')
    });
  }
}

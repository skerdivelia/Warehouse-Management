import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { TruckService } from '../../services/truck.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { FlashMessageComponent } from '../../shared/flash-message.component';
import { parseApiError } from '../../core/api-error';
import { Truck } from '../../models';

@Component({
  selector: 'app-manager-trucks',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent, FlashMessageComponent],
  templateUrl: './trucks.component.html',
  styleUrl: './trucks.component.css'
})
export class ManagerTrucksComponent {
  readonly trucks = signal<Truck[]>([]);
  readonly flashMessage = signal('');
  readonly flashType = signal<'error' | 'success'>('error');
  readonly editingId = signal<number | null>(null);
  truckForm: FormGroup;

  constructor(private readonly truckService: TruckService, private readonly fb: FormBuilder) {
    this.truckForm = this.createTruckForm();
    this.load();
  }

  private createTruckForm() {
    return this.fb.group({
      chassisNumber: ['', [Validators.required, Validators.minLength(3)]],
      licensePlate: ['', [Validators.required, Validators.minLength(3)]],
      containerVolume: [null, [Validators.required, Validators.min(0.1)]]
    });
  }

  private load(): void {
    this.truckService.getAll().subscribe({
      next: (data) => this.trucks.set(data)
    });
  }

  startEdit(truck: Truck): void {
    this.editingId.set(truck.id);
    this.truckForm.patchValue(truck);
    this.flashMessage.set('');
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.truckForm.reset();
  }

  save(): void {
    if (this.truckForm.invalid) return;
    const payload = this.truckForm.getRawValue();
    const id = this.editingId();

    const req = id
      ? this.truckService.update(id, payload)
      : this.truckService.create(payload);

    req.subscribe({
      next: () => {
        this.flashType.set('success');
        this.flashMessage.set(id ? 'Truck updated.' : 'Truck registered.');
        this.truckForm.reset();
        this.editingId.set(null);
        this.load();
      },
      error: (err) => {
        this.flashType.set('error');
        this.flashMessage.set(parseApiError(err, id ? 'Failed to update truck.' : 'Failed to add truck.'));
      }
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this truck permanently?')) return;
    this.flashMessage.set('');
    this.truckService.delete(id).subscribe({
      next: () => {
        this.flashType.set('success');
        this.flashMessage.set('Truck deleted.');
        if (this.editingId() === id) this.cancelEdit();
        this.load();
      },
      error: (err) => {
        this.flashType.set('error');
        this.flashMessage.set(parseApiError(err, 'Failed to delete truck.'));
      }
    });
  }
}

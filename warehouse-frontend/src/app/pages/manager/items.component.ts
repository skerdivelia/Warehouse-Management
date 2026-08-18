import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ItemService } from '../../services/item.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { FlashMessageComponent } from '../../shared/flash-message.component';
import { parseApiError } from '../../core/api-error';
import { Item } from '../../models';

@Component({
  selector: 'app-manager-items',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent, FlashMessageComponent],
  templateUrl: './items.component.html',
  styleUrl: './items.component.css'
})
export class ManagerItemsComponent {
  readonly items = signal<Item[]>([]);
  readonly flashMessage = signal('');
  readonly flashType = signal<'error' | 'success'>('error');
  readonly editingId = signal<number | null>(null);
  itemForm: FormGroup;

  constructor(private readonly itemService: ItemService, private readonly fb: FormBuilder) {
    this.itemForm = this.createItemForm();
    this.load();
  }

  private createItemForm() {
    return this.fb.group({
      name: ['', [Validators.required, Validators.minLength(3)]],
      quantity: [0, [Validators.required, Validators.min(1)]],
      unitPrice: [null, [Validators.required, Validators.min(0.01)]],
      length: [null, [Validators.required, Validators.min(0.01)]],
      width: [null, [Validators.required, Validators.min(0.01)]],
      height: [null, [Validators.required, Validators.min(0.01)]]
    });
  }

  private load(): void {
    this.itemService.getAll().subscribe({
      next: (data) => this.items.set(data)
    });
  }

  startEdit(item: Item): void {
    this.editingId.set(item.id);
    this.itemForm.patchValue(item);
    this.flashMessage.set('');
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.itemForm.reset({ quantity: 0 });
  }

  save(): void {
    if (this.itemForm.invalid) return;
    const payload = this.itemForm.getRawValue();
    const id = this.editingId();

    const req = id
      ? this.itemService.update(id, payload)
      : this.itemService.create(payload);

    req.subscribe({
      next: () => {
        this.flashType.set('success');
        this.flashMessage.set(id ? 'Item updated.' : 'Item added to inventory.');
        this.itemForm.reset({ quantity: 0 });
        this.editingId.set(null);
        this.load();
      },
      error: (err) => {
        this.flashType.set('error');
        this.flashMessage.set(parseApiError(err, id ? 'Failed to update item.' : 'Failed to add item.'));
      }
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this item permanently?')) return;
    this.flashMessage.set('');
    this.itemService.delete(id).subscribe({
      next: () => {
        this.flashType.set('success');
        this.flashMessage.set('Item deleted.');
        if (this.editingId() === id) this.cancelEdit();
        this.load();
      },
      error: (err) => {
        this.flashType.set('error');
        this.flashMessage.set(parseApiError(err, 'Failed to delete item.'));
      }
    });
  }

  packageVolume(item: Item): number {
    return item.length * item.width * item.height;
  }
}

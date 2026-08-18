import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormArray, FormGroup, Validators } from '@angular/forms';
import { OrderService } from '../../services/order.service';
import { ItemService } from '../../services/item.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { FlashMessageComponent } from '../../shared/flash-message.component';
import { parseApiError } from '../../core/api-error';
import { CreateOrderItemRequest, Item, Order, OrderStatus, ORDER_STATUS_LABELS } from '../../models';

@Component({
  selector: 'app-client-orders',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent, FlashMessageComponent],
  templateUrl: './orders.component.html',
  styleUrl: './orders.component.css'
})
export class ClientOrdersComponent {
  readonly availableItems = signal<Item[]>([]);
  readonly orders = signal<Order[]>([]);

  readonly statusFilter = signal('');
  readonly statuses = Object.values(OrderStatus);
  readonly OrderStatus = OrderStatus;

  readonly newOrderForm: FormGroup;
  readonly formError = signal('');
  readonly formErrorTitle = signal('Could not create order');
  readonly orderErrors = signal<Record<number, string>>({});
  readonly successMessage = signal('');

  readonly minDeadline = (() => {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().slice(0, 10);
  })();

  readonly addItemSelections = signal<Record<number, number>>({});
  readonly addQtySelections = signal<Record<number, number>>({});
  readonly addDeadlineSelections = signal<Record<number, string>>({});

  constructor(
    private readonly orderService: OrderService,
    private readonly itemService: ItemService,
    private readonly fb: FormBuilder
  ) {
    this.newOrderForm = this.fb.group({
      deadlineDate: [null as string | null, Validators.required],
      lines: this.fb.array([])
    });
    this.loadItems();
    this.loadOrders();
  }

  get lines(): FormArray {
    return this.newOrderForm.get('lines') as FormArray;
  }

  private loadItems(): void {
    this.itemService.getAll().subscribe({
      next: (items) => {
        this.availableItems.set(items);
        if (this.lines.length === 0) {
          this.addLine();
        }
      }
    });
  }

  private createLineFormGroup(): FormGroup {
    return this.fb.group({
      itemId: [this.availableItems()[0]?.id ?? null, Validators.required],
      quantity: [1, [Validators.required, Validators.min(1)]]
    });
  }

  addLine(): void {
    this.lines.push(this.createLineFormGroup());
  }

  removeLine(index: number): void {
    if (this.lines.length > 1) {
      this.lines.removeAt(index);
    }
  }

  maxQuantityForLine(index: number): number {
    const line = this.lines.at(index);
    const itemId = line.get('itemId')?.value;
    const item = this.availableItems().find((i) => i.id === +itemId);
    if (!item) return 0;

    const usedElsewhere = this.lines.controls.reduce((sum, control, i) => {
      if (i === index) return sum;
      const controlItemId = control.get('itemId')?.value;
      if (+controlItemId === +itemId) {
        return sum + (+control.get('quantity')?.value || 0);
      }
      return sum;
    }, 0);

    return Math.max(0, item.availableQuantity - usedElsewhere);
  }

  maxQuantityForAddItem(orderId: number): number {
    const order = this.orders().find((o) => o.id === orderId);
    const itemId = this.addItemSelections()[orderId];
    const item = this.availableItems().find((i) => i.id === itemId);
    if (!item || !order) return 1;

    const alreadyInOrder = order.items
      .filter((line) => line.itemId === itemId)
      .reduce((sum, line) => sum + line.requestedQuantity, 0);

    return Math.max(1, item.quantity - alreadyInOrder);
  }

  maxQuantityForOrderItem(order: Order, orderItemId: number): number {
    const line = order.items.find((item) => item.id === orderItemId);
    if (!line) return 1;
    const item = this.availableItems().find((i) => i.id === line.itemId);
    if (!item) return 1;

    const otherLinesQty = order.items
      .filter((entry) => entry.itemId === line.itemId && entry.id !== orderItemId)
      .reduce((sum, entry) => sum + entry.requestedQuantity, 0);

    return Math.max(1, item.quantity - otherLinesQty);
  }

  stockHint(max: number): string {
    if (max <= 0) return 'Out of stock';
    return max === 1 ? 'Only 1 left in stock' : `Up to ${max} available`;
  }

  onLineItemChange(index: number): void {
    const max = this.maxQuantityForLine(index);
    const qtyControl = this.lines.at(index).get('quantity');
    if (qtyControl && (+qtyControl.value || 0) > max) {
      qtyControl.setValue(max);
    }
  }

  createOrder(): void {
    this.formError.set('');
    if (this.newOrderForm.invalid) return;

    const deadlineDate = this.newOrderForm.get('deadlineDate')?.value as string;
    const items: CreateOrderItemRequest[] = this.lines.getRawValue().map((line) => ({
      itemId: line.itemId,
      quantity: line.quantity,
      deadlineDate
    }));

    if (items.length === 0) return;

    this.orderService.create(items).subscribe({
      next: () => {
        this.successMessage.set('Order created as draft. Submit it when ready for warehouse review.');
        this.newOrderForm.reset();
        this.newOrderForm.setControl('lines', this.fb.array([]));
        this.addLine();
        this.loadItems();
        this.loadOrders();
      },
      error: (err) => {
        this.formError.set(parseApiError(err, 'Failed to create order.'));
      }
    });
  }

  loadOrders(): void {
    this.orderService.myOrders(this.statusFilter() || undefined).subscribe({
      next: (data) => {
        this.orders.set(data);
        const selections: Record<number, number> = {};
        const quantities: Record<number, number> = {};
        const deadlines: Record<number, string> = {};
        data.forEach((o) => {
          selections[o.id] = this.availableItems()[0]?.id ?? 0;
          quantities[o.id] = 1;
          deadlines[o.id] = o.items[0]?.deadlineDate || this.minDeadline;
        });
        this.addItemSelections.set(selections);
        this.addQtySelections.set(quantities);
        this.addDeadlineSelections.set(deadlines);
      }
    });
  }

  isEditable(order: Order): boolean {
    return order.status === OrderStatus.CREATED || order.status === OrderStatus.DECLINED;
  }

  orderError(orderId: number): string {
    return this.orderErrors()[orderId] || '';
  }

  private setOrderError(orderId: number, message: string): void {
    this.orderErrors.set({ ...this.orderErrors(), [orderId]: message });
  }

  private clearOrderError(orderId: number): void {
    const next = { ...this.orderErrors() };
    delete next[orderId];
    this.orderErrors.set(next);
  }

  submit(id: number): void {
    this.clearOrderError(id);
    this.orderService.submit(id).subscribe({
      next: () => {
        this.successMessage.set('Order submitted — awaiting warehouse approval.');
        this.loadItems();
        this.loadOrders();
      },
      error: (err) => this.setOrderError(id, parseApiError(err, 'Failed to submit order.'))
    });
  }

  cancel(id: number): void {
    if (!confirm('Cancel this order? The order stays in your history with status Canceled.')) return;
    this.clearOrderError(id);
    this.orderService.cancel(id).subscribe({
      next: () => {
        this.successMessage.set('Order canceled.');
        this.loadItems();     // <-- was missing before
        this.loadOrders();
      },
      error: (err) => this.setOrderError(id, parseApiError(err, 'Failed to cancel order.'))
    });
  }

  addItem(orderId: number): void {
    const order = this.orders().find((o) => o.id === orderId);
    const itemId = this.addItemSelections()[orderId];
    const quantity = this.addQtySelections()[orderId] || 1;
    const deadlineDate = order?.items[0]?.deadlineDate || this.addDeadlineSelections()[orderId];
    if (!itemId || !deadlineDate) return;

    this.clearOrderError(orderId);
    this.orderService.addItem(orderId, itemId, quantity, deadlineDate).subscribe({
      next: () => {
        this.loadItems();
        this.loadOrders();
      },
      error: (err) => this.setOrderError(orderId, parseApiError(err, 'Failed to add item.'))
    });
  }

  removeItem(orderId: number, orderItemId: number): void {
    this.clearOrderError(orderId);
    this.orderService.removeItem(orderId, orderItemId).subscribe({
      next: () => {
        this.loadItems();
        this.loadOrders();
      },
      error: (err) => this.setOrderError(orderId, parseApiError(err, 'Failed to remove item.'))
    });
  }

  modifyQuantity(orderId: number, orderItemId: number, event: Event): void {
    const value = Number((event.target as HTMLInputElement).value);
    if (!value || value < 1) return;

    this.clearOrderError(orderId);
    this.orderService.modifyQuantity(orderId, orderItemId, value).subscribe({
      next: () => {
        this.loadItems();
        this.loadOrders();
      },
      error: (err) => {
        this.setOrderError(orderId, parseApiError(err, 'Failed to update quantity.'));
        this.loadOrders();
      }
    });
  }
 

  itemsSummary(order: Order): string {
    return order.items?.map((i) => `${i.itemName} ×${i.requestedQuantity}`).join(', ') || '(no items)';
  }

  statusLabel(status: OrderStatus): string {
    return ORDER_STATUS_LABELS[status] || status;
  }

  formatDate(value?: string | null): string {
    if (!value) return '—';
    return value.replace('T', ' ').slice(0, 16);
  }

  orderDateLabel(order: Order): string {
    return order.submittedDate
      ? `Submitted ${this.formatDate(order.submittedDate)}`
      : `Created ${this.formatDate(order.createdDate)}`;
  }

  onStatusFilterChange(event: Event): void {
    const value = (event.target as HTMLSelectElement)?.value || '';
    this.statusFilter.set(value);
    this.loadOrders();
  }

  onAddItemSelectionChange(orderId: number, event: Event): void {
    const value = (event.target as HTMLSelectElement)?.value;
    if (!value) return;
    this.addItemSelections.set({ ...this.addItemSelections(), [orderId]: +value });
  }

  onAddQtyChange(orderId: number, event: Event): void {
    const value = (event.target as HTMLInputElement)?.value;
    if (!value) return;
    const max = this.maxQuantityForAddItem(orderId);
    this.addQtySelections.set({
      ...this.addQtySelections(),
      [orderId]: Math.min(+value, max)
    });
  }

  onAddDeadlineChange(orderId: number, event: Event): void {
    const value = (event.target as HTMLInputElement)?.value;
    if (!value) return;
    this.addDeadlineSelections.set({ ...this.addDeadlineSelections(), [orderId]: value });
  }
}

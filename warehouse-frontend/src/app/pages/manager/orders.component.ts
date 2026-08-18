import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { ManagerOrderService } from '../../services/manager-order.service';
import { NavbarComponent } from '../../shared/navbar.component';
import { FlashMessageComponent } from '../../shared/flash-message.component';
import { parseApiError } from '../../core/api-error';
import {
  DeliverySchedulingInfo,
  Order,
  OrderStatus,
  ORDER_STATUS_LABELS,
  OrderSummary,
  Truck
} from '../../models';

@Component({
  selector: 'app-manager-orders',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NavbarComponent, FlashMessageComponent],
  templateUrl: './orders.component.html',
  styleUrl: './orders.component.css'
})
export class ManagerOrdersComponent {
  readonly orders = signal<OrderSummary[]>([]);
  readonly statusFilter = signal('');
  readonly statuses = Object.values(OrderStatus);
  readonly OrderStatus = OrderStatus;

  readonly detailOrder = signal<Order | null>(null);
  readonly detailLoading = signal(false);

  readonly schedulingOrderId = signal<number | null>(null);
  readonly schedulingOrder = signal<Order | null>(null);
  readonly schedulingInfo = signal<DeliverySchedulingInfo | null>(null);
  readonly trucks = signal<Truck[]>([]);
  readonly selectedDate = signal('');
  readonly selectedTruckIds = signal<number[]>([]);

  readonly schedulingLoading = signal(false);
  readonly schedulingError = signal<string>('');
  readonly operationLoading = signal<number | null>(null);
  readonly operationError = signal<string>('');
  readonly successMessage = signal<string>('');

  private static readonly SUCCESS_MESSAGE_MS = 4000;
  private static readonly ERROR_MESSAGE_MS = 5000;

  private successMessageTimeout?: ReturnType<typeof setTimeout>;

  constructor(private readonly managerOrderService: ManagerOrderService) {
    this.loadOrders();
  }

  loadOrders(): void {
    this.managerOrderService.list(this.statusFilter() || undefined).subscribe({
      next: (data) => this.orders.set(data),
      error: (err) => {
        console.error('Failed to load orders:', err);
        this.operationError.set(parseApiError(err, 'Failed to load orders. Please try again.'));
        this.clearErrorMessage();
      }
    });
  }

  viewDetail(orderId: number): void {
    if (this.detailOrder()?.id === orderId) {
      this.detailOrder.set(null);
      return;
    }
    this.detailLoading.set(true);
    this.managerOrderService.getDetail(orderId).subscribe({
      next: (order) => {
        this.detailOrder.set(order);
        this.detailLoading.set(false);
      },
      error: () => {
        this.operationError.set('Failed to load order details.');
        this.detailLoading.set(false);
        this.clearErrorMessage();
      }
    });
  }

  approve(id: number): void {
    this.runOrderOperation(id, this.managerOrderService.approve(id), 'approve');
  }

  decline(id: number): void {
    const reason = prompt('Reason for declining (required):')?.trim() || '';
    if (!reason) {
      this.operationError.set('A decline reason is required.');
      this.clearErrorMessage();
      return;
    }
    this.runOrderOperation(id, this.managerOrderService.decline(id, reason), 'decline');
  }

  private runOrderOperation(id: number, operation: Observable<Order>, verb: string): void {
    this.operationLoading.set(id);
    this.operationError.set('');
    operation.subscribe({
      next: () => {
        this.operationLoading.set(null);
        this.showSuccessMessage(`Order ${verb}d successfully!`);
        if (this.detailOrder()?.id === id) {
          this.managerOrderService.getDetail(id).subscribe((order) => this.detailOrder.set(order));
        }
        this.loadOrders();
      },
      error: (err) => {
        this.operationLoading.set(null);
        this.operationError.set(parseApiError(err, `Failed to ${verb} order. Please try again.`));
        this.clearErrorMessage();
      }
    });
  }

  openScheduling(orderId: number): void {
    this.schedulingOrderId.set(orderId);
    this.schedulingError.set('');
    this.selectedTruckIds.set([]);
    this.schedulingLoading.set(true);
    this.detailOrder.set(null);

    this.managerOrderService.getDetail(orderId).subscribe({
      next: (order) => {
        this.schedulingOrder.set(order);
        this.loadSchedulingInfo(orderId);
      },
      error: () => {
        this.schedulingError.set('Failed to load order details.');
        this.schedulingLoading.set(false);
      }
    });
  }

  private loadSchedulingInfo(orderId: number): void {
    this.managerOrderService.schedulingInfo(orderId).subscribe({
      next: (info) => {
        this.schedulingInfo.set(info);
        this.selectedDate.set(info.availableDates[0] || '');
        if (info.availableDates[0]) {
          this.loadTrucksForDate(orderId, info.availableDates[0]);
        } else {
          this.trucks.set([]);
          this.schedulingLoading.set(false);
        }
      },
      error: (err) => {
        this.schedulingError.set(parseApiError(err, 'Failed to load scheduling information.'));
        this.schedulingLoading.set(false);
      }
    });
  }

  private loadTrucksForDate(orderId: number, date: string): void {
    this.schedulingLoading.set(true);
    this.selectedTruckIds.set([]);
    this.managerOrderService.availableTrucks(orderId, date).subscribe({
      next: (trucks) => {
        this.trucks.set(trucks);
        this.schedulingError.set('');
        this.schedulingLoading.set(false);
      },
      error: (err) => {
        this.trucks.set([]);
        this.schedulingError.set(parseApiError(err, 'Failed to load available trucks.'));
        this.schedulingLoading.set(false);
      }
    });
  }

  closeScheduling(): void {
    this.schedulingOrderId.set(null);
    this.schedulingOrder.set(null);
    this.schedulingInfo.set(null);
    this.schedulingError.set('');
    this.selectedTruckIds.set([]);
    this.trucks.set([]);
  }

  toggleTruck(id: number): void {
    const current = this.selectedTruckIds();
    const idx = current.indexOf(id);
    if (idx >= 0) {
      this.selectedTruckIds.set(current.filter((_, i) => i !== idx));
    } else {
      this.selectedTruckIds.set([...current, id]);
    }
  }

  selectedTruckVolume(): number {
    return this.trucks()
      .filter((t) => this.selectedTruckIds().includes(t.id))
      .reduce((sum, t) => sum + t.containerVolume, 0);
  }

  scheduleDelivery(): void {
    const orderId = this.schedulingOrderId();
    const date = this.selectedDate();
    const truckIds = this.selectedTruckIds();

    if (!orderId) {
      this.schedulingError.set('Order ID is missing.');
      return;
    }
    if (!date) {
      this.schedulingError.set('Please select a delivery date.');
      return;
    }
    if (truckIds.length === 0) {
      this.schedulingError.set('Please select at least one truck for delivery.');
      return;
    }
    const required = this.schedulingInfo()?.requiredVolume ?? 0;
    if (this.selectedTruckVolume() < required) {
      this.schedulingError.set(
        `Selected trucks (${this.formatVolume(this.selectedTruckVolume())}) cannot carry the order (${this.formatVolume(required)}).`
      );
      return;
    }

    this.schedulingLoading.set(true);
    this.schedulingError.set('');

    this.managerOrderService.scheduleDelivery(orderId, date, truckIds).subscribe({
      next: () => {
        this.schedulingLoading.set(false);
        this.closeScheduling();
        this.showSuccessMessage('Delivery scheduled successfully!');
        this.loadOrders();
      },
      error: (err) => {
        this.schedulingLoading.set(false);
        this.schedulingError.set(parseApiError(err, 'Failed to schedule delivery. Please check your selections and try again.'));
      }
    });
  }

  orderVolume(order: Order | null): number {
    if (!order?.items?.length) return 0;
    return order.items.reduce(
      (total, line) => total + (line.packageVolume ?? 0) * line.requestedQuantity,
      0
    );
  }

  lineVolume(line: Order['items'][number]): number {
    return (line.packageVolume ?? 0) * line.requestedQuantity;
  }

  formatDate(value?: string | null): string {
    if (!value) return '—';
    return value.replace('T', ' ').slice(0, 16);
  }

  formatVolume(value: number): string {
    return `${value.toFixed(2)} m³`;
  }

  sortLabel(order: OrderSummary): string {
    return order.submittedDate
      ? `Submitted ${this.formatDate(order.submittedDate)}`
      : `Created ${this.formatDate(order.createdDate)}`;
  }

  statusLabel(status: OrderStatus): string {
    return ORDER_STATUS_LABELS[status] || status;
  }

  onStatusFilterChange(event: Event): void {
    const value = (event.target as HTMLSelectElement)?.value || '';
    this.statusFilter.set(value);
    this.detailOrder.set(null);
    this.loadOrders();
  }

  onDeliveryDateChange(event: Event): void {
    const value = (event.target as HTMLSelectElement)?.value || '';
    this.selectedDate.set(value);
    const orderId = this.schedulingOrderId();
    if (orderId && value) {
      this.loadTrucksForDate(orderId, value);
    }
  }

  private showSuccessMessage(message: string): void {
    this.successMessage.set(message);
    if (this.successMessageTimeout) clearTimeout(this.successMessageTimeout);
    this.successMessageTimeout = setTimeout(() => {
      this.successMessage.set('');
    }, ManagerOrdersComponent.SUCCESS_MESSAGE_MS);
  }

  private clearErrorMessage(): void {
    setTimeout(() => {
      if (this.operationError() === '') return;
      this.operationError.set('');
    }, ManagerOrdersComponent.ERROR_MESSAGE_MS);
  }
}

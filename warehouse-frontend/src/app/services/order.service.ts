import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Order, CreateOrderItemRequest } from '../models';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly base = `${environment.apiUrl}/orders`;

  constructor(private readonly http: HttpClient) {}

  myOrders(status?: string): Observable<Order[]> {
    const url = status ? `${this.base}?status=${status}` : this.base;
    return this.http.get<Order[]>(url);
  }

  create(items: CreateOrderItemRequest[]): Observable<Order> {
    return this.http.post<Order>(this.base, { items });
  }

  submit(orderId: number): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/submit`, {});
  }

  cancel(orderId: number): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/cancel`, {});
  }

  addItem(
    orderId: number,
    itemId: number,
    quantity: number,
    deadlineDate?: string | null
  ): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/items`, { itemId, quantity, deadlineDate });
  }

  removeItem(orderId: number, orderItemId: number): Observable<Order> {
    return this.http.delete<Order>(`${this.base}/${orderId}/items/${orderItemId}`, {
      responseType: 'json'
    });
  }

  modifyQuantity(orderId: number, orderItemId: number, quantity: number): Observable<Order> {
    return this.http.patch<Order>(`${this.base}/${orderId}/items/${orderItemId}/quantity`, { quantity });
  }
}

import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { DeliverySchedulingInfo, Order, OrderSummary, Truck } from '../models';

@Injectable({ providedIn: 'root' })
export class ManagerOrderService {
  private readonly base = `${environment.apiUrl}/manager/orders`;

  constructor(private readonly http: HttpClient) {}

  list(status?: string): Observable<OrderSummary[]> {
    const url = status ? `${this.base}?status=${status}` : this.base;
    return this.http.get<OrderSummary[]>(url);
  }

  getDetail(orderId: number): Observable<Order> {
    return this.http.get<Order>(`${this.base}/${orderId}`);
  }

  approve(orderId: number): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/approve`, {});
  }

  decline(orderId: number, reason: string): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/decline`, { reason });
  }

  schedulingInfo(orderId: number): Observable<DeliverySchedulingInfo> {
    return this.http.get<DeliverySchedulingInfo>(`${this.base}/${orderId}/delivery/scheduling-info`);
  }

  availableTrucks(orderId: number, date: string): Observable<Truck[]> {
    return this.http.get<Truck[]>(`${this.base}/${orderId}/delivery/available-trucks`, {
      params: { date }
    });
  }

  scheduleDelivery(orderId: number, date: string, truckIds: number[]): Observable<Order> {
    return this.http.post<Order>(`${this.base}/${orderId}/delivery/schedule`, { date, truckIds });
  }
}

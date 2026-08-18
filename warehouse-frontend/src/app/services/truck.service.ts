import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { Truck } from '../models';

@Injectable({ providedIn: 'root' })
export class TruckService {
  private readonly base = `${environment.apiUrl}/trucks`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<Truck[]> {
    return this.http.get<Truck[]>(this.base);
  }

  create(truck: Omit<Truck, 'id'>): Observable<Truck> {
    return this.http.post<Truck>(this.base, truck);
  }

  update(id: number, truck: Omit<Truck, 'id'>): Observable<Truck> {
    return this.http.put<Truck>(`${this.base}/${id}`, truck);
  }

  delete(id: number): Observable<void> {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' }).pipe(
      map(() => undefined)
    );
  }
}

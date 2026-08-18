import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { Item } from '../models';

@Injectable({ providedIn: 'root' })
export class ItemService {
  private readonly base = `${environment.apiUrl}/items`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<Item[]> {
    return this.http.get<Item[]>(this.base);
  }

  getOne(id: number): Observable<Item> {
    return this.http.get<Item>(`${this.base}/${id}`);
  }

  create(item: Omit<Item, 'id'>): Observable<Item> {
    return this.http.post<Item>(this.base, item);
  }

  update(id: number, item: Omit<Item, 'id'>): Observable<Item> {
    return this.http.put<Item>(`${this.base}/${id}`, item);
  }

  delete(id: number): Observable<void> {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' }).pipe(
      map(() => undefined)
    );
  }
}

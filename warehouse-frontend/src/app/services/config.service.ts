import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ConfigService {
  private readonly base = `${environment.apiUrl}/config`;

  constructor(private readonly http: HttpClient) {}

  getSchedulingWindowDays(): Observable<number> {
    return this.http.get<number>(`${this.base}/scheduling-window`);
  }

  setSchedulingWindowDays(days: number): Observable<number> {
    return this.http.put<number>(`${this.base}/scheduling-window?days=${days}`, {});
  }
}

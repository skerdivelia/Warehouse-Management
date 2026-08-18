import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { User, CreateUserRequest } from '../models';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly base = `${environment.apiUrl}/users`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<User[]> {
    return this.http.get<User[]>(this.base);
  }

  create(user: CreateUserRequest): Observable<User> {
    return this.http.post<User>(this.base, user);
  }

  update(id: number, user: Omit<CreateUserRequest, 'password'>): Observable<User> {
    return this.http.put<User>(`${this.base}/${id}`, user);
  }

  setEnabled(id: number, enabled: boolean): Observable<User> {
    return this.http.patch<User>(`${this.base}/${id}/enabled?enabled=${enabled}`, {});
  }

  delete(id: number): Observable<void> {
    return this.http.delete(`${this.base}/${id}`, { responseType: 'text' }).pipe(
      map(() => undefined)
    );
  }
}

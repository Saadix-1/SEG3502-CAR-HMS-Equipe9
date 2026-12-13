import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { HikeFilters, HikeSummary, MyRegistration, RegisterHikerRequest, SignUpResponse } from './models';

/** Appels REST des cas UC-01, UC-02, UC-05 et UC-06. */
@Injectable({ providedIn: 'root' })
export class HikesService {
  private readonly http = inject(HttpClient);

  browse(filters: HikeFilters): Observable<HikeSummary[]> {
    let params = new HttpParams();
    for (const [key, value] of Object.entries(filters)) {
      if (value) params = params.set(key, value);
    }
    return this.http.get<HikeSummary[]>('/api/hikes', { params });
  }

  signUp(hikeId: string): Observable<SignUpResponse> {
    return this.http.post<SignUpResponse>(`/api/hikes/${hikeId}/registrations`, {});
  }

  cancelSignUp(hikeId: string): Observable<void> {
    return this.http.delete<void>(`/api/hikes/${hikeId}/registrations/me`);
  }

  myRegistrations(): Observable<MyRegistration[]> {
    return this.http.get<MyRegistration[]>('/api/me/registrations');
  }

  registerHiker(request: RegisterHikerRequest): Observable<{ email: string }> {
    return this.http.post<{ email: string }>('/api/hikers', request);
  }
}

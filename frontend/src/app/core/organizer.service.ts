import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface OrganizedHike {
  id: string;
  title: string;
  description: string;
  trailName: string;
  startDateTime: string;
  registrationDeadline: string;
  durationMinutes: number;
  status: string;
}

export interface CreateHikeRequest {
  title: string;
  description: string;
  trailId: string;
  startDateTime: string;
  durationMinutes: number;
  registrationDeadline: string;
  capacity: number;
}

@Injectable({ providedIn: 'root' })
export class OrganizerService {
  private readonly http = inject(HttpClient);

  getHikes() {
    return this.http.get<OrganizedHike[]>(
      '/api/me/organized-hikes'
    );
  }

  createHike(request: CreateHikeRequest) {
    return this.http.post<{ hikeId: string }>(
      '/api/hikes',
      request
    );
  }

  cancelHike(hikeId: string, reason: string) {
    return this.http.post<void>(
      `/api/hikes/${encodeURIComponent(hikeId)}/cancellation`,
      { cancellationReason: reason }
    );
  }
}

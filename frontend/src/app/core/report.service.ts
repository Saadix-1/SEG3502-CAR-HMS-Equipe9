import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface TrailUsageReport {
  trailId: string;
  trailName: string;
  startDate: string;
  endDate: string;
  totalHikes: number;
  totalParticipants: number;
  cancelledHikes: number;
}

@Injectable({ providedIn: 'root' })
export class ReportService {

  private readonly http = inject(HttpClient);

  generateReport(
    trailId: string,
    startDate: string,
    endDate: string
  ) {
    return this.http.get<TrailUsageReport>(
      '/api/admin/reports/trail-usage',
      {
        params: {
          trailId,
          startDate,
          endDate
        }
      }
    );
  }
}

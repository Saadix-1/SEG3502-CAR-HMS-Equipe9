import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface HikerProfile {
  email: string;
  fullName: string;
  phone: string;
  address: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  skillLevel: string;
  membershipStatus: string;
  certificateNumber: string | null;
  certificateIssueDate: string | null;
  certificateExpiryDate: string | null;
  organizerLevel: string | null;
}

export interface UpdateProfileRequest {
  fullName: string;
  phone: string;
  address: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
}

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly http = inject(HttpClient);

  getProfile() {
    return this.http.get<HikerProfile>('/api/me/profile');
  }

  updateProfile(profile: UpdateProfileRequest) {
    return this.http.put<HikerProfile>(
      '/api/me/profile',
      profile
    );
  }

  getMember(email: string) {
    return this.http.get<HikerProfile>(
      `/api/admin/hikers/${encodeURIComponent(email)}`
    );
  }

  updateMember(email: string, changes: object) {
    return this.http.put<HikerProfile>(
      `/api/admin/hikers/${encodeURIComponent(email)}`,
      { ...changes, hikerEmail: email }
    );
  }
}

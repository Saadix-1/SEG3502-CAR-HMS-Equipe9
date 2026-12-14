import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  ProfileService,
  HikerProfile
} from '../core/profile.service';

@Component({
  selector: 'app-profile-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <h1>Mon profil</h1>

    <p>Consultez et modifiez vos informations personnelles.</p>

    <p *ngIf="loading">Chargement du profil...</p>
    <p *ngIf="error" class="error">{{ error }}</p>
    <p *ngIf="success" class="success">{{ success }}</p>

    <div *ngIf="profile as p" class="profile-grid">

      <form class="profile-card"
            #profileForm="ngForm"
            (ngSubmit)="save()">

        <h2>Informations personnelles</h2>

        <label for="fullName">Nom complet</label>
        <input id="fullName"
               name="fullName"
               [(ngModel)]="p.fullName"
               required>

        <label for="email">Adresse électronique</label>
        <input id="email"
               [value]="p.email"
               readonly>

        <label for="phone">Téléphone</label>
        <input id="phone"
               name="phone"
               type="tel"
               [(ngModel)]="p.phone"
               required>

        <label for="address">Adresse</label>
        <input id="address"
               name="address"
               [(ngModel)]="p.address"
               required>

        <h2>Contact d'urgence</h2>

        <label for="contactName">Nom du contact</label>
        <input id="contactName"
               name="contactName"
               [(ngModel)]="p.emergencyContactName"
               required>

        <label for="contactPhone">Téléphone du contact</label>
        <input id="contactPhone"
               name="contactPhone"
               type="tel"
               [(ngModel)]="p.emergencyContactPhone"
               required>

        <button type="submit"
                [disabled]="profileForm.invalid || saving">
          {{ saving ? 'Enregistrement...' :
             'Enregistrer les modifications' }}
        </button>
      </form>

      <section class="profile-card membership">
        <h2>Informations d'adhésion</h2>

        <p><strong>Niveau :</strong> {{ p.skillLevel }}</p>

        <p>
          <strong>Statut :</strong>
          {{ p.membershipStatus === 'ACTIVE'
             ? 'Actif' : 'Inactif' }}
        </p>

        <div *ngIf="p.certificateNumber">
          <h2>Certificat d'organisateur</h2>
          <p>Numéro : {{ p.certificateNumber }}</p>
          <p>Niveau : {{ p.organizerLevel }}</p>
          <p>Délivré le : {{ p.certificateIssueDate }}</p>
          <p>Expiration : {{ p.certificateExpiryDate }}</p>
        </div>
      </section>

    </div>
  `,
  styles: [`
    .profile-grid {
      display: grid;
      grid-template-columns: 2fr 1fr;
      gap: 20px;
      max-width: 1000px;
      align-items: start;
    }

    .profile-card {
      background: white;
      border: 1px solid #d9ded8;
      border-radius: 10px;
      padding: 22px;
    }

    h2 {
      font-size: 1.15rem;
      margin: 0 0 18px;
    }

    form h2:not(:first-child) {
      margin-top: 24px;
    }

    label {
      display: block;
      margin: 12px 0 5px;
    }

    input {
      box-sizing: border-box;
      width: 100%;
      padding: 10px;
      border: 1px solid #ccd3ce;
      border-radius: 5px;
      font: inherit;
    }

    input[readonly] {
      background: #f1f3f1;
    }

    button {
      width: 100%;
      margin-top: 22px;
      padding: 12px;
      background: #30654f;
      color: white;
      border: 0;
      border-radius: 5px;
      cursor: pointer;
      font: inherit;
    }

    button:disabled {
      opacity: .55;
      cursor: not-allowed;
    }

    .success {
      color: #24613f;
      background: #e6f3e9;
      padding: 12px;
      border-radius: 5px;
    }

    .error {
      color: #a12626;
      background: #fceaea;
      padding: 12px;
      border-radius: 5px;
    }

    @media (max-width: 700px) {
      .profile-grid {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class ProfilePageComponent implements OnInit {
  private readonly service = inject(ProfileService);

  profile: HikerProfile | null = null;
  loading = true;
  saving = false;
  error = '';
  success = '';

  ngOnInit(): void {
    this.service.getProfile().subscribe({
      next: profile => {
        this.profile = profile;
        this.loading = false;
      },
      error: () => {
        this.error = 'Impossible de charger le profil.';
        this.loading = false;
      }
    });
  }

  save(): void {
    if (!this.profile || this.saving) {
      return;
    }

    this.saving = true;
    this.error = '';
    this.success = '';

    const p = this.profile;

    this.service.updateProfile({
      fullName: p.fullName,
      phone: p.phone,
      address: p.address,
      emergencyContactName: p.emergencyContactName,
      emergencyContactPhone: p.emergencyContactPhone
    }).subscribe({
      next: profile => {
        this.profile = profile;
        this.success = 'Votre profil a été mis à jour.';
        this.saving = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de modifier le profil.';
        this.saving = false;
      }
    });
  }
}

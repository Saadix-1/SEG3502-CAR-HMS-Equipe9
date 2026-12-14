import { TrailReportComponent } from './trail-report.component';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  ProfileService,
  HikerProfile
} from '../core/profile.service';

@Component({
  selector: 'app-admin-page',
  standalone: true,
  imports: [CommonModule, FormsModule, TrailReportComponent],
  template: `
    <h1>Administration</h1>

    <app-trail-report></app-trail-report>

    <section class="panel">
      <h2>Traitements automatiques</h2>

      <p>
        Fermer les inscriptions arrivées à échéance
        et envoyer les rappels de randonnée.
      </p>

      <button type="button"
              [disabled]="schedulerBusy"
              (click)="runScheduler()">
        {{ schedulerBusy
          ? 'Traitement en cours...'
          : 'Exécuter les traitements automatiques' }}
      </button>

      <p *ngIf="schedulerMessage" class="success">
        {{ schedulerMessage }}
      </p>

      <p *ngIf="schedulerError" class="error">
        {{ schedulerError }}
      </p>
    </section>

    <section class="panel">
      <h2>Gestion des membres</h2>

      <form (ngSubmit)="search()" class="search">
        <label for="email">Courriel du membre</label>

        <input id="email"
               name="email"
               type="email"
               [(ngModel)]="email"
               placeholder="randonneur@cairn.ca"
               required>

        <button type="submit"
                [disabled]="!email.trim() || busy">
          Rechercher
        </button>
      </form>

      <p *ngIf="error" class="error">{{ error }}</p>
      <p *ngIf="success" class="success">{{ success }}</p>
    </section>

    <div *ngIf="member as m" class="columns">

      <section class="panel">
        <h2>Informations du membre</h2>

        <p><strong>Nom :</strong> {{ m.fullName }}</p>
        <p><strong>Courriel :</strong> {{ m.email }}</p>
        <p><strong>Téléphone :</strong> {{ m.phone }}</p>
        <p><strong>Adresse :</strong> {{ m.address }}</p>
        <p><strong>Niveau :</strong> {{ m.skillLevel }}</p>

        <form (ngSubmit)="saveMembership()">
          <label for="status">Statut d'adhésion</label>

          <select id="status"
                  name="status"
                  [(ngModel)]="membershipStatus">
            <option value="ACTIVE">Actif</option>
            <option value="INACTIVE">Inactif</option>
          </select>

          <button type="submit" [disabled]="busy">
            Enregistrer le statut
          </button>
        </form>
      </section>

      <section class="panel">
        <h2>Certificat d'organisateur</h2>

        <form #certificateForm="ngForm"
              (ngSubmit)="saveCertificate()">

          <label for="number">Numéro du certificat</label>
          <input id="number"
                 name="number"
                 [(ngModel)]="certificateNumber"
                 required>

          <label for="issueDate">Date de délivrance</label>
          <input id="issueDate"
                 name="issueDate"
                 type="date"
                 [(ngModel)]="certificateIssueDate"
                 required>

          <label for="expiryDate">Date d'expiration</label>
          <input id="expiryDate"
                 name="expiryDate"
                 type="date"
                 [(ngModel)]="certificateExpiryDate"
                 required>

          <label for="level">Niveau d'organisateur</label>

          <select id="level"
                  name="level"
                  [(ngModel)]="organizerLevel"
                  required>
            <option value="">Sélectionner un niveau</option>
            <option value="débutant">Débutant</option>
            <option value="intermédiaire">Intermédiaire</option>
            <option value="avancé">Avancé</option>
            <option value="expert">Expert</option>
          </select>

          <button type="submit"
                  [disabled]="certificateForm.invalid || busy">
            Enregistrer le certificat
          </button>
        </form>
      </section>

    </div>
  `,
  styles: [`
    .panel {
      background: white;
      border: 1px solid #d9ded8;
      border-radius: 10px;
      padding: 22px;
      margin-bottom: 20px;
    }

    .columns {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 20px;
      align-items: start;
    }

    h2 {
      font-size: 1.2rem;
      margin-top: 0;
    }

    label {
      display: block;
      margin: 12px 0 6px;
    }

    input, select {
      box-sizing: border-box;
      width: 100%;
      padding: 10px;
      border: 1px solid #ccd3ce;
      border-radius: 5px;
      font: inherit;
    }

    button {
      margin-top: 16px;
      padding: 11px 18px;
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

    .error {
      color: #a12626;
      background: #fceaea;
      padding: 12px;
      border-radius: 5px;
    }

    .success {
      color: #24613f;
      background: #e6f3e9;
      padding: 12px;
      border-radius: 5px;
    }

    @media (max-width: 700px) {
      .columns {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class AdminPageComponent {
  private readonly service = inject(ProfileService);

  email = '';
  member: HikerProfile | null = null;

  membershipStatus = 'ACTIVE';
  certificateNumber = '';
  certificateIssueDate = '';
  certificateExpiryDate = '';
  organizerLevel = '';

  busy = false;
  error = '';
  success = '';

  search(): void {
    if (this.busy || !this.email.trim()) return;

    this.busy = true;
    this.error = '';
    this.success = '';
    this.member = null;

    this.service.getMember(
      this.email.trim().toLowerCase()
    ).subscribe({
      next: member => {
        this.loadMember(member);
        this.busy = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de trouver ce membre.';
        this.busy = false;
      }
    });
  }

  private loadMember(member: HikerProfile): void {
    this.member = member;
    this.membershipStatus = member.membershipStatus;
    this.certificateNumber = member.certificateNumber || '';
    this.certificateIssueDate = member.certificateIssueDate || '';
    this.certificateExpiryDate = member.certificateExpiryDate || '';
    this.organizerLevel = member.organizerLevel || '';
  }

  saveMembership(): void {
    this.update(
      { membershipStatus: this.membershipStatus },
      "Le statut d'adhésion a été mis à jour."
    );
  }

  saveCertificate(): void {
    if (this.certificateExpiryDate <= this.certificateIssueDate) {
      this.success = '';
      this.error =
        "La date d'expiration doit suivre la date de délivrance.";
      return;
    }

    this.update({
      certificateNumber: this.certificateNumber.trim(),
      certificateIssueDate: this.certificateIssueDate,
      certificateExpiryDate: this.certificateExpiryDate,
      organizerLevel: this.organizerLevel
    }, "Le certificat d'organisateur a été enregistré.");
  }

  private update(changes: object, message: string): void {
    if (!this.member || this.busy) return;

    this.busy = true;
    this.error = '';
    this.success = '';

    this.service.updateMember(
      this.member.email,
      changes
    ).subscribe({
      next: member => {
        this.loadMember(member);
        this.success = message;
        this.busy = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de modifier ce membre.';
        this.busy = false;
      }
    });
  }

  private readonly http = inject(HttpClient);

  schedulerBusy = false;
  schedulerMessage = '';
  schedulerError = '';

  runScheduler(): void {
    if (this.schedulerBusy) return;

    this.schedulerBusy = true;
    this.schedulerMessage = '';
    this.schedulerError = '';

    this.http.post<{ message: string }>(
      '/api/admin/scheduler/run',
      {}
    ).subscribe({
      next: response => {
        this.schedulerMessage = response.message;
        this.schedulerBusy = false;
      },
      error: err => {
        this.schedulerError = err.error?.message
          || 'Impossible de lancer les traitements.';
        this.schedulerBusy = false;
      }
    });
  }
}

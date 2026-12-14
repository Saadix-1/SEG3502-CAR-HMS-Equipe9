import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  OrganizerService,
  OrganizedHike,
  CreateHikeRequest
} from '../core/organizer.service';

@Component({
  selector: 'app-organizer-page',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <h1>Mes randonnées organisées</h1>

    <p *ngIf="error" class="error">{{ error }}</p>
    <p *ngIf="success" class="success">{{ success }}</p>

    <section class="panel">
      <h2>Créer une randonnée</h2>

      <form #hikeForm="ngForm" (ngSubmit)="create()">

        <label for="title">Titre</label>
        <input id="title"
               name="title"
               [(ngModel)]="form.title"
               required>

        <label for="description">Description</label>
        <textarea id="description"
                  name="description"
                  [(ngModel)]="form.description"
                  rows="4"
                  required></textarea>

        <label for="trail">Sentier</label>
        <select id="trail"
                name="trail"
                [(ngModel)]="form.trailId"
                required>
          <option value="">Choisir un sentier</option>
          <option *ngFor="let trail of trails"
                  [value]="trail.id">
            {{ trail.name }}
          </option>
        </select>

        <div class="columns">

          <div>
            <label for="start">Date et heure du départ</label>
            <input id="start"
                   name="start"
                   type="datetime-local"
                   [(ngModel)]="form.startDateTime"
                   required>
          </div>

          <div>
            <label for="deadline">Date limite d'inscription</label>
            <input id="deadline"
                   name="deadline"
                   type="datetime-local"
                   [(ngModel)]="form.registrationDeadline"
                   required>
          </div>

          <div>
            <label for="duration">Durée en minutes</label>
            <input id="duration"
                   name="duration"
                   type="number"
                   min="1"
                   [(ngModel)]="form.durationMinutes"
                   required>
          </div>

          <div>
            <label for="capacity">Nombre maximal de participants</label>
            <input id="capacity"
                   name="capacity"
                   type="number"
                   min="1"
                   [(ngModel)]="form.capacity"
                   required>
          </div>

        </div>

        <button type="submit"
                [disabled]="hikeForm.invalid || busy">
          Créer la randonnée
        </button>
      </form>
    </section>

    <section class="panel">
      <h2>Mes randonnées</h2>

      <p *ngIf="loading">Chargement...</p>

      <p *ngIf="!loading && hikes.length === 0">
        Aucune randonnée organisée.
      </p>

      <article *ngFor="let hike of hikes" class="hike">

        <div class="hike-header">
          <h3>{{ hike.title }}</h3>

          <span class="status"
                [class.cancelled]="hike.status === 'ANNULEE'">
            {{ statusLabel(hike.status) }}
          </span>
        </div>

        <p>{{ hike.description }}</p>
        <p><strong>Sentier :</strong> {{ hike.trailName }}</p>

        <p>
          <strong>Départ :</strong>
          {{ hike.startDateTime | date:'dd/MM/yyyy HH:mm' }}
        </p>

        <p>
          <strong>Date limite :</strong>
          {{ hike.registrationDeadline | date:'dd/MM/yyyy HH:mm' }}
        </p>

        <p>
          <strong>Durée :</strong>
          {{ hike.durationMinutes }} minutes
        </p>

        <button *ngIf="canCancel(hike) && selectedId !== hike.id"
                type="button"
                class="danger"
                [disabled]="busy"
                (click)="selectHike(hike.id)">
          Annuler la randonnée
        </button>

        <form *ngIf="selectedId === hike.id"
              (ngSubmit)="cancel(hike.id)">

          <label>Motif de l'annulation</label>

          <textarea name="reason"
                    [(ngModel)]="reason"
                    rows="3"
                    required></textarea>

          <p>Les participants seront informés par courriel.</p>

          <button type="submit"
                  class="danger"
                  [disabled]="!reason.trim() || busy">
            Confirmer l'annulation
          </button>

          <button type="button"
                  class="secondary"
                  [disabled]="busy"
                  (click)="selectedId = null">
            Retour
          </button>

        </form>

      </article>
    </section>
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
      gap: 16px;
    }

    label {
      display: block;
      margin: 12px 0 6px;
    }

    input, textarea, select {
      box-sizing: border-box;
      width: 100%;
      padding: 10px;
      border: 1px solid #ccd3ce;
      border-radius: 5px;
      font: inherit;
    }

    button {
      margin: 16px 8px 0 0;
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

    .danger {
      background: #a12626;
    }

    .secondary {
      background: #68736d;
    }

    .hike {
      border-top: 1px solid #d9ded8;
      padding: 16px 0;
    }

    .hike-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 10px;
    }

    .status {
      padding: 5px 10px;
      border-radius: 5px;
      background: #e6f3e9;
      color: #24613f;
    }

    .cancelled, .error {
      background: #fceaea;
      color: #a12626;
    }

    .success {
      background: #e6f3e9;
      color: #24613f;
    }

    .error, .success {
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
export class OrganizerPageComponent implements OnInit {
  private readonly service = inject(OrganizerService);

  readonly trails = [
    { id: 'LAC-PINK', name: 'Sentier du Lac-Pink' },
    { id: 'KING', name: 'Sentier King Mountain' },
    { id: 'WOLF', name: 'Sentier des Loups' },
    { id: 'LUSKVILLE', name: 'Sentier des chutes de Luskville' }
  ];

  form: CreateHikeRequest = this.emptyForm();

  hikes: OrganizedHike[] = [];
  loading = true;
  busy = false;
  error = '';
  success = '';
  selectedId: string | null = null;
  reason = '';

  ngOnInit(): void {
    this.loadHikes();
  }

  private emptyForm(): CreateHikeRequest {
    return {
      title: '',
      description: '',
      trailId: '',
      startDateTime: '',
      registrationDeadline: '',
      durationMinutes: 120,
      capacity: 10
    };
  }

  loadHikes(): void {
    this.loading = true;

    this.service.getHikes().subscribe({
      next: hikes => {
        this.hikes = hikes;
        this.loading = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de charger les randonnées.';
        this.loading = false;
      }
    });
  }

  create(): void {
    if (this.busy) return;

    this.error = '';
    this.success = '';

    const start = new Date(this.form.startDateTime);
    const deadline = new Date(this.form.registrationDeadline);

    if (start.getTime() <= Date.now()) {
      this.error = 'Le départ doit être dans le futur.';
      return;
    }

    if (deadline.getTime() >= start.getTime()) {
      this.error = "La date limite doit précéder le départ.";
      return;
    }

    if (start.getTime() - deadline.getTime() > 14 * 86400000) {
      this.error = "La date limite doit être dans les 14 jours précédant le départ.";
      return;
    }

    this.busy = true;

    this.service.createHike(this.form).subscribe({
      next: () => {
        this.success = 'La randonnée a été créée.';
        this.form = this.emptyForm();
        this.busy = false;
        this.loadHikes();
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de créer la randonnée.';
        this.busy = false;
      }
    });
  }

  selectHike(id: string): void {
    this.selectedId = id;
    this.reason = '';
    this.error = '';
    this.success = '';
  }

  canCancel(hike: OrganizedHike): boolean {
    return hike.status !== 'ANNULEE'
      && new Date(hike.startDateTime).getTime() > Date.now();
  }

  cancel(id: string): void {
    if (this.busy || !this.reason.trim()) return;

    this.busy = true;
    this.error = '';
    this.success = '';

    this.service.cancelHike(id, this.reason.trim()).subscribe({
      next: () => {
        this.success = 'La randonnée a été annulée.';
        this.selectedId = null;
        this.reason = '';
        this.busy = false;
        this.loadHikes();
      },
      error: err => {
        this.error = err.error?.message
          || "Impossible d'annuler la randonnée.";
        this.busy = false;
      }
    });
  }

  statusLabel(status: string): string {
    const labels: Record<string, string> = {
      OUVERTE: 'Ouverte',
      COMPLETE: 'Complète',
      FERMEE: 'Fermée',
      ANNULEE: 'Annulée'
    };

    return labels[status] || status;
  }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { HikesService } from '../core/hikes.service';
import { MyRegistration, errorMessage } from '../core/models';

/** UC-06 Annuler une inscription (avant la date limite). */
@Component({
  selector: 'app-my-registrations-page',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <h1>Mes inscriptions</h1>
    @if (message(); as m) { <p class="notice success">{{ m }}</p> }
    @if (error(); as e) { <p class="notice error">{{ e }}</p> }

    @if (registrations().length === 0) {
      <p class="empty">Aucune inscription active. <a routerLink="/hikes">Parcourir les randonnées</a></p>
    } @else {
      <table>
        <thead>
          <tr><th>Randonnée</th><th>Sentier</th><th>Départ</th><th>Statut</th><th>Date limite</th><th></th></tr>
        </thead>
        <tbody>
          @for (r of registrations(); track r.hikeId) {
            <tr>
              <td>{{ r.title }}</td>
              <td>{{ r.trailName }}</td>
              <td>{{ r.startDateTime | date: 'd MMM y, HH:mm' }}</td>
              <td>
                @if (r.status === 'CONFIRMEE') { <span class="badge ok">Confirmée</span> }
                @else { <span class="badge wait">Liste d’attente (n° {{ r.waitlistPosition }})</span> }
              </td>
              <td>{{ r.registrationDeadline | date: 'd MMM y, HH:mm' }}</td>
              <td>
                <button type="button" class="danger" [disabled]="!r.cancellable || busy() === r.hikeId" (click)="cancel(r)"
                        [title]="r.cancellable ? '' : 'La date limite d’inscription est passée'">
                  Annuler
                </button>
              </td>
            </tr>
          }
        </tbody>
      </table>
    }
  `
})
export class MyRegistrationsPageComponent implements OnInit {
  private readonly hikesService = inject(HikesService);

  readonly registrations = signal<MyRegistration[]>([]);
  readonly busy = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.hikesService.myRegistrations().subscribe({
      next: (list) => this.registrations.set(list),
      error: (e) => this.error.set(errorMessage(e))
    });
  }

  cancel(registration: MyRegistration): void {
    if (!confirm(`Annuler votre inscription à « ${registration.title} »?`)) return;
    this.busy.set(registration.hikeId);
    this.message.set(null);
    this.error.set(null);
    this.hikesService.cancelSignUp(registration.hikeId).subscribe({
      next: () => {
        this.busy.set(null);
        this.message.set(`Inscription à « ${registration.title} » annulée.`);
        this.load();
      },
      error: (e) => {
        this.busy.set(null);
        this.error.set(errorMessage(e));
      }
    });
  }
}

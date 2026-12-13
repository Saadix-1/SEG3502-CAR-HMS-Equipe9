import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { HikesService } from '../core/hikes.service';
import { HikeFilters, HikeSummary, errorMessage } from '../core/models';

/** UC-01 Parcourir les randonnées (public) et UC-05 S'inscrire à une randonnée (connecté). */
@Component({
  selector: 'app-hikes-page',
  standalone: true,
  imports: [FormsModule, DatePipe, RouterLink],
  template: `
    <h1>Randonnées ouvertes</h1>

    <form class="filters" (ngSubmit)="search()">
      <label>Sentier <input name="trailName" [(ngModel)]="filters.trailName" placeholder="Nom du sentier" /></label>
      <label>Date <input name="date" type="date" [(ngModel)]="filters.date" /></label>
      <label>Difficulté
        <select name="difficulty" [(ngModel)]="filters.difficulty">
          <option value="">Toutes</option>
          <option value="facile">Facile</option>
          <option value="modéré">Modéré</option>
          <option value="difficile">Difficile</option>
          <option value="très difficile">Très difficile</option>
        </select>
      </label>
      <button type="submit">Rechercher</button>
      <button type="button" class="secondary" (click)="reset()">Réinitialiser</button>
    </form>

    @if (message(); as m) { <p class="notice success">{{ m }}</p> }
    @if (error(); as e) { <p class="notice error">{{ e }}</p> }

    @if (loading()) {
      <p>Chargement…</p>
    } @else if (hikes().length === 0) {
      <p class="empty">Aucune randonnée ouverte ne correspond à ces critères.</p>
    } @else {
      <div class="cards">
        @for (hike of hikes(); track hike.hikeId) {
          <article class="card">
            <header>
              <h2>{{ hike.title }}</h2>
              <span class="badge" [attr.data-level]="hike.difficulty">{{ hike.difficulty }}</span>
            </header>
            <dl>
              <dt>Sentier</dt><dd>{{ hike.trailName }}</dd>
              <dt>Départ</dt><dd>{{ hike.startDateTime | date: 'EEEE d MMMM y, HH:mm' }}</dd>
              <dt>Organisateur</dt><dd>{{ hike.organizerName }}</dd>
              <dt>Places restantes</dt><dd>{{ hike.remainingPlaces > 0 ? hike.remainingPlaces : 'Complète (liste d’attente)' }}</dd>
            </dl>
            @if (auth.isLoggedIn()) {
              @if (hike.suitableForHiker === false) {
                <p class="hint">Difficulté supérieure à votre niveau d’habileté.</p>
              }
              <button type="button" [disabled]="busy() === hike.hikeId || hike.suitableForHiker === false" (click)="signUp(hike)">
                {{ hike.remainingPlaces > 0 ? 'S’inscrire' : 'Rejoindre la liste d’attente' }}
              </button>
            } @else {
              <a routerLink="/login" [queryParams]="{ returnUrl: '/hikes' }">Connectez-vous pour vous inscrire</a>
            }
          </article>
        }
      </div>
    }
  `
})
export class HikesPageComponent implements OnInit {
  readonly auth = inject(AuthService);
  private readonly hikesService = inject(HikesService);

  filters: HikeFilters = { trailName: '', date: '', difficulty: '' };
  readonly hikes = signal<HikeSummary[]>([]);
  readonly loading = signal(true);
  readonly busy = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.search();
  }

  search(): void {
    this.loading.set(true);
    this.error.set(null);
    this.hikesService.browse(this.filters).subscribe({
      next: (hikes) => {
        this.hikes.set(hikes);
        this.loading.set(false);
      },
      error: (e) => {
        this.error.set(errorMessage(e));
        this.loading.set(false);
      }
    });
  }

  reset(): void {
    this.filters = { trailName: '', date: '', difficulty: '' };
    this.search();
  }

  /** UC-05 : la réponse indique l'inscription confirmée ou le rang en liste d'attente. */
  signUp(hike: HikeSummary): void {
    this.busy.set(hike.hikeId);
    this.message.set(null);
    this.error.set(null);
    this.hikesService.signUp(hike.hikeId).subscribe({
      next: (result) => {
        this.busy.set(null);
        this.message.set(
          result.status === 'CONFIRMEE'
            ? `Inscription confirmée à « ${hike.title} ». Un courriel de confirmation vous a été envoyé.`
            : `« ${hike.title} » est complète : vous êtes en position ${result.waitlistPosition} sur la liste d’attente.`
        );
        this.search();
      },
      error: (e) => {
        this.busy.set(null);
        this.error.set(errorMessage(e));
      }
    });
  }
}

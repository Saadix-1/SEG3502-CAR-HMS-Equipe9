import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

/** Coquille de l'application : barre de navigation adaptée au rôle + zone de contenu. */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a routerLink="/hikes" class="brand">⛰ Cairn <span>CAR-HMS</span></a>
      <nav>
        <a routerLink="/hikes" routerLinkActive="active">Randonnées</a>
        @if (auth.isLoggedIn()) {
          <a routerLink="/my-registrations" routerLinkActive="active">Mes inscriptions</a>
          <a routerLink="/profile" routerLinkActive="active">Mon profil</a>
          @if (auth.hasRole('ORGANIZER')) {
            <a routerLink="/organizer" routerLinkActive="active">Organiser</a>
          }
          @if (auth.hasRole('ADMIN')) {
            <a routerLink="/admin" routerLinkActive="active">Administration</a>
          }
        }
      </nav>
      <div class="account">
        @if (auth.currentUser(); as user) {
          <span class="who">{{ user.email }}</span>
          <button type="button" class="secondary" (click)="logout()">Se déconnecter</button>
        } @else {
          <a routerLink="/register" class="button secondary">Devenir membre</a>
          <a routerLink="/login" class="button">Se connecter</a>
        }
      </div>
    </header>
    <main class="content">
      <router-outlet />
    </main>
  `
})
export class AppComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** UC-04 Se déconnecter. */
  logout(): void {
    this.auth.logout().subscribe(() => this.router.navigate(['/hikes']));
  }
}

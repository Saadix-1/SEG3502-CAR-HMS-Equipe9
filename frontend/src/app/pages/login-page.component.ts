import { Component, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/models';

/** UC-03 Se connecter. */
@Component({
  selector: 'app-login-page',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <section class="panel narrow">
      <h1>Connexion</h1>
      <form (ngSubmit)="submit()" #f="ngForm">
        <label>Courriel <input name="email" type="email" [(ngModel)]="email" required autocomplete="username" /></label>
        <label>Mot de passe <input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password" /></label>
        @if (error(); as e) { <p class="notice error">{{ e }}</p> }
        <button type="submit" [disabled]="f.invalid || busy()">Se connecter</button>
      </form>
      <p class="muted">Pas encore membre? <a routerLink="/register">S’enregistrer avec un code d’invitation</a></p>
    </section>
  `
})
export class LoginPageComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Lu depuis le paramètre de requête ?returnUrl= (withComponentInputBinding). */
  readonly returnUrl = input<string>('/hikes');

  email = '';
  password = '';
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);

  submit(): void {
    this.busy.set(true);
    this.error.set(null);
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl(this.returnUrl() || '/hikes'),
      error: (e) => {
        this.busy.set(false);
        this.error.set(errorMessage(e));
      }
    });
  }
}

import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, catchError, firstValueFrom, of, tap } from 'rxjs';
import { Account, Role } from './models';

/** UC-03 Se connecter et UC-04 Se déconnecter : session côté serveur (cookie HttpOnly). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly account = signal<Account | null>(null);

  readonly currentUser = this.account.asReadonly();
  readonly isLoggedIn = computed(() => this.account() !== null);

  hasRole(role: Role): boolean {
    return this.account()?.roles.includes(role) ?? false;
  }

  /** Restaure la session existante au démarrage de l'application. */
  restoreSession(): Promise<Account | null> {
    return firstValueFrom(
      this.http.get<Account>('/api/auth/me').pipe(
        tap((account) => this.account.set(account)),
        catchError(() => {
          this.account.set(null);
          return of(null);
        })
      )
    );
  }

  login(email: string, password: string): Observable<Account> {
    return this.http
      .post<Account>('/api/auth/login', { email, password })
      .pipe(tap((account) => this.account.set(account)));
  }

  logout(): Observable<unknown> {
    return this.http.post('/api/auth/logout', {}).pipe(
      catchError(() => of(null)),
      tap(() => this.account.set(null))
    );
  }
}

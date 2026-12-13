import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HikesService } from '../core/hikes.service';
import { RegisterHikerRequest, errorMessage } from '../core/models';

/** UC-02 Enregistrer un randonneur (avec code d'invitation, décharge et accord du tuteur si mineur). */
@Component({
  selector: 'app-register-page',
  standalone: true,
  imports: [FormsModule],
  template: `
    <section class="panel">
      <h1>Devenir membre</h1>
      <form (ngSubmit)="submit()" #f="ngForm" class="grid">
        <label>Code d’invitation <input name="invitationCode" [(ngModel)]="form.invitationCode" required /></label>
        <label>Courriel <input name="email" type="email" [(ngModel)]="form.email" required /></label>
        <label>Mot de passe (8 caractères min.) <input name="password" type="password" [(ngModel)]="form.password" required minlength="8" /></label>
        <label>Nom complet <input name="fullName" [(ngModel)]="form.fullName" required /></label>
        <label>Téléphone <input name="phone" [(ngModel)]="form.phone" required /></label>
        <label>Adresse <input name="address" [(ngModel)]="form.address" required /></label>
        <label>Date de naissance <input name="birthDate" type="date" [(ngModel)]="form.birthDate" (ngModelChange)="birthDate.set($event)" required /></label>
        <label>Niveau d’habileté
          <select name="skillLevel" [(ngModel)]="form.skillLevel" required>
            <option value="débutant">Débutant</option>
            <option value="intermédiaire">Intermédiaire</option>
            <option value="avancé">Avancé</option>
            <option value="expert">Expert</option>
          </select>
        </label>
        <label>Personne-ressource en cas d’urgence <input name="ecName" [(ngModel)]="form.emergencyContactName" required /></label>
        <label>Téléphone de la personne-ressource <input name="ecPhone" [(ngModel)]="form.emergencyContactPhone" required /></label>
        @if (isMinor()) {
          <label class="full">Nom du tuteur légal (obligatoire pour un mineur)
            <input name="guardianName" [(ngModel)]="guardianName" required />
          </label>
        }
        <label class="full checkbox">
          <input name="waiver" type="checkbox" [(ngModel)]="form.waiverAccepted" required />
          {{ isMinor() ? 'Le tuteur légal accepte' : 'J’accepte' }} la décharge de responsabilité du club Cairn.
        </label>
        @if (error(); as e) { <p class="notice error full">{{ e }}</p> }
        <div class="full"><button type="submit" [disabled]="f.invalid || busy()">Créer mon compte</button></div>
      </form>
    </section>
  `
})
export class RegisterPageComponent {
  private readonly hikesService = inject(HikesService);
  private readonly router = inject(Router);

  form: RegisterHikerRequest = {
    invitationCode: '', email: '', password: '', fullName: '', phone: '', address: '', birthDate: '',
    emergencyContactName: '', emergencyContactPhone: '', skillLevel: 'débutant', waiverAccepted: false, guardianName: null
  };
  guardianName = '';
  readonly birthDate = signal('');
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);

  readonly isMinor = computed(() => {
    const value = this.birthDate();
    if (!value) return false;
    const birth = new Date(value);
    const adult = new Date(birth.getFullYear() + 18, birth.getMonth(), birth.getDate());
    return adult > new Date();
  });

  submit(): void {
    this.busy.set(true);
    this.error.set(null);
    const request = { ...this.form, guardianName: this.isMinor() ? this.guardianName : null };
    this.hikesService.registerHiker(request).subscribe({
      next: () => this.router.navigate(['/login'], { queryParams: { returnUrl: '/hikes' } }),
      error: (e) => {
        this.busy.set(false);
        this.error.set(errorMessage(e));
      }
    });
  }
}

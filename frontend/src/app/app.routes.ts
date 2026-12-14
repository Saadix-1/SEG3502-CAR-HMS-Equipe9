import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';
import { HikesPageComponent } from './pages/hikes-page.component';
import { LoginPageComponent } from './pages/login-page.component';
import { RegisterPageComponent } from './pages/register-page.component';
import { MyRegistrationsPageComponent } from './pages/my-registrations-page.component';
import { PlaceholderPageComponent } from './pages/placeholder-page.component';
import { ProfilePageComponent } from './pages/profile-page.component';
import { OrganizerPageComponent } from './pages/organizer-page.component';
import { AdminPageComponent } from './pages/admin-page.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'hikes' },

  // UC-01 à UC-06
  { path: 'hikes', component: HikesPageComponent, title: 'Randonnées | CAR-HMS' },
  { path: 'login', component: LoginPageComponent, title: 'Connexion | CAR-HMS' },
  { path: 'register', component: RegisterPageComponent, title: 'Devenir membre | CAR-HMS' },
  { path: 'my-registrations', component: MyRegistrationsPageComponent, canActivate: [authGuard], title: 'Mes inscriptions | CAR-HMS' },

  // UC-07 : gestion du profil
  { path: 'profile', component: ProfilePageComponent, canActivate: [authGuard], title: 'Mon profil | CAR-HMS' },

  // UC-10 et UC-11
  { path: 'organizer', component: OrganizerPageComponent, canActivate: [roleGuard('ORGANIZER')], title: 'Mes randonnées organisées | CAR-HMS' },

  // UC-07, UC-08, UC-09 et UC-12
  { path: 'admin', component: AdminPageComponent, canActivate: [roleGuard('ADMIN')], title: 'Administration | CAR-HMS' },

  { path: '**', redirectTo: 'hikes' }
];

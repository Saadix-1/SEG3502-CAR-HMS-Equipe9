import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/guards';
import { HikesPageComponent } from './pages/hikes-page.component';
import { LoginPageComponent } from './pages/login-page.component';
import { RegisterPageComponent } from './pages/register-page.component';
import { MyRegistrationsPageComponent } from './pages/my-registrations-page.component';
import { PlaceholderPageComponent } from './pages/placeholder-page.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'hikes' },
  // Saad : UC-01, UC-02, UC-03, UC-05, UC-06 (UC-04 = bouton « Se déconnecter » de la barre de navigation)
  { path: 'hikes', component: HikesPageComponent, title: 'Randonnées | CAR-HMS' },
  { path: 'login', component: LoginPageComponent, title: 'Connexion | CAR-HMS' },
  { path: 'register', component: RegisterPageComponent, title: 'Devenir membre | CAR-HMS' },
  { path: 'my-registrations', component: MyRegistrationsPageComponent, canActivate: [authGuard], title: 'Mes inscriptions | CAR-HMS' },
  // Priso : remplacer les gabarits par les écrans de UC-07 à UC-12
  { path: 'profile', component: PlaceholderPageComponent, canActivate: [authGuard], data: { title: 'Mon profil (UC-07)' } },
  { path: 'organizer', component: PlaceholderPageComponent, canActivate: [roleGuard('ORGANIZER')], data: { title: 'Mes randonnées organisées (UC-10, UC-11)' } },
  { path: 'admin', component: PlaceholderPageComponent, canActivate: [roleGuard('ADMIN')], data: { title: 'Administration (UC-07, UC-08, UC-09, UC-12)' } },
  { path: '**', redirectTo: 'hikes' }
];

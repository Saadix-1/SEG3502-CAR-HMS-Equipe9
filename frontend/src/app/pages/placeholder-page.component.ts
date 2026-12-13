import { Component, input } from '@angular/core';

/** Gabarit temporaire pour les écrans de Priso (UC-07 à UC-12). */
@Component({
  selector: 'app-placeholder-page',
  standalone: true,
  template: `
    <section class="panel">
      <h1>{{ title() }}</h1>
      <p class="muted">Écran à venir.</p>
    </section>
  `
})
export class PlaceholderPageComponent {
  readonly title = input<string>('');
}

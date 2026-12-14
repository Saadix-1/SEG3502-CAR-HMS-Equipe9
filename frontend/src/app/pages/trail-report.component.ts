import { jsPDF } from 'jspdf';
import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  ReportService,
  TrailUsageReport
} from '../core/report.service';

@Component({
  selector: 'app-trail-report',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <section class="panel">
      <h2>Rapport d'utilisation des sentiers</h2>

      <form #reportForm="ngForm"
            (ngSubmit)="generate()">

        <label for="reportTrail">Sentier</label>

        <select id="reportTrail"
                name="trailId"
                [(ngModel)]="trailId"
                required>

          <option value="">Choisir un sentier</option>

          <option *ngFor="let trail of trails"
                  [value]="trail.id">
            {{ trail.name }}
          </option>

        </select>

        <div class="columns">
          <div>
            <label for="reportStart">Date de début</label>

            <input id="reportStart"
                   type="date"
                   name="startDate"
                   [(ngModel)]="startDate"
                   required>
          </div>

          <div>
            <label for="reportEnd">Date de fin</label>

            <input id="reportEnd"
                   type="date"
                   name="endDate"
                   [(ngModel)]="endDate"
                   required>
          </div>
        </div>

        <button type="submit"
                [disabled]="reportForm.invalid || loading">
          {{ loading
             ? 'Génération en cours...'
             : 'Générer le rapport' }}
        </button>

      </form>

      <p *ngIf="error" class="error">
        {{ error }}
      </p>

      <div *ngIf="report as result" class="results">
        <button type="button"
                (click)="downloadPdf()">
          Télécharger le rapport PDF
        </button>


        <h3>{{ result.trailName }}</h3>

        <p>
          Période du {{ result.startDate }}
          au {{ result.endDate }}
        </p>

        <div class="statistics">

          <div class="stat">
            <span>Nombre de randonnées</span>
            <strong>{{ result.totalHikes }}</strong>
          </div>

          <div class="stat">
            <span>Nombre de participants</span>
            <strong>{{ result.totalParticipants }}</strong>
          </div>

          <div class="stat">
            <span>Randonnées annulées</span>
            <strong>{{ result.cancelledHikes }}</strong>
          </div>

        </div>

        <p *ngIf="result.totalHikes === 0">
          Aucune randonnée pour ce sentier durant
          la période sélectionnée.
        </p>

      </div>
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

    input, select {
      box-sizing: border-box;
      width: 100%;
      padding: 10px;
      border: 1px solid #ccd3ce;
      border-radius: 5px;
      font: inherit;
    }

    button {
      margin-top: 16px;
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

    .results {
      margin-top: 24px;
      border-top: 1px solid #d9ded8;
    }

    .statistics {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 12px;
    }

    .stat {
      background: #f2f6f3;
      border: 1px solid #d9ded8;
      border-radius: 8px;
      padding: 16px;
      text-align: center;
    }

    .stat strong {
      display: block;
      margin-top: 12px;
      font-size: 32px;
      color: #30654f;
    }

    .error {
      background: #fceaea;
      color: #a12626;
      padding: 12px;
      border-radius: 5px;
    }

    @media (max-width: 700px) {
      .columns, .statistics {
        grid-template-columns: 1fr;
      }
    }
  `]
})
export class TrailReportComponent {

  private readonly service = inject(ReportService);

  readonly trails = [
    { id: 'LAC-PINK', name: 'Sentier du Lac-Pink' },
    { id: 'KING', name: 'Sentier King Mountain' },
    { id: 'WOLF', name: 'Sentier des Loups' },
    { id: 'LUSKVILLE', name: 'Sentier des chutes de Luskville' }
  ];

  trailId = '';
  startDate = '';
  endDate = '';

  loading = false;
  error = '';

  report: TrailUsageReport | null = null;

  generate(): void {

    if (this.loading) return;

    this.error = '';
    this.report = null;

    if (!this.trailId || !this.startDate || !this.endDate) {
      this.error = 'Veuillez remplir tous les champs.';
      return;
    }

    if (this.endDate < this.startDate) {
      this.error =
        'La date de fin doit être postérieure ou égale à la date de début.';
      return;
    }

    this.loading = true;

    this.service.generateReport(
      this.trailId,
      this.startDate,
      this.endDate
    ).subscribe({
      next: result => {
        this.report = result;
        this.loading = false;
      },
      error: err => {
        this.error = err.error?.message
          || 'Impossible de générer le rapport.';
        this.loading = false;
      }
    });
  }

  downloadPdf(): void {

    if (!this.report) return;

    const report = this.report;
    const doc = new jsPDF();

    doc.setFillColor(48, 101, 79);
    doc.rect(0, 0, 210, 40, 'F');

    doc.setTextColor(255, 255, 255);
    doc.setFontSize(24);
    doc.setFont('helvetica', 'bold');
    doc.text('Cairn - CAR-HMS', 20, 18);

    doc.setFontSize(15);
    doc.setFont('helvetica', 'normal');
    doc.text("Rapport d'utilisation des sentiers", 20, 30);

    doc.setTextColor(40, 40, 40);
    doc.setFontSize(12);

    doc.text('Sentier : ' + report.trailName, 20, 55);

    doc.text(
      'Période : du ' + report.startDate +
      ' au ' + report.endDate,
      20, 65
    );

    doc.text(
      'Date de génération : ' +
      new Date().toLocaleDateString('fr-CA'),
      20, 75
    );

    doc.setFillColor(48, 101, 79);
    doc.rect(20, 90, 170, 12, 'F');

    doc.setTextColor(255, 255, 255);
    doc.setFont('helvetica', 'bold');

    doc.text('Indicateur', 25, 98);
    doc.text('Total', 180, 98, { align: 'right' });

    const rows = [
      ['Nombre de randonnées', report.totalHikes],
      ['Nombre de participants', report.totalParticipants],
      ['Randonnées annulées', report.cancelledHikes]
    ];

    doc.setFont('helvetica', 'normal');

    rows.forEach((row, index) => {
      const y = 102 + index * 15;

      doc.setFillColor(
        index % 2 === 0 ? 240 : 255,
        index % 2 === 0 ? 245 : 255,
        index % 2 === 0 ? 242 : 255
      );

      doc.rect(20, y, 170, 15, 'F');

      doc.setTextColor(40, 40, 40);
      doc.text(String(row[0]), 25, y + 10);

      doc.text(
        String(row[1]),
        180,
        y + 10,
        { align: 'right' }
      );
    });

    doc.setFontSize(10);
    doc.setTextColor(100, 100, 100);

    doc.text(
      doc.splitTextToSize(
        'Les participants correspondent aux inscriptions confirmées ' +
        'aux randonnées non annulées.',
        170
      ),
      20, 160
    );

    doc.line(20, 270, 190, 270);

    doc.text('CAR-HMS - Administration', 20, 280);
    doc.text('Page 1/1', 190, 280, { align: 'right' });

    doc.save(
      'rapport-' + report.trailId + '-' +
      report.startDate + '-' + report.endDate + '.pdf'
    );
  }
}

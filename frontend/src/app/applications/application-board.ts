import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import { CdkScrollable } from '@angular/cdk/scrolling';
import { DatePipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ApplicationStatus,
  JobApplication,
  STATUSES,
  StatusChange,
  sourceLabel,
} from './application.model';

/** Vue « Tableau » : une colonne par statut, et des cartes à déplacer. */
@Component({
  imports: [CdkDrag, CdkDropList, CdkDropListGroup, CdkScrollable, DatePipe, RouterLink],
  selector: 'app-application-board',
  templateUrl: './application-board.html',
  styleUrl: './application-board.css',
})
export class ApplicationBoard {
  readonly applications = input.required<JobApplication[]>();
  readonly statusChange = output<StatusChange>();

  protected readonly statuses = STATUSES;
  protected readonly columns = computed(() =>
    STATUSES.map((status) => ({
      status,
      applications: this.applications().filter(({ status: value }) => value === status.value),
    })),
  );
  protected readonly sourceLabel = sourceLabel;

  /** Au doigt, un appui long distingue le déplacement d'une carte du défilement de la page. */
  protected readonly dragDelay = { touch: 250, mouse: 0 };

  protected drop(event: CdkDragDrop<ApplicationStatus, ApplicationStatus, JobApplication>): void {
    this.statusChange.emit({ application: event.item.data, status: event.container.data });
  }

  /** Même action au clavier ou sans glisser, par le menu de la carte. */
  protected move(application: JobApplication, select: HTMLSelectElement): void {
    this.statusChange.emit({ application, status: select.value as ApplicationStatus });
  }
}

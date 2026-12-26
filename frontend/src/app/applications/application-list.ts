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
import { TODAY_POSITION, ticks, track } from './timeline';

/** Vue « Liste » : une ligne par candidature, avec la frise des dates. */
@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-application-list',
  templateUrl: './application-list.html',
  styleUrl: './application-list.css',
})
export class ApplicationList {
  private readonly today = new Date();

  readonly applications = input.required<JobApplication[]>();
  readonly statusChange = output<StatusChange>();

  protected readonly statuses = STATUSES;
  protected readonly todayPosition = TODAY_POSITION;
  protected readonly ticks = ticks(this.today);
  protected readonly rows = computed(() =>
    this.applications().map((application) => ({
      application,
      source: sourceLabel(application.source),
      track: track(application, this.today),
    })),
  );

  protected changeStatus(application: JobApplication, select: HTMLSelectElement): void {
    this.statusChange.emit({ application, status: select.value as ApplicationStatus });
  }
}

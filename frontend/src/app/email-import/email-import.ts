import { HttpErrorResponse } from '@angular/common/http';
import { Component, LOCALE_ID, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../api-error';
import { ApplicationStatus, STATUSES } from '../applications/application.model';
import { describeChange } from '../applications/change-text';
import { MailboxService } from '../mailbox/mailbox.service';
import { ApplyResult, Decision, MailToRead, PreviewRow } from './email-import.model';
import { EmailImportService } from './email-import.service';

/** L'API refuse plus de 500 lignes ; un fichier plus lourd n'est pas un fichier de changements. */
const MAX_FILE_SIZE = 900_000;

const GROUPS = [
  { action: 'CHOOSE', title: 'À vérifier' },
  { action: 'UPDATE', title: 'À mettre à jour' },
  { action: 'CREATE', title: 'À créer' },
  { action: 'UP_TO_DATE', title: 'Déjà à jour' },
] as const;

/** « new » : créer une candidature ; un nombre : mettre à jour celle-ci ; null : pas encore choisi. */
type Target = number | 'new' | null;

interface Row {
  preview: PreviewRow;
  target: Target;
  checked: boolean;
  /** Objet de l'e-mail, connu seulement après une lecture de la boîte. */
  subject?: string;
}

/** Aperçu des changements trouvés dans les e-mails : rien n'est écrit avant la confirmation. */
@Component({
  imports: [DatePipe, RouterLink],
  selector: 'app-email-import',
  templateUrl: './email-import.html',
  styleUrl: './email-import.css',
})
export class EmailImport implements OnInit {
  private readonly service = inject(EmailImportService);
  private readonly mailbox = inject(MailboxService);
  private readonly locale = inject(LOCALE_ID);

  /** Adresse de la boîte ; null si elle n'est pas configurée, undefined pendant le chargement. */
  protected readonly address = signal<string | null | undefined>(undefined);
  protected readonly scanning = signal(false);
  protected readonly toRead = signal<MailToRead[]>([]);

  private readonly rows = signal<Row[] | null>(null);
  protected readonly loaded = computed(() => this.rows() !== null);
  protected readonly groups = computed(() =>
    GROUPS.map((group) => {
      const rows = (this.rows() ?? []).filter(({ preview }) => preview.action === group.action);
      const selectable = rows.filter((row) => this.selectable(row));
      return {
        ...group,
        rows,
        selectable: selectable.length > 0,
        allChecked: selectable.length > 0 && selectable.every((row) => row.checked),
      };
    }).filter((group) => group.rows.length > 0),
  );
  protected readonly checkedCount = computed(
    () => (this.rows() ?? []).filter((row) => row.checked).length,
  );
  protected readonly error = signal('');
  protected readonly pending = signal(false);
  protected readonly result = signal<ApplyResult | null>(null);

  ngOnInit(): void {
    this.mailbox.settings().subscribe({
      next: (settings) => this.address.set(settings?.username ?? null),
      error: (error: unknown) => this.error.set(errorMessage(error)),
    });
  }

  protected scan(days: string): void {
    if (this.pending()) {
      return;
    }
    this.reset();
    this.pending.set(true);
    this.scanning.set(true);
    this.service.scan(Number(days)).subscribe({
      next: ({ rows, subjects, toRead }) => {
        this.show(rows, subjects);
        this.toRead.set(toRead);
        this.scanning.set(false);
      },
      error: (error: unknown) => {
        this.error.set(errorMessage(error));
        this.pending.set(false);
        this.scanning.set(false);
      },
    });
  }

  protected async load(input: HTMLInputElement): Promise<void> {
    const file = input.files?.[0];
    // Permet de choisir à nouveau le même fichier.
    input.value = '';
    if (!file) {
      return;
    }
    this.reset();

    let content: unknown;
    try {
      if (file.size > MAX_FILE_SIZE) {
        throw new Error('Fichier trop lourd');
      }
      content = JSON.parse(await file.text());
    } catch {
      this.error.set(
        "Ce fichier n'est pas un fichier de changements. Choisissez le fichier .json.",
      );
      return;
    }
    this.pending.set(true);
    this.service.preview(content).subscribe({
      next: (previews) => this.show(previews),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected selectable({ preview, target }: Row): boolean {
    return preview.action !== 'UP_TO_DATE' && target !== null;
  }

  protected check(row: Row, checked: boolean): void {
    this.updateRows((item) => (item === row ? { ...item, checked } : item));
  }

  protected checkGroup(action: PreviewRow['action'], checked: boolean): void {
    this.updateRows((item) =>
      item.preview.action === action && this.selectable(item) ? { ...item, checked } : item,
    );
  }

  /** Choisir une candidature coche la ligne : c'est une décision explicite. */
  protected choose(row: Row, value: string): void {
    const target: Target = value === '' ? null : value === 'new' ? 'new' : Number(value);
    this.updateRows((item) =>
      item === row ? { ...item, target, checked: target !== null } : item,
    );
  }

  /** Ce que ferait la ligne, en phrases courtes. */
  protected describe({ preview, target }: Row): string[] {
    if (preview.action === 'UP_TO_DATE') {
      return [];
    }
    if (target === null) {
      return ['Choisissez la candidature concernée.'];
    }
    if (target === 'new') {
      return [
        `Nouvelle candidature, statut «\u00a0${this.statusLabel(preview.change.status)}\u00a0»`,
      ];
    }
    const changes = preview.candidates.find(({ id }) => id === target)?.changes ?? [];
    return changes.length > 0
      ? changes.map((change) => describeChange(change, this.locale))
      : ['Rien à changer dans cette candidature'];
  }

  protected statusLabel(status: ApplicationStatus): string {
    return STATUSES.find(({ value }) => value === status)?.label ?? status;
  }

  protected apply(): void {
    const decisions: Decision[] = (this.rows() ?? [])
      .filter((row) => row.checked)
      .map(({ preview, target }) => ({
        change: preview.change,
        applicationId: typeof target === 'number' ? target : null,
      }));
    if (decisions.length === 0 || this.pending()) {
      return;
    }
    this.error.set('');
    this.pending.set(true);
    this.service.apply(decisions).subscribe({
      next: (result) => {
        this.result.set(result);
        this.rows.set(null);
        this.pending.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private reset(): void {
    this.error.set('');
    this.result.set(null);
    this.rows.set(null);
    this.toRead.set([]);
  }

  private show(previews: PreviewRow[], subjects: Record<number, string> = {}): void {
    this.rows.set(
      previews.map((preview) => ({
        preview,
        target: initialTarget(preview),
        checked: false,
        subject: subjects[preview.change.ref],
      })),
    );
    this.pending.set(false);
  }

  private updateRows(update: (row: Row) => Row): void {
    this.rows.update((rows) => rows?.map(update) ?? null);
  }

  private fail(error: unknown): void {
    const invalid = error instanceof HttpErrorResponse && error.status === 400;
    this.error.set(
      invalid
        ? `Le fichier contient des données invalides, rien n'a été enregistré. ${invalidLines(error)}`
        : errorMessage(error),
    );
    this.pending.set(false);
  }
}

function initialTarget({ action, targetId }: PreviewRow): Target {
  return action === 'CREATE' ? 'new' : targetId;
}

/** « changes[3].company » devient « ligne 4 ». */
function invalidLines(error: HttpErrorResponse): string {
  const errors = Object.entries((error.error?.errors ?? {}) as Record<string, string>);
  return errors
    .slice(0, 5)
    .map(([field, message]) => {
      const index = /\[(\d+)\]/.exec(field)?.[1];
      return index === undefined ? `${message}.` : `Ligne ${Number(index) + 1} : ${message}.`;
    })
    .join(' ');
}

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../api-error';
import { MailboxAccount, MailboxService } from './mailbox.service';

const GMAIL = { host: 'imap.gmail.com', port: 993 };

/** Connexion à la boîte mail, en lecture seule. */
@Component({
  imports: [ReactiveFormsModule, RouterLink],
  selector: 'app-mailbox-settings',
  templateUrl: './mailbox-settings.html',
  styleUrl: './mailbox-settings.css',
})
export class MailboxSettings implements OnInit {
  private readonly service = inject(MailboxService);

  protected readonly form = inject(NonNullableFormBuilder).group({
    username: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    password: ['', Validators.maxLength(200)],
    host: [GMAIL.host, [Validators.required, Validators.pattern(/^\s*[A-Za-z0-9.-]+\s*$/)]],
    port: [GMAIL.port, [Validators.required, Validators.min(1), Validators.max(65535)]],
  });
  protected readonly saved = signal<MailboxAccount | null>(null);
  protected readonly configured = computed(() => this.saved() !== null);
  protected readonly loading = signal(true);
  protected readonly pending = signal(false);
  protected readonly message = signal('');
  protected readonly error = signal('');

  ngOnInit(): void {
    this.service.settings().subscribe({
      next: (account) => {
        if (account) {
          this.form.patchValue(account);
        }
        this.saved.set(account);
        this.loading.set(false);
      },
      error: (error: unknown) => this.error.set(errorMessage(error)),
    });
  }

  protected save(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.pending()) {
      return;
    }
    this.start();
    this.service.save(this.form.getRawValue()).subscribe({
      next: (account) => {
        this.saved.set(account);
        // Le mot de passe ne reste pas dans la page.
        this.form.controls.password.reset();
        this.message.set('Connexion réussie. Votre boîte mail est enregistrée.');
        this.pending.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  protected delete(): void {
    if (this.pending()) {
      return;
    }
    this.start();
    this.service.delete().subscribe({
      next: () => {
        this.saved.set(null);
        this.form.reset();
        this.message.set("La boîte mail et son mot de passe sont supprimés de l'application.");
        this.pending.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private start(): void {
    this.error.set('');
    this.message.set('');
    this.pending.set(true);
  }

  private fail(error: unknown): void {
    this.error.set(errorMessage(error));
    this.pending.set(false);
  }
}

import { Component, computed, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../api-error';
import { AuthService } from './auth.service';

@Component({
  imports: [ReactiveFormsModule, RouterLink],
  selector: 'app-auth-page',
  templateUrl: './auth-page.html',
  styleUrl: './auth-page.css',
})
export class AuthPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Fourni par la route : « login » ou « register ». */
  readonly mode = input.required<'login' | 'register'>();
  protected readonly isRegister = computed(() => this.mode() === 'register');

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });
  protected readonly error = signal('');
  protected readonly pending = signal(false);

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.pending()) {
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.error.set('');
    this.pending.set(true);
    const request = this.isRegister()
      ? this.auth.register(email, password)
      : this.auth.login(email, password);
    request.subscribe({
      next: () => this.router.navigateByUrl('/candidatures'),
      error: (error: unknown) => {
        this.error.set(errorMessage(error));
        this.pending.set(false);
      },
    });
  }
}

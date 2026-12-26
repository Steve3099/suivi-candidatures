import { HttpErrorResponse } from '@angular/common/http';

/** Extrait un message lisible de la réponse « Problem Details » envoyée par l'API. */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const fieldErrors = Object.values((error.error?.errors ?? {}) as Record<string, string>);
    if (fieldErrors.length > 0) {
      return fieldErrors.join('. ') + '.';
    }
    if (error.status >= 400 && error.status < 500 && typeof error.error?.detail === 'string') {
      return error.error.detail;
    }
  }
  return 'Le serveur ne répond pas correctement. Réessayez dans un instant.';
}

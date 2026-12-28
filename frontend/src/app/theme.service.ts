import { Injectable, signal } from '@angular/core';

/** Mode jour ou nuit. index.html applique le choix enregistré, ou celui du système, dès le chargement. */
@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly root = document.documentElement;
  private readonly isDark = signal(this.root.dataset['theme'] === 'dark');
  readonly dark = this.isDark.asReadonly();

  toggle(): void {
    const dark = !this.isDark();
    this.isDark.set(dark);
    this.root.dataset['theme'] = dark ? 'dark' : 'light';
    try {
      localStorage.setItem('theme', dark ? 'dark' : 'light');
    } catch {
      // Stockage bloqué par le navigateur : le choix vaut jusqu'à la fermeture de la page.
    }
  }
}

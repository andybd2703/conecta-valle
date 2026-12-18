import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { Publication, PublicationStatus } from '../../models/publication.model';
import { PublicationService } from '../../services/publication.service';
import { extractApiError } from '../../../../core/http/api-error';

@Component({
  selector: 'app-my-publications',
  standalone: true,
  imports: [CommonModule, RouterLink, CurrencyPipe, DatePipe],
  templateUrl: './my-publications.html',
  styleUrl: './my-publications.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MyPublications {
  private readonly publicationService = inject(PublicationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly publications = signal<Publication[]>([]);
  readonly loading = signal<boolean>(true);
  readonly error = signal<string>('');
  readonly page = signal<number>(0);
  readonly size = signal<number>(10);
  readonly totalPages = signal<number>(0);
  readonly totalElements = signal<number>(0);
  readonly actionBusy = signal<boolean>(false);

  constructor() {
    afterNextRender(() => {
      this.loadPublications();
    });
  }

  loadPublications(): void {
    this.loading.set(true);
    this.error.set('');

    this.publicationService
      .getMine(this.page(), this.size())
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.publications.set(result.content);
          this.totalPages.set(result.totalPages);
          this.totalElements.set(result.totalElements);
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.error.set(apiError.message);
        },
      });
  }

  changeStatus(pub: Publication, newStatus: PublicationStatus): void {
    if (this.actionBusy()) return;
    this.actionBusy.set(true);
    this.error.set('');

    this.publicationService
      .changeStatus(pub.id, { status: newStatus, version: pub.version })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.actionBusy.set(false)),
      )
      .subscribe({
        next: () => {
          this.loadPublications();
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.error.set(apiError.message);
        },
      });
  }

  archive(pub: Publication): void {
    if (this.actionBusy()) return;
    if (!confirm('¿Estás seguro de que deseas archivar esta publicación?')) return;

    this.actionBusy.set(true);
    this.error.set('');

    this.publicationService
      .archive(pub.id, pub.version)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.actionBusy.set(false)),
      )
      .subscribe({
        next: () => {
          this.loadPublications();
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.error.set(apiError.message);
        },
      });
  }

  nextPage(): void {
    if (this.page() < this.totalPages() - 1) {
      this.page.update((p) => p + 1);
      this.loadPublications();
    }
  }

  prevPage(): void {
    if (this.page() > 0) {
      this.page.update((p) => p - 1);
      this.loadPublications();
    }
  }

  getStatusLabel(status: PublicationStatus): string {
    const labels: Record<PublicationStatus, string> = {
      DRAFT: 'Borrador',
      PUBLISHED: 'Publicado',
      PAUSED: 'Pausado',
      CLOSED: 'Cerrado',
      ARCHIVED: 'Archivado',
    };
    return labels[status] || status;
  }
}

import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { CommonModule, CurrencyPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { catchError, finalize, forkJoin, of } from 'rxjs';
import { Publication, PublicationImage } from '../../models/publication.model';
import { PublicationService } from '../../services/publication.service';
import { AuthService } from '../../../../core/auth/services/auth.service';

@Component({
  selector: 'app-publication-detail',
  standalone: true,
  imports: [CommonModule, CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './publication-detail.html',
  styleUrl: './publication-detail.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PublicationDetail {
  private readonly route = inject(ActivatedRoute);
  private readonly publicationService = inject(PublicationService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly publication = signal<Publication | null>(null);
  readonly images = signal<PublicationImage[]>([]);
  readonly selectedImageIndex = signal<number>(0);

  readonly loading = signal<boolean>(true);
  readonly error = signal<boolean>(false);
  readonly errorMessage = signal<string>('');
  readonly isNotFound = signal<boolean>(false);

  readonly isAuthenticated = this.authService.isAuthenticated;

  readonly activeImageUrl = computed(() => {
    const imgs = this.images();
    const idx = this.selectedImageIndex();
    if (imgs.length > 0 && imgs[idx]) {
      return imgs[idx].url;
    }
    return null;
  });

  readonly loginReturnUrl = computed(() => {
    const pub = this.publication();
    return pub ? `/publications/${pub.id}` : '/';
  });

  constructor() {
    afterNextRender(() => {
      const idParam = this.route.snapshot.paramMap.get('id');
      const id = idParam ? Number(idParam) : NaN;
      if (isNaN(id) || id <= 0) {
        this.loading.set(false);
        this.error.set(true);
        this.isNotFound.set(true);
        this.errorMessage.set('Identificador de publicación inválido.');
        return;
      }
      this.loadPublication(id);
    });
  }

  loadPublication(id: number): void {
    this.loading.set(true);
    this.error.set(false);
    this.isNotFound.set(false);

    forkJoin({
      publication: this.publicationService.getById(id),
      images: this.publicationService.getImages(id).pipe(catchError(() => of([]))),
    })
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (result) => {
          this.publication.set(result.publication);
          this.images.set(result.images);
          this.selectedImageIndex.set(0);
        },
        error: (err: any) => {
          this.error.set(true);
          const status = err?.status;
          if (status === 404) {
            this.isNotFound.set(true);
            this.errorMessage.set('La publicación que buscas no existe o ya ha sido eliminada.');
          } else {
            this.errorMessage.set('Ocurrió un error al cargar la publicación. Por favor intenta de nuevo.');
          }
        },
      });
  }

  selectImage(index: number): void {
    this.selectedImageIndex.set(index);
  }

  cleanPhone(phone: string): string {
    return phone.replace(/\D/g, '');
  }
}

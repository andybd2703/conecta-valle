import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, forkJoin, catchError, of } from 'rxjs';

import { PublicationService } from '../../services/publication.service';
import { CategoryService } from '../../../categories/services/category.service';
import { MunicipalityService } from '../../../municipalities/services/municipality.service';
import { Category } from '../../../categories/models/category.model';
import { Municipality } from '../../../municipalities/models/municipality.model';
import { PublicationImage } from '../../models/publication.model';
import { extractApiError } from '../../../../core/http/api-error';

@Component({
  selector: 'app-publication-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './publication-form.html',
  styleUrl: './publication-form.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PublicationForm {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly publicationService = inject(PublicationService);
  private readonly categoryService = inject(CategoryService);
  private readonly municipalityService = inject(MunicipalityService);
  private readonly destroyRef = inject(DestroyRef);

  readonly form: FormGroup = this.fb.group({
    title: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(150)]],
    description: ['', [Validators.required, Validators.minLength(10), Validators.maxLength(5000)]],
    price: [null, [Validators.min(0)]],
    categoryId: ['', [Validators.required]],
    municipalityCode: ['', [Validators.required]],
  });

  readonly categories = signal<Category[]>([]);
  readonly municipalities = signal<Municipality[]>([]);
  readonly images = signal<PublicationImage[]>([]);

  readonly loading = signal<boolean>(true);
  readonly saving = signal<boolean>(false);
  readonly uploadingImage = signal<boolean>(false);
  readonly error = signal<string>('');
  readonly imageError = signal<string>('');
  readonly successMessage = signal<string>('');

  readonly isEditMode = signal<boolean>(false);
  readonly publicationId = signal<number | null>(null);
  readonly publicationVersion = signal<number>(0);

  constructor() {
    afterNextRender(() => {
      const idParam = this.route.snapshot.paramMap.get('id');
      if (idParam) {
        const id = Number(idParam);
        if (!isNaN(id) && id > 0) {
          this.isEditMode.set(true);
          this.publicationId.set(id);
        }
      }

      this.loadInitialData();
    });
  }

  private loadInitialData(): void {
    this.loading.set(true);
    this.error.set('');

    const pubId = this.publicationId();
    const requests: any = {
      categories: this.categoryService.getAll(),
      municipalities: this.municipalityService.getAll(),
    };

    if (pubId !== null) {
      requests.publication = this.publicationService.getMineById(pubId);
      requests.images = this.publicationService.getMineImages(pubId).pipe(catchError(() => of([])));
    }

    forkJoin(requests)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loading.set(false)),
      )
      .subscribe({
        next: (res: any) => {
          this.categories.set(res.categories);
          this.municipalities.set(res.municipalities);

          if (res.publication) {
            const pub = res.publication;
            this.publicationVersion.set(pub.version);
            this.form.patchValue({
              title: pub.title,
              description: pub.description,
              price: pub.price,
              categoryId: pub.categoryId,
              municipalityCode: pub.municipalityCode,
            });
          }
          if (res.images) {
            this.images.set(res.images);
          }
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.error.set(apiError.message);
        },
      });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.error.set('');
    this.successMessage.set('');

    const rawValue = this.form.value;
    const dto = {
      title: rawValue.title,
      description: rawValue.description,
      price: rawValue.price !== '' && rawValue.price != null ? Number(rawValue.price) : null,
      categoryId: Number(rawValue.categoryId),
      municipalityCode: rawValue.municipalityCode,
    };

    const pubId = this.publicationId();

    const request =
      pubId !== null
        ? this.publicationService.update(pubId, { ...dto, version: this.publicationVersion() })
        : this.publicationService.create(dto);

    request
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.saving.set(false)),
      )
      .subscribe({
        next: (savedPub) => {
          if (pubId === null) {
            void this.router.navigate(['/publications', savedPub.id, 'edit']);
          } else {
            this.publicationVersion.set(savedPub.version);
            this.successMessage.set('Publicación actualizada correctamente.');
          }
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.error.set(apiError.message);
        },
      });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (!input.files || input.files.length === 0) return;

    const file = input.files[0];
    this.imageError.set('');

    if (this.images().length >= 5) {
      this.imageError.set('Máximo 5 imágenes permitidas.');
      input.value = '';
      return;
    }

    if (file.type !== 'image/jpeg' && file.type !== 'image/png') {
      this.imageError.set('Solo se permiten imágenes JPEG o PNG.');
      input.value = '';
      return;
    }

    const maxSize = 5 * 1024 * 1024; // 5 MiB
    if (file.size > maxSize) {
      this.imageError.set('El tamaño de la imagen no debe superar los 5 MiB.');
      input.value = '';
      return;
    }

    const pubId = this.publicationId();
    if (!pubId) return;

    this.uploadingImage.set(true);
    this.publicationService
      .uploadImage(pubId, file)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => {
          this.uploadingImage.set(false);
          input.value = '';
        }),
      )
      .subscribe({
        next: () => {
          this.loadImages(pubId);
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.imageError.set(apiError.message);
        },
      });
  }

  deleteImage(imgId: number): void {
    const pubId = this.publicationId();
    if (!pubId) return;
    if (this.uploadingImage()) return;

    this.uploadingImage.set(true);
    this.imageError.set('');

    this.publicationService
      .deleteImage(pubId, imgId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.uploadingImage.set(false)),
      )
      .subscribe({
        next: () => {
          this.loadImages(pubId);
        },
        error: (err: unknown) => {
          const apiError = extractApiError(err);
          this.imageError.set(apiError.message);
        },
      });
  }

  private loadImages(pubId: number): void {
    this.publicationService
      .getMineImages(pubId)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        catchError(() => of([])),
      )
      .subscribe((imgs) => {
        this.images.set(imgs);
      });
  }
}

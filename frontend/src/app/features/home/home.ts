import {
  afterNextRender,
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  signal,
} from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { Category } from '../categories/models/category.model';
import { CategoryService } from '../categories/services/category.service';
import { Publication } from '../publications/models/publication.model';
import { PublicationService } from '../publications/services/publication.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Home {
  private readonly categoryService = inject(CategoryService);
  private readonly publicationService = inject(PublicationService);
  private readonly destroyRef = inject(DestroyRef);

  readonly categories = signal<Category[]>([]);
  readonly publications = signal<Publication[]>([]);
  readonly loadingCategories = signal(true);
  readonly loadingPublications = signal(true);
  readonly categoriesError = signal(false);
  readonly publicationsError = signal(false);
  readonly query = signal('');
  readonly selectedCategory = signal<number | null>(null);

  readonly filteredPublications = computed(() => {
    const query = this.query().trim().toLocaleLowerCase('es');
    return this.publications().filter((publication) => {
      const matchesQuery = !query || [
        publication.title,
        publication.description,
        publication.categoryName,
        publication.municipalityName,
      ].some((value) => value.toLocaleLowerCase('es').includes(query));
      const matchesCategory = this.selectedCategory() === null ||
        publication.categoryId === this.selectedCategory();
      return matchesQuery && matchesCategory;
    });
  });

  constructor() {
    afterNextRender(() => {
      this.loadCategories();
      this.loadPublications();
    });
  }

  loadCategories(): void {
    this.loadingCategories.set(true);
    this.categoriesError.set(false);
    this.categoryService.getAll().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loadingCategories.set(false)),
    ).subscribe({
      next: (categories) => this.categories.set(categories),
      error: () => this.categoriesError.set(true),
    });
  }

  loadPublications(): void {
    this.loadingPublications.set(true);
    this.publicationsError.set(false);
    this.publicationService.getLatest().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loadingPublications.set(false)),
    ).subscribe({
      next: (publications) => this.publications.set(publications),
      error: () => this.publicationsError.set(true),
    });
  }

  search(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  selectCategory(id: number | null): void {
    this.selectedCategory.set(this.selectedCategory() === id ? null : id);
  }
}

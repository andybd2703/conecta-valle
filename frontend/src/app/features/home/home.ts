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
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { debounceTime, distinctUntilChanged, switchMap, finalize } from 'rxjs';
import { combineLatest } from 'rxjs';
import { Category } from '../categories/models/category.model';
import { CategoryService } from '../categories/services/category.service';
import { Municipality } from '../municipalities/models/municipality.model';
import { MunicipalityService } from '../municipalities/services/municipality.service';
import { Publication } from '../publications/models/publication.model';
import { PublicationService } from '../publications/services/publication.service';
import { AuthService } from '../../core/auth/services/auth.service';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CurrencyPipe, RouterLink, FormsModule],
  templateUrl: './home.html',
  styleUrl: './home.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class Home {
  private readonly categoryService = inject(CategoryService);
  private readonly municipalityService = inject(MunicipalityService);
  private readonly publicationService = inject(PublicationService);
  private readonly authService = inject(AuthService);
  private readonly destroyRef = inject(DestroyRef);

  readonly categories = signal<Category[]>([]);
  readonly municipalities = signal<Municipality[]>([]);
  readonly publications = signal<Publication[]>([]);
  
  readonly loadingCategories = signal(true);
  readonly loadingMunicipalities = signal(true);
  readonly loadingPublications = signal(true);
  
  readonly categoriesError = signal(false);
  readonly municipalitiesError = signal(false);
  readonly publicationsError = signal(false);

  // Filter signals
  readonly query = signal('');
  readonly selectedCategory = signal<number | null>(null);
  readonly selectedMunicipality = signal<string | null>(null);
  readonly minPrice = signal<number | null>(null);
  readonly maxPrice = signal<number | null>(null);
  readonly sort = signal<'recent' | 'price_asc' | 'price_desc'>('recent');
  readonly page = signal(0);
  readonly size = signal(12);
  readonly totalPages = signal(1);
  readonly totalElements = signal(0);

  readonly isLoggedIn = computed(() => {
    try {
      const user = (this.authService as any).currentUser;
      if (typeof user === 'function') {
        return !!user();
      }
      return !!(this.authService as any).isLoggedIn?.() || false;
    } catch {
      return false;
    }
  });

  constructor() {
    afterNextRender(() => {
      this.loadCategories();
      this.loadMunicipalities();
      this.setupCatalogStream();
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

  loadMunicipalities(): void {
    this.loadingMunicipalities.set(true);
    this.municipalitiesError.set(false);
    const method = (this.municipalityService as any).getAll || (this.municipalityService as any).getMunicipalities;
    if (method) {
      method.call(this.municipalityService).pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.loadingMunicipalities.set(false)),
      ).subscribe({
        next: (municipalities: Municipality[]) => this.municipalities.set(municipalities),
        error: () => this.municipalitiesError.set(true),
      });
    } else {
      this.loadingMunicipalities.set(false);
    }
  }

  setupCatalogStream(): void {
    const queryObs$ = toObservable(this.query);
    const categoryObs$ = toObservable(this.selectedCategory);
    const municipalityObs$ = toObservable(this.selectedMunicipality);
    const minPriceObs$ = toObservable(this.minPrice);
    const maxPriceObs$ = toObservable(this.maxPrice);
    const sortObs$ = toObservable(this.sort);
    const pageObs$ = toObservable(this.page);
    const sizeObs$ = toObservable(this.size);

    combineLatest([
      queryObs$,
      categoryObs$,
      municipalityObs$,
      minPriceObs$,
      maxPriceObs$,
      sortObs$,
      pageObs$,
      sizeObs$,
    ]).pipe(
      debounceTime(350),
      distinctUntilChanged((prev, curr) => JSON.stringify(prev) === JSON.stringify(curr)),
      switchMap(([q, categoryId, municipalityCode, minPrice, maxPrice, sort, page, size]) => {
        this.loadingPublications.set(true);
        this.publicationsError.set(false);
        const criteria = {
          q: q ? q.trim().slice(0, 100) : undefined,
          categoryId: categoryId !== null ? categoryId : undefined,
          municipalityCode: municipalityCode || undefined,
          minPrice: minPrice !== null && !isNaN(minPrice) ? minPrice : undefined,
          maxPrice: maxPrice !== null && !isNaN(maxPrice) ? maxPrice : undefined,
          sort,
          page,
          size,
        };
        return this.publicationService.getCatalog(criteria);
      }),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.loadingPublications.set(false)),
    ).subscribe({
      next: (response: any) => {
        this.loadingPublications.set(false);
        if (Array.isArray(response)) {
          this.publications.set(response);
          this.totalPages.set(1);
          this.totalElements.set(response.length);
        } else if (response && Array.isArray(response.content)) {
          this.publications.set(response.content);
          this.totalPages.set(response.totalPages ?? 1);
          this.totalElements.set(response.totalElements ?? response.content.length);
        } else {
          this.publications.set([]);
          this.totalPages.set(1);
          this.totalElements.set(0);
        }
      },
      error: () => {
        this.loadingPublications.set(false);
        this.publicationsError.set(true);
      },
    });
  }

  onSearchInput(event: Event): void {
    const val = (event.target as HTMLInputElement).value;
    if (val.length <= 100) {
      this.query.set(val);
    } else {
      this.query.set(val.slice(0, 100));
    }
    this.page.set(0);
  }

  selectCategory(id: number | null): void {
    this.selectedCategory.set(this.selectedCategory() === id ? null : id);
    this.page.set(0);
  }

  onMunicipalityChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    this.selectedMunicipality.set(val || null);
    this.page.set(0);
  }

  onSortChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value as 'recent' | 'price_asc' | 'price_desc';
    this.sort.set(val);
    this.page.set(0);
  }

  onPriceChange(): void {
    this.page.set(0);
  }

  clearFilters(): void {
    this.query.set('');
    this.selectedCategory.set(null);
    this.selectedMunicipality.set(null);
    this.minPrice.set(null);
    this.maxPrice.set(null);
    this.sort.set('recent');
    this.page.set(0);
  }

  prevPage(): void {
    if (this.page() > 0) {
      this.page.update(p => p - 1);
      window.scrollTo({ top: 500, behavior: 'smooth' });
    }
  }

  nextPage(): void {
    if (this.page() < this.totalPages() - 1) {
      this.page.update(p => p + 1);
      window.scrollTo({ top: 500, behavior: 'smooth' });
    }
  }

  hasActiveFilters(): boolean {
    return (
      this.query().trim() !== '' ||
      this.selectedCategory() !== null ||
      this.selectedMunicipality() !== null ||
      this.minPrice() !== null ||
      this.maxPrice() !== null ||
      this.sort() !== 'recent'
    );
  }
}

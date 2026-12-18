import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  CatalogCriteria,
  CreatePublicationRequest,
  Publication,
  PublicationImage,
  PublicationPage,
  PublicationStatusRequest,
  UpdatePublicationRequest,
} from '../models/publication.model';

@Injectable({ providedIn: 'root' })
export class PublicationService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/publications`;

  getLatest(): Observable<Publication[]> {
    return this.http.get<PublicationPage>(this.apiUrl, {
      params: { page: 0, size: 8 },
    }).pipe(switchMap((page) => {
      if (page.content.length === 0) return of([]);
      return forkJoin(page.content.map((publication) =>
        this.getImages(publication.id).pipe(
          map((images) => ({
            ...publication,
            imageUrl: images[0]
              ? environment.apiUrl.startsWith('http')
                ? new URL(images[0].url, environment.apiUrl).toString()
                : images[0].url
              : undefined,
          })),
          catchError(() => of(publication)),
        ),
      ));
    }));
  }

  getCatalog(criteria: CatalogCriteria): Observable<PublicationPage> {
    let params = new HttpParams();
    if (criteria.page !== undefined) params = params.set('page', criteria.page);
    if (criteria.size !== undefined) params = params.set('size', criteria.size);
    if (criteria.q) params = params.set('q', criteria.q);
    if (criteria.categoryId !== undefined) params = params.set('categoryId', criteria.categoryId);
    if (criteria.municipalityCode) params = params.set('municipalityCode', criteria.municipalityCode);
    if (criteria.minPrice !== undefined) params = params.set('minPrice', criteria.minPrice);
    if (criteria.maxPrice !== undefined) params = params.set('maxPrice', criteria.maxPrice);
    if (criteria.sort) params = params.set('sort', criteria.sort);

    return this.http.get<PublicationPage>(this.apiUrl, { params });
  }

  getById(id: number): Observable<Publication> {
    return this.http.get<Publication>(`${this.apiUrl}/${id}`);
  }

  getMine(page = 0, size = 20): Observable<PublicationPage> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PublicationPage>(`${this.apiUrl}/mine`, { params });
  }

  getMineById(id: number): Observable<Publication> {
    return this.http.get<Publication>(`${this.apiUrl}/mine/${id}`);
  }

  create(dto: CreatePublicationRequest): Observable<Publication> {
    return this.http.post<Publication>(this.apiUrl, dto);
  }

  update(id: number, dto: UpdatePublicationRequest): Observable<Publication> {
    return this.http.put<Publication>(`${this.apiUrl}/${id}`, dto);
  }

  changeStatus(id: number, dto: PublicationStatusRequest): Observable<Publication> {
    return this.http.patch<Publication>(`${this.apiUrl}/${id}/status`, dto);
  }

  archive(id: number, version: number): Observable<void> {
    const params = new HttpParams().set('version', version);
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { params });
  }

  getImages(publicationId: number): Observable<PublicationImage[]> {
    return this.http.get<PublicationImage[]>(`${this.apiUrl}/${publicationId}/images`);
  }

  getMineImages(publicationId: number): Observable<PublicationImage[]> {
    return this.http.get<PublicationImage[]>(`${this.apiUrl}/mine/${publicationId}/images`);
  }

  uploadImage(publicationId: number, file: File): Observable<PublicationImage> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<PublicationImage>(`${this.apiUrl}/${publicationId}/images`, formData);
  }

  deleteImage(publicationId: number, imageId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${publicationId}/images/${imageId}`);
  }
}

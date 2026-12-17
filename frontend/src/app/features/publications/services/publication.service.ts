import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, catchError, forkJoin, map, of, switchMap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { Publication, PublicationImage, PublicationPage } from '../models/publication.model';

@Injectable({ providedIn: 'root' })
export class PublicationService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/publications`;

  getLatest(): Observable<Publication[]> {
    return this.http.get<PublicationPage>(this.apiUrl, {
      params: { page: 0, size: 8 },
    }).pipe(switchMap((page) => forkJoin(page.content.map((publication) =>
      this.http.get<PublicationImage[]>(`${this.apiUrl}/${publication.id}/images`).pipe(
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
    ))));
  }
}

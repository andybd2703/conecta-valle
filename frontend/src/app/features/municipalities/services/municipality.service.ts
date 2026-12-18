import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, shareReplay } from 'rxjs';

import { Municipality } from '../models/municipality.model';
import { environment } from '../../../../environments/environment';

@Injectable({
  providedIn: 'root',
})
export class MunicipalityService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/municipalities`;

  private municipalities$?: Observable<Municipality[]>;

  getAll(): Observable<Municipality[]> {
    if (!this.municipalities$) {
      this.municipalities$ = this.http.get<Municipality[]>(this.apiUrl).pipe(
        shareReplay({ bufferSize: 1, refCount: false }),
      );
    }
    return this.municipalities$;
  }
}

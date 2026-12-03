import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PracticeRecord } from './practice-record';

@Injectable({ providedIn: 'root' })
export class PracticeRecordApiService {
  private readonly http = inject(HttpClient);

  list(category: string): Observable<PracticeRecord[]> {
    return this.http.get<PracticeRecord[]>(`/api/records/${category}`);
  }

  create(category: string, record: Omit<PracticeRecord, 'id'>): Observable<PracticeRecord> {
    return this.http.post<PracticeRecord>(`/api/records/${category}`, record);
  }

  delete(category: string, id: string): Observable<void> {
    return this.http.delete<void>(`/api/records/${category}/${id}`);
  }
}

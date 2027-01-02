import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  VehicleValuationRequest,
  VehicleValuationResponse,
} from '../../../shared/models/collateral.model';

@Injectable({ providedIn: 'root' })
export class CollateralService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/collateral';

  valuate(
    request: VehicleValuationRequest
  ): Observable<VehicleValuationResponse> {
    return this.http.post<VehicleValuationResponse>(
      `${this.baseUrl}/valuate`,
      request
    );
  }
}

import {
  inject,
  Injectable
} from '@angular/core';
import {
  HttpClient,
  HttpParams
} from '@angular/common/http';
import {
  AddRooftopRequest,
  DealerDocument,
  DealerOriginationProfileDto,
  DealerReserveCalculationRequest,
  DealerReserveDetails,
  DealerResponse,
  DealerSettlementInstructionsDto,
  OnboardDealerRequest,
  UpdateGovernanceRequest
} from '../../../shared/models/dealer.model';
import {
  Observable,
  of
} from 'rxjs';

@Injectable({
  providedIn : 'root'
})
export class DealerService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/dealers';

  onboard(request : OnboardDealerRequest) : Observable<DealerDocument> {
    return this.http.post<DealerDocument>(this.baseUrl, request);
  }

  addRooftop(dealerId : string, request : AddRooftopRequest) : Observable<DealerDocument> {
    const params = new HttpParams().set("dealerId", dealerId);
    return this.http.post<DealerDocument>(`${this.baseUrl}/rooftop`, request, { params });
  }

  getOriginationProfile(dealerId: string, rooftopId: string) : Observable<DealerOriginationProfileDto> {
    const params = new HttpParams()
      .set('dealerId', dealerId)
      .set('rooftopId', rooftopId);
    return this.http.get<DealerOriginationProfileDto>(`${this.baseUrl}/profile`, { params });
  }

  calculateReserve(dealerId: string, request: DealerReserveCalculationRequest) : Observable<DealerReserveDetails> {
    return this.http.post<DealerReserveDetails>(
      `${this.baseUrl}/${encodeURIComponent(dealerId)}/reserve`,
      request
    );
  }

  getSettlementInstructions(dealerId: string): Observable<DealerSettlementInstructionsDto> {
    return this.http.get<DealerSettlementInstructionsDto>(
      `${this.baseUrl}/${encodeURIComponent(dealerId)}/settlement-instructions`
    );
  }

  updateGovernance(dealerId: string, request: UpdateGovernanceRequest): Observable<DealerResponse> {
    return this.http.patch<DealerResponse>(
      `${this.baseUrl}/${encodeURIComponent(dealerId)}/governance`,
      request
    );
  }

  search(query: string): Observable<DealerDocument[]> {
    const trimmed = query.trim();
    if (!trimmed) {
      return of([]);
    }
    const params = new HttpParams().set('q', trimmed);
    return this.http.get<DealerDocument[]>(this.baseUrl, { params });
  }

}

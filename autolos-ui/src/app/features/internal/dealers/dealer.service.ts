import {inject, Injectable} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {DealerDocument, OnboardDealerRequest} from '../../../shared/models/dealer.model';
import {Observable} from 'rxjs';

@Injectable({
  providedIn : 'root'
})
export class DealerService {

  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1/dealers';

  onboard(request : OnboardDealerRequest) : Observable<DealerDocument> {
    return this.http.post<DealerDocument>(this.baseUrl, request);
  }

}

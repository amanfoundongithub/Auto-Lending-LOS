import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import {
  catchError,
  debounceTime,
  distinctUntilChanged,
  of,
  switchMap,
  tap,
} from 'rxjs';
import { DealerDocument } from '../../../../../../../shared/models/dealer.model';
import { DealerService } from '../../../../../../internal/dealers/dealer.service';

export interface RooftopOption {
  code: string;
  label: string;
}

@Component({
  selector: 'app-dealer-step',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './dealer-step.component.html',
  styleUrl: './dealer-step.component.scss',
})
export class DealerStepComponent implements OnInit {
  private readonly dealerService = inject(DealerService);
  private readonly destroyRef = inject(DestroyRef);

  /** Parent's form.controls.dealer FormGroup */
  readonly dealerGroup = input.required<FormGroup>();
  /** Currently selected dealer (passed back in edit mode or when navigating back to Step 1) */
  readonly selectedDealer = input<DealerDocument | null>(null);
  /** Emits whenever the user selects or clears a dealer */
  readonly dealerChange = output<DealerDocument | null>();

  readonly channels = ['DEALER_PORTAL', 'IN_STORE', 'ONLINE', 'PHONE'];

  readonly dealerSearchControl = new FormControl('', { nonNullable: true });
  readonly dealerResults = signal<DealerDocument[]>([]);
  readonly dealerSearching = signal<boolean>(false);
  readonly showDealerDropdown = signal<boolean>(false);

  readonly availableRooftops = computed<RooftopOption[]>(() => {
    const dealer = this.selectedDealer() as Record<string, any> | null;
    if (!dealer) return [];

    const rawList: any[] =
      (Array.isArray(dealer['rooftops']) && dealer['rooftops']) ||
      (Array.isArray(dealer['branches']) && dealer['branches']) ||
      [];

    return rawList
      .map((r) => {
        const code = String(
          r?.rooftopId ??
          r?.branchCode ??
          r?.rooftopCode ??
          r?.code ??
          r?.id ??
          ''
        ).trim();
        if (!code) return null;
        const name = String(r?.name ?? r?.rooftopName ?? r?.city ?? '').trim();
        return {
          code,
          label: name ? `${code} — ${name}` : code,
        };
      })
      .filter((opt): opt is RooftopOption => opt !== null);
  });

  ngOnInit(): void {
    this.dealerSearchControl.valueChanges
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        tap((query) => {
          const trimmed = query.trim();
          if (!trimmed) {
            this.dealerResults.set([]);
            this.showDealerDropdown.set(false);
            this.dealerSearching.set(false);
          } else {
            this.dealerSearching.set(true);
            this.showDealerDropdown.set(true);
          }
        }),
        switchMap((query) => {
          const trimmed = query.trim();
          if (!trimmed) return of([]);
          return this.dealerService.search(trimmed).pipe(
            catchError(() => of([]))
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((results) => {
        this.dealerSearching.set(false);
        this.dealerResults.set(results ?? []);
      });
  }

  onSearchFocus(): void {
    if (
      this.dealerSearchControl.value.trim().length > 0 &&
      !this.selectedDealer()
    ) {
      this.showDealerDropdown.set(true);
    }
  }

  selectDealer(dealer: DealerDocument): void {
    this.dealerGroup().get('dealerId')?.setValue(dealer.id);
    this.showDealerDropdown.set(false);
    this.dealerResults.set([]);
    this.dealerSearchControl.setValue('', { emitEvent: false });

    const rooftops = this.extractRooftops(dealer);
    this.dealerGroup()
      .get('branchCode')
      ?.setValue(rooftops.length > 0 ? rooftops[0].code : '');

    this.dealerChange.emit(dealer);
  }

  clearSelectedDealer(): void {
    this.dealerGroup().get('dealerId')?.setValue('');
    this.dealerGroup().get('branchCode')?.setValue('');
    this.dealerSearchControl.setValue('', { emitEvent: false });
    this.dealerResults.set([]);
    this.showDealerDropdown.set(false);
    this.dealerChange.emit(null);
  }

  closeDropdownDelayed(): void {
    setTimeout(() => this.showDealerDropdown.set(false), 180);
  }

  private extractRooftops(dealer: DealerDocument): RooftopOption[] {
    const raw = dealer as Record<string, any>;
    const rawList: any[] =
      (Array.isArray(raw['rooftops']) && raw['rooftops']) ||
      (Array.isArray(raw['branches']) && raw['branches']) ||
      [];

    return rawList
      .map((r) => {
        const code = String(
          r?.rooftopId ??
          r?.branchCode ??
          r?.rooftopCode ??
          r?.code ??
          r?.id ??
          ''
        ).trim();
        if (!code) return null;
        const name = String(r?.name ?? r?.rooftopName ?? r?.city ?? '').trim();
        return { code, label: name ? `${code} — ${name}` : code };
      })
      .filter((opt): opt is RooftopOption => opt !== null);
  }
}

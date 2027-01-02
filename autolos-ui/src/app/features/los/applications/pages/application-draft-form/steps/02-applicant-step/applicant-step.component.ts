import {
  Component,
  DestroyRef,
  OnInit,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormArray,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
} from '@angular/forms';
import {
  catchError,
  debounceTime,
  distinctUntilChanged,
  of,
  switchMap,
  tap,
} from 'rxjs';
import { Customer } from '../../../../../../../shared/models/customer.model';
import { CustomerService } from '../../../../../../internal/customers/customer.service';

export type ApplicantEntryMode = 'SEARCH' | 'MANUAL';

@Component({
  selector: 'app-applicant-step',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './applicant-step.component.html',
  styleUrl: './applicant-step.component.scss',
})
export class ApplicantStepComponent implements OnInit {
  private readonly customerService = inject(CustomerService);
  private readonly destroyRef = inject(DestroyRef);

  /** Parent's form.controls.primaryApplicant FormGroup */
  readonly primaryApplicantGroup = input.required<FormGroup>();
  /** Parent's form.controls.coApplicants FormArray */
  readonly coApplicantsArray = input.required<FormArray<FormGroup>>();
  /** Emitted when the user clicks + Add Co-Applicant */
  readonly addCoApplicant = output<void>();
  /** Emitted when the user removes a co-applicant by index */
  readonly removeCoApplicant = output<number>();

  readonly employmentStatuses = [
    'FULL_TIME',
    'PART_TIME',
    'SELF_EMPLOYED',
    'CONTRACT',
    'RETIRED',
  ];

  // Accordion state
  readonly expandedPrimary = signal<boolean>(true);
  readonly expandedCoApplicants = signal<Set<number>>(new Set([0]));

  // Mode toggle: 'SEARCH' or 'MANUAL'
  readonly primaryMode = signal<ApplicantEntryMode>('SEARCH');

  // Primary customer search state
  readonly primarySearchControl = new FormControl('', { nonNullable: true });
  readonly primaryResults = signal<Customer[]>([]);
  readonly primarySearching = signal<boolean>(false);
  readonly showPrimaryDropdown = signal<boolean>(false);
  readonly selectedPrimaryCustomer = signal<Customer | null>(null);

  // Co-applicant search state (keyed by FormArray index)
  readonly coModes = signal<Record<number, ApplicantEntryMode>>({});
  readonly coSearchControls = new Map<number, FormControl<string>>();
  readonly coResults = signal<Record<number, Customer[]>>({});
  readonly coSearching = signal<Record<number, boolean>>({});
  readonly showCoDropdown = signal<Record<number, boolean>>({});
  readonly selectedCoCustomers = signal<Record<number, Customer | null>>({});

  ngOnInit(): void {
    this.primarySearchControl.valueChanges
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        tap((q) => {
          const trimmed = q.trim();
          if (!trimmed) {
            this.primaryResults.set([]);
            this.showPrimaryDropdown.set(false);
            this.primarySearching.set(false);
          } else {
            this.primarySearching.set(true);
            this.showPrimaryDropdown.set(true);
          }
        }),
        switchMap((q) => {
          const trimmed = q.trim();
          if (!trimmed) return of([]);
          return this.customerService.search(trimmed).pipe(
            catchError(() => of([]))
          );
        }),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((results) => {
        this.primarySearching.set(false);
        this.primaryResults.set(results ?? []);
      });
  }

  // ---------------------------------------------------------------------------
  // Normalization Helper (handles string | string[] | contact object)
  // ---------------------------------------------------------------------------

  toFirstString(value: unknown): string {
    if (typeof value === 'string') return value.trim();
    if (value == null) return '';
    if (Array.isArray(value)) return this.toFirstString(value[0]);
    if (typeof value === 'object') {
      const obj = value as Record<string, unknown>;
      return String(
        obj['value'] ?? obj['email'] ?? obj['address'] ?? obj['number'] ?? ''
      ).trim();
    }
    return String(value).trim();
  }

  // ---------------------------------------------------------------------------
  // Primary Applicant Helpers
  // ---------------------------------------------------------------------------

  get primaryDisplayName(): string {
    const p = this.primaryApplicantGroup().getRawValue();
    const full = `${p.firstName || ''} ${p.lastName || ''}`.trim();
    return full || 'Not entered yet';
  }

  setPrimaryMode(mode: ApplicantEntryMode): void {
    this.primaryMode.set(mode);
    this.showPrimaryDropdown.set(false);
  }

  onPrimarySearchFocus(): void {
    if (
      this.primarySearchControl.value.trim().length > 0 &&
      !this.selectedPrimaryCustomer()
    ) {
      this.showPrimaryDropdown.set(true);
    }
  }

  closePrimaryDropdownDelayed(): void {
    setTimeout(() => this.showPrimaryDropdown.set(false), 180);
  }

  selectPrimaryCustomer(customer: Customer): void {
    this.selectedPrimaryCustomer.set(customer);
    this.patchApplicantGroup(this.primaryApplicantGroup(), customer);
    this.showPrimaryDropdown.set(false);
    this.primaryResults.set([]);
    this.primarySearchControl.setValue('', { emitEvent: false });
  }

  clearPrimaryCustomer(): void {
    this.selectedPrimaryCustomer.set(null);
    this.primarySearchControl.setValue('', { emitEvent: false });
    this.primaryResults.set([]);
    this.showPrimaryDropdown.set(false);
  }

  // ---------------------------------------------------------------------------
  // Co-Applicant Helpers
  // ---------------------------------------------------------------------------

  onAddCoApplicant(): void {
    const nextIdx = this.coApplicantsArray().length;
    this.addCoApplicant.emit();
    const next = new Set(this.expandedCoApplicants());
    next.add(nextIdx);
    this.expandedCoApplicants.set(next);
    this.setCoMode(nextIdx, 'SEARCH');
  }

  onRemoveCoApplicant(index: number): void {
    this.removeCoApplicant.emit(index);
    const next = new Set<number>();
    this.expandedCoApplicants().forEach((i) => {
      if (i < index) next.add(i);
      if (i > index) next.add(i - 1);
    });
    this.expandedCoApplicants.set(next);
  }

  toggleCoApplicant(index: number): void {
    const next = new Set(this.expandedCoApplicants());
    if (next.has(index)) {
      next.delete(index);
    } else {
      next.add(index);
    }
    this.expandedCoApplicants.set(next);
  }

  isCoApplicantExpanded(index: number): boolean {
    return this.expandedCoApplicants().has(index);
  }

  coApplicantName(index: number): string {
    const val = this.coApplicantsArray().at(index)?.getRawValue();
    if (!val) return '';
    return `${val.firstName || ''} ${val.lastName || ''}`.trim();
  }

  getCoMode(index: number): ApplicantEntryMode {
    return this.coModes()[index] ?? 'SEARCH';
  }

  setCoMode(index: number, mode: ApplicantEntryMode): void {
    this.coModes.update((m) => ({ ...m, [index]: mode }));
    this.showCoDropdown.update((d) => ({ ...d, [index]: false }));
  }

  getCoSearchControl(index: number): FormControl<string> {
    let ctrl = this.coSearchControls.get(index);
    if (!ctrl) {
      ctrl = new FormControl('', { nonNullable: true });
      this.coSearchControls.set(index, ctrl);
      ctrl.valueChanges
        .pipe(
          debounceTime(300),
          distinctUntilChanged(),
          tap((q) => {
            const trimmed = q.trim();
            if (!trimmed) {
              this.coResults.update((r) => ({ ...r, [index]: [] }));
              this.showCoDropdown.update((d) => ({ ...d, [index]: false }));
              this.coSearching.update((s) => ({ ...s, [index]: false }));
            } else {
              this.coSearching.update((s) => ({ ...s, [index]: true }));
              this.showCoDropdown.update((d) => ({ ...d, [index]: true }));
            }
          }),
          switchMap((q) => {
            const trimmed = q.trim();
            if (!trimmed) return of([]);
            return this.customerService.search(trimmed).pipe(
              catchError(() => of([]))
            );
          }),
          takeUntilDestroyed(this.destroyRef)
        )
        .subscribe((results) => {
          this.coSearching.update((s) => ({ ...s, [index]: false }));
          this.coResults.update((r) => ({ ...r, [index]: results ?? [] }));
        });
    }
    return ctrl;
  }

  onCoSearchFocus(index: number): void {
    const val = this.getCoSearchControl(index).value.trim();
    if (val.length > 0 && !this.selectedCoCustomers()[index]) {
      this.showCoDropdown.update((d) => ({ ...d, [index]: true }));
    }
  }

  closeCoDropdownDelayed(index: number): void {
    setTimeout(() => {
      this.showCoDropdown.update((d) => ({ ...d, [index]: false }));
    }, 180);
  }

  selectCoCustomer(index: number, customer: Customer): void {
    this.selectedCoCustomers.update((c) => ({ ...c, [index]: customer }));
    const group = this.coApplicantsArray().at(index);
    if (group) {
      this.patchApplicantGroup(group, customer);
    }
    this.showCoDropdown.update((d) => ({ ...d, [index]: false }));
    this.coResults.update((r) => ({ ...r, [index]: [] }));
    this.getCoSearchControl(index).setValue('', { emitEvent: false });
  }

  clearCoCustomer(index: number): void {
    this.selectedCoCustomers.update((c) => ({ ...c, [index]: null }));
    this.getCoSearchControl(index).setValue('', { emitEvent: false });
    this.coResults.update((r) => ({ ...r, [index]: [] }));
    this.showCoDropdown.update((d) => ({ ...d, [index]: false }));
  }

  // ---------------------------------------------------------------------------
  // Patch Helper (maps Customer fields into ApplicantRecord FormGroup)
  // ---------------------------------------------------------------------------

  private patchApplicantGroup(group: FormGroup, customer: Customer): void {
    const c = customer as Record<string, any>;
    group.patchValue({
      firstName: this.toFirstString(c['firstName']),
      lastName: this.toFirstString(c['lastName']),
      dateOfBirth: this.toFirstString(c['dateOfBirth']),
      taxIdentifier: this.toFirstString(c['taxIdentifier'] ?? c['taxId']),
      email: this.toFirstString(c['email']),
      mobileNumber: this.toFirstString(c['mobileNumber'] ?? c['phoneNumber']),
      monthlyHousingExpense: Number(c['monthlyHousingExpense'] ?? 0),
    });

    const rawAddr = c['currentAddress'] ?? c['address'];
    const addr = Array.isArray(rawAddr) ? rawAddr[0] : rawAddr;
    if (addr) {
      group.get('currentAddress')?.patchValue({
        addressLine1: this.toFirstString(addr.addressLine1 ?? addr.streetAddress),
        addressLine2: this.toFirstString(addr.addressLine2),
        city: this.toFirstString(addr.city),
        state: this.toFirstString(addr.state),
        country: this.toFirstString(addr.country) || 'US',
        postalCode: this.toFirstString(addr.postalCode),
      });
    }

    const emp = c['employment'];
    if (emp) {
      group.get('employment')?.patchValue({
        employmentStatus: this.toFirstString(emp.employmentStatus) || 'FULL_TIME',
        employerName: this.toFirstString(emp.employerName),
        employerPhone: this.toFirstString(emp.employerPhone),
        designation: this.toFirstString(emp.designation),
        monthsOnJob: Number(emp.monthsOnJob ?? emp.employmentDurationMonths ?? 0),
        statedGrossMonthlyIncome: Number(
          emp.statedGrossMonthlyIncome ?? emp.monthlyGrossIncome ?? 0
        ),
        otherMonthlyIncome: Number(emp.otherMonthlyIncome ?? 0),
      });
    } else if (c['employerName'] || c['monthlyGrossIncome'] != null) {
      group.get('employment')?.patchValue({
        employerName: this.toFirstString(c['employerName']),
        monthsOnJob: Number(c['employmentDurationMonths'] ?? 0),
        statedGrossMonthlyIncome: Number(c['monthlyGrossIncome'] ?? 0),
      });
    }
  }
}

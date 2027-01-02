import { ApplicantDto } from './customer.model';

/** Maps directly to com.autolos.contracts.new_deal.DealerRecord */
export interface DealerRecord {
  dealerId: string;
  branchCode: string;
  channel: string;
  salesPersonId: string;
}

/** Maps directly to com.autolos.contracts.new_deal.AddressRecord */
export interface AddressRecord {
  addressLine1: string;
  addressLine2?: string | null;
  city: string;
  state: string;
  country: string;
  postalCode: string;
}

/** Maps directly to com.autolos.contracts.new_deal.EmploymentRecord */
export interface EmploymentRecord {
  employmentStatus: string;
  employerName: string;
  employerPhone: string;
  designation: string;
  monthsOnJob: number;
  statedGrossMonthlyIncome: number;
  otherMonthlyIncome?: number | null;
}

/** Maps directly to com.autolos.contracts.new_deal.ApplicantRecord */
export interface ApplicantRecord {
  firstName: string;
  lastName: string;
  dateOfBirth: string; // ISO YYYY-MM-DD
  taxIdentifier: string;
  email: string;
  mobileNumber: string;
  currentAddress: AddressRecord;
  employment: EmploymentRecord;
  monthlyHousingExpense: number;
}

/** Maps directly to com.autolos.contracts.new_deal.VehicleRecord */
export interface VehicleRecord {
  condition: string;
  vehicleIdentifier: string;
  year: number;
  manufacturer: string;
  model: string;
  trim?: string | null;
  odometerReading: number;
  exteriorColor?: string | null;
  msrp: number;
}

/** Maps directly to com.autolos.contracts.new_deal.TradeInRecord */
export interface TradeInRecord {
  vehicleIdentifier: string;
  year: number;
  manufacturer: string;
  model: string;
  odometerMileage: number;
  allowanceAmount: number;
  payoffAmount: number;
  lienholderName?: string | null;
}

/** Maps directly to com.autolos.contracts.new_deal.AnciliaryProductRecord */
export interface AnciliaryProductRecord {
  code: string;
  name: string;
  price: number;
}

/** Maps directly to com.autolos.contracts.new_deal.DealRecord */
export interface DealRecord {
  scenarioId: string;
  selected: boolean;
  vehicleSellingPrice: number;
  cashDownPayment: number;
  requestedTermMonths: number;
  dealerProposedApr: number;
  dealerMarkupBps: number;
  documentationFee: number;
  registrationAndTaxFee: number;
  tradeInDetails?: TradeInRecord | null;
  ancillaryProductRecords: AnciliaryProductRecord[];
}

/** Maps directly to com.autolos.contracts.new_deal.ConsentRecord */
export interface ConsentRecord {
  creditPullConsentGranted: boolean;
  eSignConsentGranted: boolean;
  consentTimestamp: string; // ISO-8601 Instant
  consentIpAddress: string;
  consentRecordedBy: string;
}

/** Maps directly to com.autolos.application.models.NewApplicationRequest */
export interface NewApplicationRequest {
  dealer: DealerRecord;
  primaryApplicant: ApplicantRecord;
  coApplicants: ApplicantRecord[];
  vehicle: VehicleRecord;
  dealStructure: DealRecord[];
  consentRecord: ConsentRecord;
}

/** Maps directly to com.autolos.application.models.UpdateApplicationRequest */
export interface UpdateApplicationRequest {
  dealer?: DealerRecord | null;
  primaryApplicant?: ApplicantRecord | null;
  coApplicants?: ApplicantRecord[] | null;
  vehicle?: VehicleRecord | null;
  dealStructure?: DealRecord[] | null;
  consentRecord?: ConsentRecord | null;
}

// ---------------------------------------------------------------------------
// Response Enums & Nested DTOs
// ---------------------------------------------------------------------------

/** Maps directly to com.autolos.contracts.enums.ApplicationStatus */
export type ApplicationStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'IN_REVIEW'
  | 'UNDER_FRAUD_REVIEW'
  | 'PENDING_MANUAL_REVIEW'
  | 'DECIDED_APPROVED'
  | 'DECIDED_CONDITIONALLY_APPROVED'
  | 'DECIDED_COUNTER_OFFER'
  | 'COUNTER_OFFER_ACCEPTED'
  | 'DECIDED_DECLINED'
  | 'STIPULATIONS_PENDING'
  | 'STIPULATIONS_CLEARED'
  | 'RATE_EXPIRED'
  | 'CONTRACT_GENERATED'
  | 'PARTIALLY_SIGNED'
  | 'CONTRACT_SIGNED'
  | 'FUNDING_PENDING'
  | 'FUNDED'
  | 'CANCELLED'
  | 'EXPIRED';

/** Maps directly to com.autolos.contracts.enums.VehicleCondition */
export type VehicleCondition = 'NEW' | 'USED' | 'CERTIFIED_PRE_OWNED';

/** Maps directly to com.autolos.application.domain.StipulationStatus */
export type StipulationStatus =
  | 'PENDING'
  | 'SUBMITTED'
  | 'VERIFIED'
  | 'WAIVED'
  | string;

/** Maps directly to com.autolos.contracts.enums.DealerTier */
export type DealerTier = 'PLATINUM' | 'GOLD' | 'SILVER' | 'BRONZE' | string;

/** Maps directly to com.autolos.application.domain.SignatureRecord */
export interface SignatureRecord {
  role: string;
  signedBy: string;
  ipAddress: string;
  signatureMethod: string;
  signedAt: string; // ISO-8601 Instant
}

/** Maps directly to com.autolos.application.domain.StipulationItem */
export interface StipulationItem {
  stipulationCode: string;
  status: StipulationStatus;
  documentId?: string | null;
  verifiedBy?: string | null;
  updatedAt?: string | null; // ISO-8601 Instant
  underwriterNotes?: string | null;
}

/** Maps directly to com.autolos.contracts.dto.CounterOfferDetails */
export interface CounterOfferDetails {
  counterOfferId: string;
  originalRequestedLoanAmount: number;
  counterLoanAmount: number;
  originalDownPayment: number;
  requiredTotalDownPayment: number;
  additionalDownPaymentRequired: number;
  maxAllowableLtv: number;
  currentLtv: number;
  proposedTenorMonths: number;
  reason: string;
  expiresAt?: string | null; // ISO-8601 Instant
}

/** Maps directly to com.autolos.contracts.dto.TradeInDetailsDto */
export interface TradeInDetailsDto {
  vin: string;
  make: string;
  model: string;
  year: number;
  mileage: number;
  allowanceAmount: number;
  payoffAmount: number;
  priorLienholderName?: string | null;
  priorLienholderAccountNumber?: string | null;
}

/** Maps directly to com.autolos.contracts.dto.TilaFeeDto */
export interface TilaFeeDto {
  description: string;
  amount: number;
  paidTo: string;
  includedInAmountFinanced: boolean;
}

/** Maps directly to com.autolos.contracts.dto.DealStructureDto */
export interface DealStructureDto {
  requestedLoanAmount: number;
  downPayment: number;
  tradeInAllowance?: number | null;
  tradeInPayoff?: number | null;
  tradeInDetails?: TradeInDetailsDto | null;
  tenorMonths: number;
  gapInsuranceAmount?: number | null;
  warrantyAmount?: number | null;
  dealerMarkupRate?: number | null;
  fees: TilaFeeDto[];
}

/** Maps directly to com.autolos.contracts.dto.DealerReserveDetails */
export interface DealerReserveDetails {
  dealerId: string;
  appliedTier: DealerTier;
  baseBuyRate: number;
  finalBuyRate: number;
  markupRate: number;
  contractApr: number;
  approvedAmount: number;
  tenorMonths: number;
  buyRateMonthlyPayment: number;
  contractMonthlyPayment: number;
  totalInterestSpread: number;
  dealerSplitRatio: number;
  upfrontReserveDisbursement: number;
  lenderRetainedReserve: number;
  subjectToNinetyDayRecourse: boolean;
}

/** Maps directly to com.autolos.contracts.dto.ComplianceCheckResult */
export interface ComplianceCheckResult {
  passed: boolean;
  ofacSanctionHit: boolean;
  ofacHitDetails?: string | null;
  ssnDeceasedRecord: boolean;
  ssnIssuedPriorToDob: boolean;
  addressMismatch: boolean;
  highRiskAddress: boolean;
  requiredMitigatingStipulations: string[];
  complianceDisqualifications: string[];
  screenedAt?: string | null; // ISO-8601 Instant
}

/** Maps directly to com.autolos.contracts.events.CoApplicantCreditScore */
export interface CoApplicantCreditScore {
  customerId?: string | null;
  firstName?: string | null;
  lastName?: string | null;
  creditScore?: number | null;
  monthlyDebtObligations?: number | null;
  hasBankruptcy: boolean;
}

/** Maps directly to com.autolos.contracts.dto.PolicyOverrideRecord */
export interface PolicyOverrideRecord {
  underwriterId: string;
  underwriterRole: string;
  overrideType: string;
  originalValue?: number | null;
  overriddenValue?: number | null;
  rateDiscountBps?: number | null;
  reasonCode: string;
  justificationNotes: string;
  compensatingFactors: string[];
  approvedAt?: string | null; // ISO-8601 Instant
}

/** Maps directly to com.autolos.contracts.dto.IncomeVerificationResult */
export interface IncomeVerificationResult {
  applicantType: string;
  employerName: string;
  statedMonthlyIncome: number;
  projectedMonthlyIncome: number;
  ytdMonthlyIncome: number;
  verifiedMonthlyIncome: number;
  variancePercentage: number;
  toleranceExceeded: boolean;
  verificationStatus: 'VERIFIED' | 'VARIANCE_EXCEEDED' | string;
  dispositionAction: 'CLEARED' | 'ROUTED_TO_MANUAL_REVIEW' | string;
  verifiedAt?: string | null; // ISO-8601 Instant
}

/** Maps directly to com.autolos.contracts.dto.VehicleDto */
export interface VehicleDto {
  vin: string;
  make: string;
  model: string;
  year: number;
  trim?: string | null;
  mileage: number;
  condition: VehicleCondition;
  purchasePrice: number;
}

/** Maps directly to com.autolos.application.domain.UnderwritingSnapshot */
export interface UnderwritingSnapshot {
  decisionStatus: string;
  creditTier?: string | null;
  creditScore?: number | null;
  primaryCreditScore?: number | null;
  coApplicantCreditScore?: number | null;
  approvedAmount?: number | null;
  buyRate?: number | null;
  contractApr?: number | null;
  ltvRatio?: number | null;
  dtiRatio?: number | null;
  ptiRatio?: number | null;
  requiredStipulations: string[];
  adverseActionReasons: string[];
  counterOffer?: CounterOfferDetails | null;
  dealerReserve?: DealerReserveDetails | null;
  complianceCheckResult?: ComplianceCheckResult | null;
  decidedAt?: string | null; // ISO-8601 Instant
  evaluatedScenarioId?: string | null;
  coApplicantCreditScores: Record<string, number>;
  coApplicantCreditScoreDetails: CoApplicantCreditScore[];
  decisionSource?: string | null;
  decidedByUserId?: string | null;
  approvedTermMonths?: number | null;
  approvedMonthlyPayment?: number | null;
  householdExposureAtDecision?: number | null;
  kycVerificationStatus?: string | null;
  policyOverrides: PolicyOverrideRecord[];
}

/** Maps directly to com.autolos.application.models.ApplicationResponse */
export interface ApplicationResponse {
  applicationId: string;
  dealerId: string;
  customerId: string;
  status: ApplicationStatus;
  primaryApplicant: ApplicantDto;
  coApplicant?: ApplicantDto | null;
  vehicle: VehicleDto;
  dealStructure: DealStructureDto;
  snapshot?: UnderwritingSnapshot | null;
  stipulations: StipulationItem[];
  counterOffer?: CounterOfferDetails | null;
  adverseActionNoticeId?: string | null;
  adverseActionGeneratedAt?: string | null;
  contractId?: string | null;
  contractDocumentId?: string | null;
  primarySignatureRecord?: SignatureRecord | null;
  coApplicantSignatureRecord?: SignatureRecord | null;
  rateLockExpiresAt?: string | null;
  applicationExpiresAt?: string | null;
  underwriterOverrides: PolicyOverrideRecord[];
  incomeVerificationResult?: IncomeVerificationResult | null;
  loanId?: string | null;
  fundedAt?: string | null;
  createdAt?: string | null;
  fraudHoldActive: boolean;
  fraudCaseId?: string | null;
  fraudScore?: number | null;
  fraudStatus?: string | null;
}

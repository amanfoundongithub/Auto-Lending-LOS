
// Dealer status enum mapper
export type DealerStatus = 'ACTIVE' | 'PROBATION' | 'SUSPENDED' | 'TERMINATED';

// Dealer tier enum mapper
export type DealerTier = 'PLATINUM' | 'GOLD' | 'STANDARD' | 'RESTRICTED';

// Settlement account type
export type SettlementAccountType = 'COMMERCIAL_CHECKING' | 'CURRENT_ACCOUNT';

// Rooftop branch
export interface RooftopBranch {
  rooftopId: string;
  name: string;
  streetAddress: string;
  city: string;
  state: string;
  postalCode: string;
  phone: string;
  generalManagerName: string;
  active: boolean;
  onboardedAt: string;
}

// Settlement bank account
export interface SettlementBankAccount {
  beneficiaryLegalName: string;
  bankName: string;
  accountType: string;
  accountNumberMasked: string;
  accountVaultToken?: string;
  routingOrIfscCode: string;
  holdbackReservePercent: number;
  pennyDropVerified: boolean;
  verifiedAt?: string | null;
}

// Risk telemetry
export interface DealerRiskTelemetry {
  activeFundedLoansCount: number;
  totalActiveFundedVolume: number;
  openTitleDefectCount: number;
  firstPaymentDefaultCount: number;
  epoClawbackBalance: number;
  lastTitleBreachAt?: string | null;
  lastRiskReviewAt?: string | null;
  processedTitleSlaEventIds: string[];
  processedClawbackEventIds: string[];
}

// Program terms
export interface DealerProgramTerms {
  maxMarkupBpsStandard: number;
  maxMarkupBpsExtendedTerm: number;
  reserveSplitPercent: number;
  maxAdvanceLtvPercentNew: number;
  maxAdvanceLtvPercentUsed: number;
  maxBackEndAncillaryPercent: number;
  flatOriginationFee: number;
  epoClawbackWindowDays: number;
  titlePerfectionSlaDays: number;
  effectiveFrom: string;
  effectiveUntil?: string | null;
}

// Dealer document
export interface DealerDocument {
  id: string;
  version?: number;

  legalBusinessName: string;
  dbaName?: string;

  taxId: string;
  licenseNumber: string;
  licenseExpiryDate: string;

  status: DealerStatus;
  dealerTier: DealerTier;

  rooftops: RooftopBranch[];
  programTerms?: DealerProgramTerms;
  settlementAccount?: SettlementBankAccount;
  riskTelemetry?: DealerRiskTelemetry;

  createdAt?: string;
  updatedAt?: string;
}

// --------- DEALER ONBOARDING -----------------
export const DEALER_VALIDATION = {
  TAX_ID: /^[A-Z0-9-]{8,20}$/,
  STATE_CODE: /^[A-Z]{2}$/,
  ROOFTOP_ID: /^RT-[A-Z0-9]{2,8}$/,
  POSTAL_CODE: /^[A-Z0-9 -]{5,10}$/,
  PHONE: /^\+?[0-9]{10,15}$/,
  ACCOUNT_NUMBER: /^[0-9]{8,20}$/,
  ROUTING_OR_IFSC: /^([A-Z]{4}0[A-Z0-9]{6}|[0-9]{9})$/,
} as const;

export interface AddRooftopRequest {
  rooftopId: string;
  name: string;
  streetAddress: string;
  city: string;
  state: string;
  postalCode: string;
  phone: string;
  generalManagerName: string;
}

export interface SettlementAccountSetupRequest {
  beneficiaryLegalName: string;
  bankName: string;
  accountType: SettlementAccountType;
  rawAccountNumber: string;
  routingOrIfscCode: string;
}

export interface OnboardDealerRequest {
  legalBusinessName: string;
  dbaName: string;
  taxId: string;
  dealerLicenseNumber: string;
  licenseExpiryDate: string;
  stateCode: string;
  dealerTier?: DealerTier;
  initialRooftop: AddRooftopRequest;
  settlementAccount: SettlementAccountSetupRequest;
  customProgramTerms?: Partial<DealerProgramTerms>;
}

export interface UpdateGovernanceRequest {
  newStatus?: DealerStatus | null;
  newTier?: DealerTier | null;
  resetTermsToTierDefaults: boolean;
  auditReason: string;
}

export interface DealerReserveCalculationRequest {
  applicationId: string;
  amountFinanced: number;
  termMonths: number;
  baseTierBuyRate: number;
  requestedMarkupBps: number;
  discretionaryRateDiscountBps: number;
}

export interface DealerOriginationProfileDto {
  dealerId: string;
  rooftopId: string;
  legalBusinessName: string;
  dealerTier: DealerTier;
  maxMarkupBpsStandard: number;
  maxMarkupBpsExtendedTerm: number;
  reserveSplitPercent: number;
  maxAdvanceLtvPercentNew: number;
  maxAdvanceLtvPercentUsed: number;
  maxBackEndAncillaryPercent: number;
  flatOriginationFee: number;
  epoClawbackWindowDays: number;
  titlePerfectionSlaDays: number;
  licenseExpiryDate: string;
}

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

export interface DealerResponse {
  dealerId: string;
  legalBusinessName: string;
  status: DealerStatus;
  tier: DealerTier;
  programTerms?: DealerProgramTerms;
  updatedAt?: string;
}

export interface DealerSettlementInstructionsDto {
  dealerId: string;
  beneficiaryLegalName: string;
  bankName: string;
  accountVaultToken: string;
  routingOrIfscCode: string;
  holdbackReservePercent: number;
  epoClawbackBalance: number;
}

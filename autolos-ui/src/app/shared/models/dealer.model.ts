
// Dealer status enum mapper
export type DealerStatus = 'ACTIVE' | 'PROBATION' | 'SUSPENDED' | 'TERMINATED';

// Dealer tier enum mapper
export type DealerTier = 'PLATINUM' | 'GOLD' | 'STANDARD' | 'RESTRICTED';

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

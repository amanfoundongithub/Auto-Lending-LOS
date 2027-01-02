export type FraudRiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type FraudRecommendedAction =
  | 'PROCEED'
  | 'HOLD_FOR_INVESTIGATION'
  | 'AUTO_DECLINE';

export type FraudDisposition =
  | 'CLEAR'
  | 'INVESTIGATING'
  | 'CONFIRMED_FRAUD'
  | 'FALSE_POSITIVE';

export interface FraudSignalDto {
  ruleCode: string;
  category: string;
  scoreContribution: number;
  description: string;
}

export interface FraudCaseDocument {
  caseId: string;
  applicationId: string;
  dealerId: string;
  fraudScore: number;
  status: FraudDisposition;
  signals: FraudSignalDto[];
  resolvedByUserId?: string | null;
  analystNotes?: string | null;
  entityBlacklisted: boolean;
  resolvedAt?: string | null;
  createdAt?: string | null;
  updatedAt?: string | null;
}

export interface FraudAssessmentResponse {
  assessmentId: string;
  applicationId: string;
  fraudScore: number;
  riskLevel: FraudRiskLevel;
  recommendedAction: FraudRecommendedAction;
  disposition: FraudDisposition;
  fundingBlocked: boolean;
  triggeredSignals: FraudSignalDto[];
  caseId?: string | null;
  evaluatedAt: string;
}

export interface CoApplicantFraudInput {
  customerId: string;
  taxId: string;
  email?: string;
  phone?: string;
  postalCode?: string;
  statedMonthlyIncome?: number;
  verifiedMonthlyIncome?: number;
  creditScore?: number;
}

export interface FraudEvaluateRequest {
  applicationId: string;
  dealerId: string;
  rooftopId?: string;
  primaryCustomerId: string;
  primaryTaxId: string;
  primaryEmail?: string;
  primaryPhone?: string;
  primaryPostalCode?: string;
  coApplicants?: CoApplicantFraudInput[];
  vin: string;
  submittedBookValue?: number;
  factoryBaseBookValue?: number;
  requestedLoanAmount?: number;
  statedMonthlyIncome?: number;
  verifiedMonthlyIncome?: number;
  creditScore?: number;
}

export interface ResolveFraudCaseRequest {
  resolution: FraudDisposition;
  analystNotes: string;
  blacklistEntity: boolean;
}

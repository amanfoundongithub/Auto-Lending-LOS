export interface CreditBureauPullRequest {
  applicantTaxId: string;
  firstName: string;
  lastName: string;
  dateOfBirth: string;
}

export interface TradelineItem {
  creditorName: string;
  accountType: string;
  balance: number;
  monthlyPayment: number;
  pastDueMonthsCount: number;
}

export interface CreditBureauReportResponse {
  reportId: string;
  applicantTaxId: string;
  creditScore: number;
  creditTier: string;
  totalMonthlyDebtObligations: number;
  openAutoLoansCount: number;
  hasBankruptcy: boolean;
  tradelines: TradelineItem[];
  derogatoryRemarks: string[];
}

export interface Address {
  addressLine1: string;
  addressLine2?: string;
  city: string;
  state: string;
  country: string;
  postalCode: string;
}

export interface AddressHistoryEntry {
  address: Address;
  validFrom?: string;
  movedOutAt?: string;
}

export type CustomerStatus =
  | 'ACTIVE'
  | 'INACTIVE'
  | 'MERGED'
  | 'FLAGGED_SANCTIONS';

export type LegacyRelationshipType =
  | 'MOTHER'
  | 'FATHER'
  | 'DAUGHTER'
  | 'SON'
  | 'SPOUSE'
  | 'OTHER';

export type CustomerRelationshipType =
  | 'SPOUSE'
  | 'PARENT'
  | 'CHILD'
  | 'CO_APPLICANT'
  | 'CO_SIGNER'
  | 'HOUSEHOLD_MEMBER'
  | 'GUARANTOR'
  | 'OTHER';

export interface Relationship {
  relatedToCustomerId: string;
  relationshipType: CustomerRelationshipType;
  applicationId?: string;
  active: boolean;
  linkedAt?: string;
}

export interface IdentityVerificationDetails {
  verifiedBy: string;
  verifiedTimestamp?: string;
  verificationType: string;
  verificationResult: boolean;
  storageKey: string;
  expiresAt?: string;
}

export interface Customer {
  id: string;
  version?: number;
  taxIdentifier?: string;
  firstName: string;
  lastName: string;
  normalizedLastName?: string;
  mergedIntoCustomerId?: string;
  mergedAt?: string;
  mergeAuditReason?: string;
  applicationIds: string[];
  activeLoanIds: string[];
  totalActiveExposure: number;
  processedExposureEventIds?: string[];
  exposureUpdatedAt?: string;
  identityVerificationStatus: string;
  ofacSanctionsStatus: string;
  email: string[];
  phoneNumber: string[];
  dateOfBirth?: string;
  address: Address[];
  previousAddresses: AddressHistoryEntry[];
  relationships: Relationship[];
  status: CustomerStatus;
  isIdentityVerified: boolean;
  verificationDetails: IdentityVerificationDetails[];
  createdAt?: string;
  updatedAt?: string;
}

export interface CustomerRequest {
  firstName: string;
  lastName: string;
  email: string;
  phoneNumber: string;
  dateOfBirth?: string; // ISO YYYY-MM-DD
  taxIdentifier?: string;
  address?: Address | null;
}

export interface CustomerExposureResponse {
  customerId: string;
  customerStatus: string;
  kycOverallStatus: string;
  ofacSanctionsStatus: string;
  anyLinkedMemberSanctioned: boolean;
  directActiveLoanCount: number;
  directActiveExposure: number;
  linkedActiveLoanCount: number;
  linkedHouseholdExposure: number;
  totalHouseholdExposure: number;
}

export interface LinkEntry {
  coCustomerId: string;
  relationshipType: CustomerRelationshipType;
}

export interface LinkRelationshipsRequest {
  primaryCustomerId: string;
  applicationId: string;
  coApplicants: LinkEntry[];
}

export interface MergeCustomersRequest {
  survivingCustomerId: string;
  duplicateCustomerId: string;
  auditReason: string;
}

export interface VerificationRequest {
  verifiedBy: string;
  verifyCustomerId: string;
  verificationType: string;
}

export interface ApplicantDto {
  customerId?: string | null;
  firstName: string;
  lastName: string;
  dateOfBirth: string; // ISO YYYY-MM-DD
  taxId: string;
  email: string;
  phoneNumber: string;
  monthlyGrossIncome: number;
  monthlyHousingExpense: number;
  employerName?: string;
  employmentDurationMonths?: number;
  applicationId?: string | null;
}

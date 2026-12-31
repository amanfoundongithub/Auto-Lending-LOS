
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

export interface VehicleValuationRequest {
  vin: string;
  make: string;
  model: string;
  year: number;
  mileage: number;
  condition: string;
  purchasePrice: number;
  loanTermMonths: number;
}

export interface VehicleValuationResponse {
  vin: string;
  wholesaleValue: number;
  retailValue: number;
  suggestedLtvLimit: number;
  eligibleForFinancing: boolean;
  knockoutReasons: string[];
}

export const COLLATERAL_VALIDATION = {
  VIN_MIN_LENGTH: 11,
  VIN_MAX_LENGTH: 17,
  MIN_YEAR: 1980,
  MIN_PURCHASE_PRICE: 0.01,
  MIN_TERM_MONTHS: 12,
  MAX_TERM_MONTHS: 84,
} as const;

export const VEHICLE_CONDITIONS = [
  'NEW',
  'EXTRA_CLEAN',
  'CLEAN',
  'AVERAGE',
  'ROUGH',
  'SALVAGE',
  'FLOOD',
  'LEMON'
] as const;

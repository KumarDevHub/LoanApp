/**
 * Loan-related DTOs and types
 */

export interface ProductDTO {
  id: number | string;
  name: string;
  price: number;
  description?: string;
  quantity: number;
}

export interface LoanTermsDTO {
  id: string;
  tierId: string;
  interestRate: number;
  term: number;
  minAmount: number;
  maxAmount: number;
  fees: number;
}

/** Matches the BFF's LoanApplicationDTO (snake-case Java fields serialised as camelCase JSON) */
export interface LoanApplicationDTO {
  applicationId?: string;
  userId?: string;
  status: "PENDING" | "SUBMITTED" | "APPROVED" | "REJECTED" | string;
  requestedAmount: number;
  tierType: "BASIC" | "STANDARD" | "PREMIUM" | string;
  purpose?: string;
  metadata?: Record<string, unknown>;
  createdAt?: string;
  updatedAt?: string;
}

/** Applicant personal and contact details stored in metadata */
export interface ApplicantInfo {
  fullName: string;
  email: string;
  phone: string;
  dateOfBirth: string;
  address: string;
  city: string;
  state: string;
  zipCode: string;
  employmentStatus: "EMPLOYED" | "SELF_EMPLOYED" | "UNEMPLOYED" | "RETIRED";
  annualIncome: number;
  purpose?: string;
}

/** Payload sent when the user submits a new application */
export interface NewLoanApplicationRequest {
  requestedAmount: number;
  tierType: "BASIC" | "STANDARD" | "PREMIUM";
  metadata?: ApplicantInfo & { [key: string]: unknown };
}

export interface UserDTO {
  id: string;
  name: string;
  email: string;
  role: "admin" | "loan_officer" | "customer";
  createdAt: string;
}

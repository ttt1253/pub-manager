export type UserRole = "USER" | "ADMIN";
export type UserStatus = "ACTIVE" | "INACTIVE" | "LOCKED";
export type BillingStatus = "BILLED" | "PAID";
export type PaymentStatus = "COMPLETED";

export interface ApiEnvelope<T> {
  success: boolean;
  data: T;
  message: string | null;
  code?: string;
}

export interface AuthUser {
  userId: number;
  loginId: string;
  name: string;
  role: UserRole;
}

export interface UserSummary {
  userId: number;
  loginId: string;
  name: string;
  role: UserRole;
  status: UserStatus;
  createdAt: string;
}

export interface UsageRecord {
  usageId: number;
  userId: number;
  yearMonth: string;
  usageAmount: string;
}

export interface BillingRecord {
  billingId: number;
  userId: number;
  policyId: number;
  yearMonth: string;
  totalAmount: string;
  status: BillingStatus;
  billedAt: string;
}

export interface PaymentRecord {
  paymentId: number;
  billingId: number;
  userId: number;
  paidAmount: string;
  paidAt: string;
  paymentStatus: PaymentStatus;
  paymentMethod: string;
}

export interface PolicyRecord {
  policyId: number;
  policyName: string;
  baseRate: string;
  unitRate: string;
  effectiveDate: string;
  active: boolean;
}

export interface BatchExecutionRecord {
  jobExecutionId: number;
  jobName: string;
  status: string;
  yearMonth: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

export interface Me {
  username: string;
  roles: string[];
}

export interface Category {
  id: number;
  name: string;
}

export interface CostCenter {
  id: number;
  name: string;
}

export interface Decision {
  id: number;
  approverId: number;
  approverUsername: string;
  decision: 'APPROVE' | 'REJECT';
  comment: string | null;
  createdAt: string;
}

export interface InvestmentApplication {
  id: number;
  referenceNumber: string;
  title: string;
  description: string;
  amount: number;
  currency: string;
  categoryId: number;
  categoryName: string;
  costCenterId: number;
  costCenterName: string;
  requesterId: number;
  requesterUsername: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  requiredApprovals: number;
  receivedApprovals: number;
  userHasDecided: boolean;
  createdAt: string;
  updatedAt: string;
  finalizedAt: string | null;
  decisions: Decision[];
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface CreateApplicationInput {
  title: string;
  description: string;
  amount: number;
  currency: string;
  categoryId: number;
  costCenterId: number;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
}

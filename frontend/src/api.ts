import type {
  Category,
  CostCenter,
  CreateApplicationInput,
  InvestmentApplication,
  LoginResponse,
  Me,
  Page,
} from './types';

let token: string | null = null;

export function clearToken(): void {
  token = null;
}

let onUnauthorized: (() => void) | null = null;

export function setOnUnauthorized(handler: () => void): void {
  onUnauthorized = handler;
}

export function isAuthenticated(): boolean {
  return token !== null;
}

export class ApiError extends Error {
  constructor(public readonly status: number, message: string) {
    super(message);
  }
}

function authHeaders(): Record<string, string> {
  if (!token) {
    return {};
  }
  return { Authorization: `Bearer ${token}` };
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const response = await fetch(path, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...authHeaders(),
    },
  });

  if (response.status === 401 && token) {
    // Access token expired or invalid: drop it so the user re-authenticates.
    clearToken();
    onUnauthorized?.();
  }

  if (!response.ok) {
    let detail = response.statusText;
    try {
      const body = await response.json();
      detail = body.detail ?? body.title ?? detail;
    } catch {
      // keep the status text
    }
    throw new ApiError(response.status, detail);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

function query(params: Record<string, string | number | undefined>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== '') {
      search.set(key, String(value));
    }
  }
  const qs = search.toString();
  return qs ? `?${qs}` : '';
}

export const api = {
  login: async (username: string, password: string): Promise<void> => {
    const response = await request<LoginResponse>('/api/v1/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
    token = response.accessToken;
  },
  me: () => request<Me>('/api/v1/me'),
  categories: () => request<Category[]>('/api/v1/categories'),
  costCenters: (categoryId: number) =>
    request<CostCenter[]>(`/api/v1/categories/${categoryId}/cost-centers`),
  listApplications: (params: { status?: string; page?: number; size?: number }) =>
    request<Page<InvestmentApplication>>(`/api/v1/applications${query(params)}`),
  getApplication: (id: number) =>
    request<InvestmentApplication>(`/api/v1/applications/${id}`),
  createApplication: (body: CreateApplicationInput) =>
    request<InvestmentApplication>('/api/v1/applications', {
      method: 'POST',
      body: JSON.stringify(body),
    }),
  decide: (id: number, decision: 'APPROVE' | 'REJECT', comment?: string) =>
    request<InvestmentApplication>(`/api/v1/applications/${id}/decisions`, {
      method: 'POST',
      body: JSON.stringify({ decision, comment: comment ?? null }),
    }),
};

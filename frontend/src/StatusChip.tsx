import type { InvestmentApplication } from './types';

const LABELS: Record<InvestmentApplication['status'], string> = {
  PENDING: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
};

export default function StatusChip({ status }: { status: InvestmentApplication['status'] }) {
  return <span className={`status-chip status-${status.toLowerCase()}`}>{LABELS[status]}</span>;
}

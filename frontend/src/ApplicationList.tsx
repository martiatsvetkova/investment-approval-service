import { useEffect, useState } from 'react';
import { api } from './api';
import type { InvestmentApplication, Page } from './types';

export default function ApplicationList({ onOpen }: { onOpen: (id: number) => void }) {
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<Page<InvestmentApplication> | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    setError('');
    api
      .listApplications({ status: status || undefined, page, size: 10 })
      .then(setData)
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load'))
      .finally(() => setLoading(false));
  }, [status, page]);

  return (
    <div>
      <h2>Applications</h2>
      <label>
        Status{' '}
        <select
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All</option>
          <option value="PENDING">Pending</option>
          <option value="APPROVED">Approved</option>
          <option value="REJECTED">Rejected</option>
        </select>
      </label>

      {error && <p className="error">{error}</p>}

      {loading ? (
        <p>Loading…</p>
      ) : !data || data.items.length === 0 ? (
        <p>No applications.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Title</th>
              <th>Amount</th>
              <th>Status</th>
              <th>Progress</th>
              <th>Requester</th>
            </tr>
          </thead>
          <tbody>
            {data.items.map((application) => (
              <tr key={application.id} onClick={() => onOpen(application.id)} style={{ cursor: 'pointer' }}>
                <td>{application.title}</td>
                <td>
                  {application.amount} {application.currency}
                </td>
                <td>{application.status}</td>
                <td>
                  {application.receivedApprovals}/{application.requiredApprovals}
                </td>
                <td>{application.requesterUsername}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {!loading && data && data.totalPages > 0 && (
        <p>
          <button disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </button>
          Page {data.page + 1} of {data.totalPages}
          <button disabled={page >= data.totalPages - 1} onClick={() => setPage(page + 1)}>
            Next
          </button>
        </p>
      )}
    </div>
  );
}

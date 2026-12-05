import { useEffect, useState } from 'react';
import { api } from './api';
import type { InvestmentApplication, Me } from './types';

export default function ApplicationDetail({
  id,
  me,
  onBack,
}: {
  id: number;
  me: Me;
  onBack: () => void;
}) {
  const [app, setApp] = useState<InvestmentApplication | null>(null);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    setApp(null);
    setError('');
    api
      .getApplication(id)
      .then(setApp)
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load'));
  }, [id]);

  async function decide(decision: 'APPROVE' | 'REJECT') {
    setError('');
    setSubmitting(true);
    try {
      setApp(await api.decide(id, decision, comment || undefined));
      setComment('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Decision failed');
    } finally {
      setSubmitting(false);
    }
  }

  if (!app) {
    if (error) {
      return <p className="error">{error}</p>;
    }
    return <p>Loading…</p>;
  }

  const alreadyVoted = app.decisions.some((decision) => decision.approverUsername === me.username);
  const canDecide =
    me.roles.includes('APPROVER') &&
    app.status === 'PENDING' &&
    app.requesterUsername !== me.username &&
    !alreadyVoted;

  return (
    <div>
      {error && <p className="error">{error}</p>}
      <button onClick={onBack}>Back</button>
      <h2>{app.title}</h2>
      <p>{app.description}</p>
      <p>
        Amount: {app.amount} {app.currency}
      </p>
      <p>
        Category: {app.categoryName} · Cost center: {app.costCenterName}
      </p>
      <p>Requester: {app.requesterUsername}</p>
      <p>
        Status: {app.status} ({app.receivedApprovals}/{app.requiredApprovals} approvals)
      </p>
      {app.finalizedAt && <p>Finalized at: {new Date(app.finalizedAt).toLocaleString()}</p>}

      {canDecide && (
        <div>
          <textarea
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="Comment (optional)"
            maxLength={2000}
          />
          <button disabled={submitting} onClick={() => decide('APPROVE')}>
            Approve
          </button>
          <button disabled={submitting} onClick={() => decide('REJECT')}>
            Reject
          </button>
        </div>
      )}
      {alreadyVoted && app.status === 'PENDING' && (
        <p>You have already recorded your decision on this application.</p>
      )}

      <h3>Decision history</h3>
      {app.decisions.length === 0 ? (
        <p>No decisions yet.</p>
      ) : (
        <ul>
          {app.decisions.map((decision) => (
            <li key={decision.id}>
              {decision.approverUsername}: {decision.decision}
              {decision.comment ? ` — ${decision.comment}` : ''} (
              {new Date(decision.createdAt).toLocaleString()})
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

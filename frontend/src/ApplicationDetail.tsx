import { useEffect, useState } from 'react';
import { api } from './api';
import { formatDateTime, formatMoney } from './format';
import StatusChip from './StatusChip';
import ApprovalProgress from './ApprovalProgress';
import type { InvestmentApplication, Me } from './types';

type DecisionKind = 'APPROVE' | 'REJECT';

export default function ApplicationDetail({
  id,
  me,
  onClose,
  onDecided,
}: {
  id: number;
  me: Me;
  onClose: () => void;
  onDecided: () => void;
}) {
  const [app, setApp] = useState<InvestmentApplication | null>(null);
  const [error, setError] = useState('');
  const [pendingDecision, setPendingDecision] = useState<DecisionKind | null>(null);
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [decisionError, setDecisionError] = useState('');

  useEffect(() => {
    setApp(null);
    setError('');
    setPendingDecision(null);
    setComment('');
    setDecisionError('');
    let cancelled = false;
    api
      .getApplication(id)
      .then((loaded) => {
        if (!cancelled) {
          setApp(loaded);
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Failed to load');
        }
      });
    return () => {
      cancelled = true;
    };
  }, [id]);

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if (event.key !== 'Escape' || submitting) {
        return;
      }
      if (pendingDecision) {
        setPendingDecision(null);
        setDecisionError('');
        return;
      }
      onClose();
    }
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [onClose, pendingDecision, submitting]);

  async function confirmDecision() {
    if (!pendingDecision) {
      return;
    }
    setDecisionError('');
    setSubmitting(true);
    try {
      const trimmed = comment.trim();
      const updated = await api.decide(id, pendingDecision, trimmed || undefined);
      setApp(updated);
      setPendingDecision(null);
      setComment('');
      onDecided();
    } catch (err) {
      setDecisionError(err instanceof Error ? err.message : 'Decision failed');
    } finally {
      setSubmitting(false);
    }
  }

  const alreadyVoted = app?.decisions.some((decision) => decision.approverUsername === me.username) ?? false;
  const canDecide =
    !!app &&
    me.roles.includes('APPROVER') &&
    app.status === 'PENDING' &&
    app.requesterUsername !== me.username &&
    !alreadyVoted;

  return (
    <div className="drawer-root">
      <button className="drawer-backdrop" aria-label="Close details" onClick={onClose} />
      <aside className="drawer-panel" role="dialog" aria-modal="true" aria-labelledby="application-title">
        <div className="drawer-toolbar">
          <button className="btn btn-secondary btn-sm" onClick={onClose}>
            Close
          </button>
        </div>

        {!app ? (
          error ? <p className="error">{error}</p> : <p className="muted">Loading…</p>
        ) : (
          <>
            <div className="drawer-body">
              <h2 id="application-title">{app.title}</h2>
              <p>
                <StatusChip status={app.status} />
              </p>
              <p className="drawer-amount">{formatMoney(app.amount, app.currency)}</p>
              <div className="quick-grid">
                <div>
                  <div className="quick-label">Reference</div>
                  <div className="reference-value">{app.referenceNumber}</div>
                </div>
                <div>
                  <div className="quick-label">Submitted by</div>
                  <div>{app.requesterUsername}</div>
                </div>
                <div>
                  <div className="quick-label">Submitted on</div>
                  <div>{formatDateTime(app.createdAt)}</div>
                </div>
                <div className="quick-description">
                  <div className="quick-label">Description</div>
                  <p>{app.description}</p>
                </div>
              </div>
              <p className="muted">
                Category: {app.categoryName} · Cost center: {app.costCenterName}
              </p>
              <h3>Approval progress</h3>
              <ApprovalProgress received={app.receivedApprovals} required={app.requiredApprovals} />
              {app.finalizedAt && <p className="muted">Finalized at: {formatDateTime(app.finalizedAt)}</p>}

              {alreadyVoted && app.status === 'PENDING' && (
                <p className="muted">You have already recorded your decision on this application.</p>
              )}

              <h3>Decision history</h3>
              {app.decisions.length === 0 ? (
                <p className="muted">No decisions yet.</p>
              ) : (
                <ul className="history-list">
                  {app.decisions.map((decision) => (
                    <li className="history-item" key={decision.id}>
                      <strong>{decision.approverUsername}</strong>:{' '}
                      <StatusChip status={decision.decision === 'APPROVE' ? 'APPROVED' : 'REJECTED'} />
                      <div className="muted" style={{ marginTop: 4 }}>
                        {formatDateTime(decision.createdAt)}
                        {decision.comment ? ` — ${decision.comment}` : ''}
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </div>

            {canDecide && (
              <div className="drawer-actions">
                <button
                  className="btn btn-danger-outline"
                  onClick={() => {
                    setDecisionError('');
                    setComment('');
                    setPendingDecision('REJECT');
                  }}
                >
                  Reject
                </button>
                <button
                  className="btn btn-approve"
                  onClick={() => {
                    setDecisionError('');
                    setComment('');
                    setPendingDecision('APPROVE');
                  }}
                >
                  Approve
                </button>
              </div>
            )}
          </>
        )}
      </aside>

      {pendingDecision && (
        <DecisionDialog
          decision={pendingDecision}
          comment={comment}
          submitting={submitting}
          error={decisionError}
          onComment={setComment}
          onCancel={() => {
            if (!submitting) {
              setPendingDecision(null);
              setDecisionError('');
            }
          }}
          onConfirm={confirmDecision}
        />
      )}
    </div>
  );
}

export function DecisionDialog({
  decision,
  comment,
  submitting,
  error,
  onComment,
  onCancel,
  onConfirm,
}: {
  decision: DecisionKind;
  comment: string;
  submitting: boolean;
  error: string;
  onComment: (value: string) => void;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const rejecting = decision === 'REJECT';
  useEffect(() => {
    document.getElementById('decision-comment')?.focus();
  }, []);
  return (
    <div className="modal-root" onClick={onCancel}>
      <div
        className="modal-card"
        role="dialog"
        aria-modal="true"
        aria-labelledby="decision-title"
        onClick={(event) => event.stopPropagation()}
      >
        <h2 id="decision-title">{rejecting ? 'Reject this application' : 'Approve this application'}</h2>
        <p className="muted">
          {rejecting
            ? 'A rejection finalizes the application. You can add an optional comment.'
            : 'This records your approval.'}
        </p>
        {error && <p className="error">{error}</p>}
        {rejecting && (
          <>
            <label className="field-label" htmlFor="decision-comment">
              Comment
            </label>
            <textarea
              id="decision-comment"
              className="textarea"
              value={comment}
              onChange={(event) => onComment(event.target.value)}
              maxLength={2000}
              rows={4}
            />
          </>
        )}
        <div className="decision-actions">
          <button className="btn btn-secondary" disabled={submitting} onClick={onCancel}>
            Cancel
          </button>
          <button
            className={rejecting ? 'btn btn-danger-outline' : 'btn btn-approve'}
            disabled={submitting}
            onClick={onConfirm}
          >
            {rejecting ? 'Reject' : 'Approve'}
          </button>
        </div>
      </div>
    </div>
  );
}

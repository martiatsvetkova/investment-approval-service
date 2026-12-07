import { Fragment, useEffect, useState } from 'react';
import { api } from './api';
import { formatDate, formatMoney } from './format';
import StatusChip from './StatusChip';
import ApprovalProgress from './ApprovalProgress';
import { DecisionDialog } from './ApplicationDetail';
import type { InvestmentApplication, Me, Page } from './types';

type DecisionKind = 'APPROVE' | 'REJECT';

export default function ApplicationList({
  me,
  onOpen,
  refreshKey,
  onDecided,
}: {
  me: Me;
  onOpen: (id: number) => void;
  refreshKey: number;
  onDecided: () => void;
}) {
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [expandedId, setExpandedId] = useState<number | null>(null);
  const [data, setData] = useState<Page<InvestmentApplication> | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [decidedIds, setDecidedIds] = useState<number[]>([]);
  const [pendingDecision, setPendingDecision] = useState<{ id: number; decision: DecisionKind } | null>(null);
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [decisionError, setDecisionError] = useState('');

  useEffect(() => {
    let cancelled = false;
    setLoading(true);
    setError('');
    api
      .listApplications({ status: status || undefined, page, size: 10 })
      .then((loaded) => {
        if (cancelled) return;
        // If the current page fell out of range (e.g. data shrank after a decision),
        // step back to the last existing page and keep showing the previous list
        // until that follow-up request resolves (no empty "Page 3 of 1" flash).
        if (loaded.totalPages > 0 && page >= loaded.totalPages) {
          setPage(loaded.totalPages - 1);
          return;
        }
        setData(loaded);
      })
      .catch((err) => {
        if (!cancelled) setError(err instanceof Error ? err.message : 'Failed to load');
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [status, page, refreshKey]);

  function canDecide(application: InvestmentApplication): boolean {
    return (
      me.roles.includes('APPROVER') &&
      application.status === 'PENDING' &&
      application.requesterUsername !== me.username &&
      !application.userHasDecided &&
      !decidedIds.includes(application.id)
    );
  }

  function openDecision(id: number, decision: DecisionKind) {
    setDecisionError('');
    setComment('');
    setPendingDecision({ id, decision });
  }

  async function confirmDecision() {
    if (!pendingDecision) {
      return;
    }
    setDecisionError('');
    setSubmitting(true);
    try {
      const trimmed = comment.trim();
      await api.decide(pendingDecision.id, pendingDecision.decision, trimmed || undefined);
      setDecidedIds((ids) => [...ids, pendingDecision.id]);
      setPendingDecision(null);
      setComment('');
      onDecided();
    } catch (err) {
      setDecisionError(err instanceof Error ? err.message : 'Decision failed');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="page">
      <div className="page-head">
        <h1>Investment applications</h1>
        <p className="muted">Manage and review investment requests.</p>
      </div>

      <div className="toolbar">
        <label className="field-label">
          Status
          <select
            className="select"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
              setExpandedId(null);
            }}
          >
            <option value="">All statuses</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </label>
      </div>

      {error && <p className="error">{error}</p>}

      {loading && !data ? (
        <p className="muted">Loading…</p>
      ) : data && data.items.length > 0 ? (
        <div className="card">
          <table className="table">
            <thead>
              <tr>
                <th>Application</th>
                <th>Category / Cost center</th>
                <th className="num">Amount</th>
                <th>Approvals</th>
                <th>Status</th>
                <th>Created</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {data.items.map((application) => {
                const expanded = expandedId === application.id;
                return (
                  <Fragment key={application.id}>
                    <tr
                      className={expanded ? 'is-expanded' : undefined}
                      onClick={() => setExpandedId(expanded ? null : application.id)}
                    >
                      <td className="cell-title">
                        <span className="muted" style={{ fontFamily: 'monospace' }}>
                          {application.referenceNumber}
                        </span>
                        <br />
                        {application.title}
                      </td>
                      <td className="muted">
                        {application.categoryName} / {application.costCenterName}
                      </td>
                      <td className="num money">{formatMoney(application.amount, application.currency)}</td>
                      <td>
                        <ApprovalProgress
                          received={application.receivedApprovals}
                          required={application.requiredApprovals}
                        />
                      </td>
                      <td>
                        <StatusChip status={application.status} />
                      </td>
                      <td className="muted">{formatDate(application.createdAt)}</td>
                      <td>
                        <button
                          className="icon-button"
                          aria-expanded={expanded}
                          aria-label={expanded ? 'Collapse application' : 'Expand application'}
                          onClick={(event) => {
                            event.stopPropagation();
                            setExpandedId(expanded ? null : application.id);
                          }}
                        >
                          <span className={expanded ? 'chevron open' : 'chevron'} />
                        </button>
                      </td>
                    </tr>
                    {expanded && (
                      <tr className="quick-view">
                        <td colSpan={7}>
                          <div className="quick-grid">
                            <div>
                              <div className="quick-label">Reference</div>
                              <div className="reference-value">{application.referenceNumber}</div>
                            </div>
                            <div>
                              <div className="quick-label">Submitted by</div>
                              <div>{application.requesterUsername}</div>
                            </div>
                            <div>
                              <div className="quick-label">Submitted on</div>
                              <div>{formatDate(application.createdAt)}</div>
                            </div>
                            <div className="quick-description">
                              <div className="quick-label">Description</div>
                              <p>{application.description}</p>
                            </div>
                          </div>
                          <div className="quick-actions">
                            <button
                              className="btn btn-secondary btn-sm"
                              onClick={() => onOpen(application.id)}
                            >
                              View details
                            </button>
                            {(application.userHasDecided || decidedIds.includes(application.id)) &&
                              application.status === 'PENDING' && (
                              <span className="muted">You have already recorded your decision.</span>
                            )}
                            {canDecide(application) && (
                              <div className="quick-decisions">
                                <button
                                  className="btn btn-danger-outline btn-sm"
                                  disabled={submitting}
                                  onClick={() => openDecision(application.id, 'REJECT')}
                                >
                                  Reject
                                </button>
                                <button
                                  className="btn btn-approve btn-sm"
                                  disabled={submitting}
                                  onClick={() => openDecision(application.id, 'APPROVE')}
                                >
                                  Approve
                                </button>
                              </div>
                            )}
                          </div>
                        </td>
                      </tr>
                    )}
                  </Fragment>
                );
              })}
            </tbody>
          </table>
        </div>
      ) : (
        !error && (
          <div className="empty-state">
            <p>No applications{status ? ' match this filter' : ' yet'}.</p>
          </div>
        )
      )}

      {data && data.totalPages > 0 && (
        <div className="pagination">
          <button
            className="btn btn-secondary"
            disabled={page === 0}
            onClick={() => {
              setExpandedId(null);
              setPage(page - 1);
            }}
          >
            Previous
          </button>
          <span className="muted">
            Page {data.page + 1} of {data.totalPages}
          </span>
          <button
            className="btn btn-secondary"
            disabled={page >= data.totalPages - 1}
            onClick={() => {
              setExpandedId(null);
              setPage(page + 1);
            }}
          >
            Next
          </button>
        </div>
      )}

      {pendingDecision && (
        <DecisionDialog
          decision={pendingDecision.decision}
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

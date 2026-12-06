import { FormEvent, useEffect, useState } from 'react';
import { api } from './api';
import type { Category, CostCenter } from './types';

function previewRequiredApprovals(amount: string): number | null {
  const match = /^(\d{1,12})(?:\.(\d{1,2}))?$/.exec(amount);
  if (!match) {
    return null;
  }
  const whole = Number(match[1]);
  const frac = (match[2] ?? '').padEnd(2, '0');
  const cents = whole * 100 + Number(frac);
  if (cents <= 0) {
    return null;
  }
  return Math.ceil(cents / 100000);
}

export default function ApplicationCreate({ onCreated }: { onCreated: (id: number) => void }) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [amount, setAmount] = useState('');
  const [categories, setCategories] = useState<Category[]>([]);
  const [costCenters, setCostCenters] = useState<CostCenter[]>([]);
  const [categoryId, setCategoryId] = useState<number | ''>('');
  const [costCenterId, setCostCenterId] = useState<number | ''>('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    api
      .categories()
      .then(setCategories)
      .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load'));
  }, []);

  useEffect(() => {
    setCostCenters([]);
    setCostCenterId('');
    if (categoryId !== '') {
      api
        .costCenters(categoryId)
        .then(setCostCenters)
        .catch((err) => setError(err instanceof Error ? err.message : 'Failed to load'));
    }
  }, [categoryId]);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      const created = await api.createApplication({
        title,
        description,
        amount: Number(amount),
        currency: 'EUR',
        categoryId: Number(categoryId),
        costCenterId: Number(costCenterId),
      });
      onCreated(created.id);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create');
      setSubmitting(false);
    }
  }

  const approvals = previewRequiredApprovals(amount);

  return (
    <div className="page">
      <h1>New application</h1>
      <p className="muted">Submit an investment application for approval.</p>

      <form className="form-card" onSubmit={handleSubmit}>
        {error && <p className="error">{error}</p>}

        <div className="form-field">
          <label className="field-label" htmlFor="title">
            Title
          </label>
          <input
            id="title"
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            maxLength={200}
            required
          />
        </div>

        <div className="form-field">
          <label className="field-label" htmlFor="description">
            Description
          </label>
          <textarea
            id="description"
            className="textarea"
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            maxLength={5000}
            required
          />
        </div>

        <div className="form-field">
          <label className="field-label" htmlFor="category">
            Category
          </label>
          <select
            id="category"
            className="select"
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value === '' ? '' : Number(e.target.value))}
            required
          >
            <option value="">Select…</option>
            {categories.map((category) => (
              <option key={category.id} value={category.id}>
                {category.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-field">
          <label className="field-label" htmlFor="costCenter">
            Cost center
          </label>
          <select
            id="costCenter"
            className="select"
            value={costCenterId}
            onChange={(e) => setCostCenterId(e.target.value === '' ? '' : Number(e.target.value))}
            disabled={categoryId === ''}
            required
          >
            <option value="">Select…</option>
            {costCenters.map((costCenter) => (
              <option key={costCenter.id} value={costCenter.id}>
                {costCenter.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-field">
          <label className="field-label" htmlFor="amount">
            Amount (EUR)
          </label>
          <input
            id="amount"
            className="input"
            type="number"
            step="0.01"
            min="0.01"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
            required
          />
          {approvals !== null && (
            <p className="approvals-hint">
              Required approvals: <strong>{approvals}</strong>
            </p>
          )}
        </div>

        <div className="form-actions">
          <button className="btn btn-primary" type="submit" disabled={submitting}>
            {submitting ? 'Submitting…' : 'Submit application'}
          </button>
        </div>
      </form>
    </div>
  );
}

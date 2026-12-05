import { FormEvent, useEffect, useState } from 'react';
import { api } from './api';
import type { Category, CostCenter } from './types';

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

  return (
    <form onSubmit={handleSubmit}>
      <h2>New application</h2>
      {error && <p className="error">{error}</p>}
      <input
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        placeholder="Title"
        maxLength={200}
        required
      />
      <textarea
        value={description}
        onChange={(e) => setDescription(e.target.value)}
        placeholder="Description"
        maxLength={5000}
        required
      />
      <input
        type="number"
        step="0.01"
        min="0.01"
        value={amount}
        onChange={(e) => setAmount(e.target.value)}
        placeholder="Amount (EUR)"
        required
      />
      <label>
        Category{' '}
        <select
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
      </label>
      <label>
        Cost center{' '}
        <select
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
      </label>
      <button type="submit" disabled={submitting}>
        {submitting ? 'Submitting…' : 'Submit'}
      </button>
    </form>
  );
}

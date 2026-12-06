import { FormEvent, useState } from 'react';
import { api, setCredentials } from './api';
import type { Me } from './types';

const DEMO_ACCOUNTS = [
  { username: 'alice', roles: 'REQUESTER' },
  { username: 'bob', roles: 'APPROVER' },
  { username: 'carol', roles: 'APPROVER' },
  { username: 'dave', roles: 'APPROVER' },
  { username: 'erin', roles: 'REQUESTER, APPROVER' },
  { username: 'frank', roles: 'REQUESTER' },
  { username: 'grace', roles: 'REQUESTER' },
];

export default function Login({ onLogin }: { onLogin: (me: Me) => void }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError('');
    setLoading(true);
    setCredentials(username, password);
    try {
      onLogin(await api.me());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
      setLoading(false);
    }
  }

  return (
    <div className="login-screen">
      <form className="login-card" onSubmit={handleSubmit}>
        <div className="brand login-brand">
          <span className="brand-mark" aria-hidden="true" />
          InvestFlow
        </div>
        <h2>Sign in</h2>
        {error && <p className="error">{error}</p>}
        <div className="form-field">
          <label className="field-label" htmlFor="username">
            Username
          </label>
          <input
            id="username"
            className="input"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            autoFocus
            required
          />
        </div>
        <div className="form-field">
          <label className="field-label" htmlFor="password">
            Password
          </label>
          <input
            id="password"
            className="input"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
        </div>
        <button className="btn btn-primary" type="submit" disabled={loading}>
          {loading ? 'Signing in…' : 'Sign in'}
        </button>

        <div className="demo-accounts">
          <h3>Demo accounts</h3>
          <p className="muted">For testing only — all passwords are “password”.</p>
          <table className="demo-table">
            <thead>
              <tr>
                <th>Username</th>
                <th>Password</th>
                <th>Roles</th>
              </tr>
            </thead>
            <tbody>
              {DEMO_ACCOUNTS.map((account) => (
                <tr key={account.username}>
                  <td>{account.username}</td>
                  <td>password</td>
                  <td>{account.roles}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </form>
    </div>
  );
}

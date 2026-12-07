import { useEffect, useState } from 'react';
import { api, clearToken, isAuthenticated, setOnUnauthorized } from './api';
import type { Me } from './types';
import Login from './Login';
import ApplicationList from './ApplicationList';
import ApplicationCreate from './ApplicationCreate';
import ApplicationDetail from './ApplicationDetail';

type View = 'list' | 'create';

export default function App() {
  const [me, setMe] = useState<Me | null>(null);
  const [view, setView] = useState<View>('list');
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    setOnUnauthorized(() => setMe(null));
  }, []);

  useEffect(() => {
    if (isAuthenticated()) {
      api
        .me()
        .then(setMe)
        .catch(() => {
          clearToken();
          setMe(null);
        });
    }
  }, []);

  if (!me) {
    return <Login onLogin={setMe} />;
  }

  const logout = () => {
    clearToken();
    setMe(null);
    setView('list');
    setSelectedId(null);
  };

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark" aria-hidden="true" />
          InvestFlow
        </div>
        <nav className="nav">
          <button
            className={view === 'list' ? 'nav-item active' : 'nav-item'}
            onClick={() => {
              setSelectedId(null);
              setView('list');
            }}
          >
            Applications
          </button>
          {me.roles.includes('REQUESTER') && (
            <button
              className={view === 'create' ? 'nav-item active' : 'nav-item'}
              onClick={() => {
                setSelectedId(null);
                setView('create');
              }}
            >
              New application
            </button>
          )}
        </nav>
        <div className="sidebar-user">
          <div className="sidebar-user-name">{me.username}</div>
          <div className="sidebar-user-roles">{me.roles.join(', ')}</div>
          <button className="sign-out" onClick={logout}>
            Sign out
          </button>
        </div>
      </aside>

      <main className="content">
        {view === 'list' && (
          <ApplicationList
            me={me}
            onOpen={setSelectedId}
            refreshKey={refreshKey}
            onDecided={() => setRefreshKey((key) => key + 1)}
          />
        )}
        {view === 'create' && (
          <ApplicationCreate
            onCreated={(id) => {
              setSelectedId(id);
              setView('list');
            }}
          />
        )}
        {view === 'list' && selectedId !== null && (
          <ApplicationDetail
            id={selectedId}
            me={me}
            onClose={() => setSelectedId(null)}
            onDecided={() => setRefreshKey((key) => key + 1)}
          />
        )}
      </main>
    </div>
  );
}

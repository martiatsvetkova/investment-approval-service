import { useEffect, useState } from 'react';
import { api, clearCredentials, isAuthenticated } from './api';
import type { Me } from './types';
import Login from './Login';
import ApplicationList from './ApplicationList';
import ApplicationCreate from './ApplicationCreate';
import ApplicationDetail from './ApplicationDetail';

type View = 'list' | 'create' | 'detail';

export default function App() {
  const [me, setMe] = useState<Me | null>(null);
  const [view, setView] = useState<View>('list');
  const [selectedId, setSelectedId] = useState<number | null>(null);

  useEffect(() => {
    if (isAuthenticated()) {
      api
        .me()
        .then(setMe)
        .catch(() => {
          clearCredentials();
          setMe(null);
        });
    }
  }, []);

  if (!me) {
    return <Login onLogin={setMe} />;
  }

  const logout = () => {
    clearCredentials();
    setMe(null);
    setView('list');
    setSelectedId(null);
  };

  return (
    <div>
      <header>
        <h1>Investment Approval</h1>
        <span>
          {me.username} ({me.roles.join(', ')})
        </span>{' '}
        <button onClick={logout}>Log out</button>
      </header>

      <nav>
        <button onClick={() => setView('list')}>Applications</button>
        {me.roles.includes('REQUESTER') && (
          <button onClick={() => setView('create')}>New application</button>
        )}
      </nav>

      {view === 'list' && (
        <ApplicationList
          onOpen={(id) => {
            setSelectedId(id);
            setView('detail');
          }}
        />
      )}
      {view === 'create' && (
        <ApplicationCreate
          onCreated={(id) => {
            setSelectedId(id);
            setView('detail');
          }}
        />
      )}
      {view === 'detail' && selectedId !== null && (
        <ApplicationDetail id={selectedId} me={me} onBack={() => setView('list')} />
      )}
    </div>
  );
}

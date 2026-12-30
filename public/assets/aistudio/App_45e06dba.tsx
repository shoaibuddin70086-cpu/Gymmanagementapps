import { useCallback, useEffect, useState } from 'react';
import { onAuthStateChanged } from 'firebase/auth';
import { CreditCard, Dumbbell, LayoutDashboard, LogOut, Menu, MessageCircle, ScanLine, Settings as SettingsIcon, Users } from 'lucide-react';
import { auth, logOut } from './lib/firebase.ts';
import { apiRequest, type AppUser, type GymSettings } from './lib/api.ts';
import Login from './components/Login.tsx';
import { Button, Modal, ToastProvider } from './components/ui.tsx';
import Dashboard from './screens/Dashboard.tsx';
import Members from './screens/Members.tsx';
import CheckIn from './screens/CheckIn.tsx';
import Payments from './screens/Payments.tsx';
import Plans from './screens/Plans.tsx';
import Messages from './screens/Messages.tsx';
import Settings from './screens/Settings.tsx';

const NAV = [
  { key: 'dashboard', label: 'Home', Icon: LayoutDashboard },
  { key: 'members', label: 'Members', Icon: Users },
  { key: 'checkin', label: 'Check-in', Icon: ScanLine },
  { key: 'payments', label: 'Payments', Icon: CreditCard },
  { key: 'plans', label: 'Plans', Icon: Dumbbell },
  { key: 'messages', label: 'WhatsApp', Icon: MessageCircle },
  { key: 'settings', label: 'Settings', Icon: SettingsIcon },
];

interface Session {
  user: AppUser;
  settings: GymSettings;
}

export default function App() {
  return (
    <ToastProvider>
      <Shell />
    </ToastProvider>
  );
}

function Shell() {
  const [signedIn, setSignedIn] = useState<boolean | null>(null);
  const [session, setSession] = useState<Session | null>(null);
  const [error, setError] = useState('');
  const [page, setPage] = useState(() => window.location.hash.slice(1) || 'dashboard');
  const [more, setMore] = useState(false);

  const loadSession = useCallback(() => {
    apiRequest<Session>('/api/me')
      .then((s) => { setSession(s); setError(''); })
      .catch((e: Error) => setError(e.message));
  }, []);

  useEffect(() => onAuthStateChanged(auth, (user) => {
    setSignedIn(Boolean(user));
    setSession(null);
    setError('');
    if (user) loadSession();
  }), [loadSession]);

  useEffect(() => {
    const onHash = () => setPage(window.location.hash.slice(1) || 'dashboard');
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, []);

  const go = (key: string) => {
    window.location.hash = key;
    setPage(key);
    setMore(false);
    window.scrollTo(0, 0);
  };

  if (signedIn === false) return <Login error="" />;
  if (!session) {
    return (
      <div className="grid min-h-dvh place-items-center p-6 text-center">
        {error ? (
          <div>
            <p className="mb-4 text-red-300">{error}</p>
            <div className="flex justify-center gap-2">
              <Button onClick={loadSession}>Try again</Button>
              <Button variant="ghost" onClick={() => logOut()}>Sign out</Button>
            </div>
          </div>
        ) : (
          <p className="text-ink-muted">Loading…</p>
        )}
      </div>
    );
  }

  const { user, settings } = session;
  const isOwner = user.role === 'owner';
  const items = NAV.filter((n) => isOwner || n.key !== 'settings');
  const current = items.some((n) => n.key === page) ? page : 'dashboard';

  const navButton = ({ key, label, Icon }: (typeof NAV)[number]) => (
    <button key={key} type="button" onClick={() => go(key)} aria-current={current === key ? 'page' : undefined}
      className={`flex cursor-pointer items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-semibold ${current === key ? 'bg-accent-soft text-green-300' : 'text-ink-muted hover:text-ink'}`}>
      <Icon size={18} /> {label}
    </button>
  );

  return (
    <div className="min-h-dvh lg:pl-60">
      <aside className="no-print fixed inset-y-0 left-0 hidden w-60 flex-col border-r border-line bg-surface p-4 lg:flex">
        <div className="mb-6 flex items-center gap-3">
          <img src={settings.logoUrl} alt="" className="size-10 rounded-xl object-cover" />
          <span className="font-display font-bold">{settings.gymName}</span>
        </div>
        <nav className="flex flex-1 flex-col gap-1">{items.map(navButton)}</nav>
        <p className="truncate text-xs text-ink-muted">{user.fullName} · {user.role}</p>
        <Button variant="ghost" className="mt-2" onClick={() => logOut()}><LogOut size={16} /> Sign out</Button>
      </aside>

      <div className="no-print flex items-center gap-3 border-b border-line px-4 py-3 lg:hidden">
        <img src={settings.logoUrl} alt="" className="size-8 rounded-lg object-cover" />
        <span className="font-display font-bold">{settings.gymName}</span>
      </div>

      <main className="mx-auto max-w-5xl p-4 pb-28 lg:p-8">
        {current === 'dashboard' && <Dashboard />}
        {current === 'members' && <Members isOwner={isOwner} />}
        {current === 'checkin' && <CheckIn />}
        {current === 'payments' && <Payments gym={settings} />}
        {current === 'plans' && <Plans isOwner={isOwner} />}
        {current === 'messages' && <Messages isOwner={isOwner} />}
        {current === 'settings' && <Settings user={user} onSaved={loadSession} />}
      </main>

      <nav className="no-print fixed inset-x-0 bottom-0 z-30 grid grid-cols-5 border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] lg:hidden">
        {[...items.slice(0, 4), { key: 'more', label: 'More', Icon: Menu }].map(({ key, label, Icon }) => (
          <button key={key} type="button" onClick={() => (key === 'more' ? setMore(true) : go(key))}
            className={`flex cursor-pointer flex-col items-center gap-1 py-2.5 text-[11px] font-semibold ${current === key ? 'text-accent' : 'text-ink-muted'}`}>
            <Icon size={20} /> {label}
          </button>
        ))}
      </nav>

      {more && (
        <Modal title="More" onClose={() => setMore(false)}>
          <div className="flex flex-col gap-1">{items.slice(4).map(navButton)}</div>
          <Button variant="ghost" className="mt-4 w-full" onClick={() => { setMore(false); logOut(); }}><LogOut size={16} /> Sign out</Button>
        </Modal>
      )}
    </div>
  );
}

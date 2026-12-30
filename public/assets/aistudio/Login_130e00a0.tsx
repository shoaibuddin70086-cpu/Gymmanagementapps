import { useEffect, useState } from 'react';
import { signInWithGoogle } from '../lib/firebase.ts';
import { Button, useAction } from './ui.tsx';

const HERO = '/src/assets/images/gym_login_hero_1798550537732.jpg';
export const DEFAULT_LOGO = '/src/assets/images/gym_logo_mark_1798550535618.jpg';

// Google blocks its sign-in inside app browsers (WhatsApp, Instagram, Facebook etc.).
const IN_APP_BROWSER = /FBAN|FBAV|Instagram|WhatsApp|Line\/|; wv\)/i.test(navigator.userAgent);

const SIGN_IN_ERRORS: Record<string, string> = {
  'auth/unauthorized-domain': 'This web address is not allowed yet. Add it in Firebase > Authentication > Settings > Authorized domains.',
  'auth/popup-blocked': 'Your browser blocked the sign-in window. Allow pop-ups for this site and try again.',
  'auth/popup-closed-by-user': 'The sign-in window was closed before finishing. Please try again.',
  'auth/network-request-failed': 'No internet connection. Check your network and try again.',
};

async function signIn() {
  try {
    await signInWithGoogle();
  } catch (err) {
    const code = (err as { code?: string }).code ?? '';
    throw new Error(SIGN_IN_ERRORS[code] ?? `Sign-in failed (${code || 'unknown error'}).`);
  }
}

export default function Login({ error }: { error: string }) {
  const { busy, run } = useAction();
  const [brand, setBrand] = useState({ gymName: 'Prime Fitness', city: 'Bengaluru', logoUrl: DEFAULT_LOGO });

  useEffect(() => {
    fetch('/api/public/brand').then((r) => (r.ok ? r.json() : null)).then((b) => b && setBrand(b)).catch(() => {});
  }, []);

  return (
    <main className="grid min-h-dvh lg:grid-cols-2">
      <div className="relative h-[42dvh] lg:h-auto">
        <img src={HERO} alt="Gym floor with barbells and racks" className="absolute inset-0 size-full object-cover" />
        <div className="absolute inset-0 bg-gradient-to-t from-canvas via-canvas/20 to-transparent lg:bg-gradient-to-l" />
      </div>
      <div className="flex items-start justify-center p-6 lg:items-center">
        <div className="w-full max-w-sm">
          <img src={brand.logoUrl} alt="" className="mb-5 size-16 rounded-2xl object-cover" />
          <h1 className="text-4xl font-bold leading-tight">{brand.gymName}</h1>
          <p className="mt-2 text-ink-muted">{brand.city} · Members, payments, attendance and WhatsApp reminders.</p>
          <Button className="mt-8 min-h-12 w-full" disabled={busy} onClick={() => run(signIn)}>
            Continue with Google
          </Button>
          {IN_APP_BROWSER && (
            <p className="mt-3 text-sm text-amber-300">Google sign-in does not work inside this app's browser. Open this link in Chrome or Safari.</p>
          )}
          {error && <p role="alert" className="mt-3 text-sm text-red-300">{error}</p>}
          <p className="mt-4 text-xs text-ink-subtle">For gym owner and staff only.</p>
        </div>
      </div>
    </main>
  );
}

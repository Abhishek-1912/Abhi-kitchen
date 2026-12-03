import type { Me } from '@abhikitchen/api-client';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { Input, Notice } from '../../components/ui';
import { errorMessage, logIn } from '../../lib/api';

/** Screen 1. Admin and kitchen staff sign in with email and password. */
export function LoginPage({ onSignedIn, notice }: { onSignedIn(me: Me): void; notice?: string }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const signIn = useMutation({ mutationFn: () => logIn(email.trim(), password), onSuccess: onSignedIn });
  return (
    <main className="centered">
      <form className="card signin" onSubmit={(e) => { e.preventDefault(); signIn.mutate(); }}>
        <p className="brand">Abhi Kitchen</p>
        <h1>Admin sign in</h1>
        {notice ? <Notice tone="stopped">{notice}</Notice> : null}
        <Input label="Email" type="email" autoComplete="username" required value={email} onChange={setEmail} />
        <Input label="Password" type="password" autoComplete="current-password" required value={password} onChange={setPassword} />
        {signIn.error ? <Notice tone="stopped">{errorMessage(signIn.error)}</Notice> : null}
        <button className="btn" disabled={signIn.isPending}>{signIn.isPending ? 'Signing in…' : 'Sign in'}</button>
      </form>
    </main>
  );
}

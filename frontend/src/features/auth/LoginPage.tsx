import { useState, type FormEvent } from 'react';
import { ShieldCheck, Sparkles, Lock, Mail } from 'lucide-react';
import { login } from '../../api/authApi';
import { setStoredToken } from '../../api/client';
import type { UserProfile } from '../../types/auth';

interface LoginPageProps {
  onAuthenticated: (user: UserProfile) => void;
}

export function LoginPage({ onAuthenticated }: LoginPageProps) {
  const [email, setEmail] = useState('admin@autoqa.local');
  const [password, setPassword] = useState('Admin@123!');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const response = await login({ email, password });
      setStoredToken(response.accessToken);
      onAuthenticated(response.user);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to sign in');
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-studio-bg px-4">
      <div className="w-full max-w-md rounded-2xl border border-studio-border bg-studio-panel p-8 shadow-2xl">
        <div className="flex items-center gap-3 mb-6">
          <div className="h-10 w-10 rounded-xl bg-indigo-500/20 border border-indigo-400/30 flex items-center justify-center text-indigo-400">
            <Sparkles className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-semibold tracking-tight text-white">AutoQA Studio</h1>
            <p className="text-xs text-slate-400">Enterprise AI QA Automation Platform</p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1.5" htmlFor="email">
              Work Email
            </label>
            <div className="relative">
              <Mail className="h-4 w-4 text-slate-500 absolute left-3 top-3" />
              <input
                id="email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full rounded-lg bg-slate-900/90 border border-slate-700 pl-9 pr-3 py-2.5 text-sm text-white focus:border-indigo-500 focus:outline-none"
                placeholder="admin@autoqa.local"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-300 mb-1.5" htmlFor="password">
              Password
            </label>
            <div className="relative">
              <Lock className="h-4 w-4 text-slate-500 absolute left-3 top-3" />
              <input
                id="password"
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="w-full rounded-lg bg-slate-900/90 border border-slate-700 pl-9 pr-3 py-2.5 text-sm text-white focus:border-indigo-500 focus:outline-none"
                placeholder="••••••••"
              />
            </div>
          </div>

          {error && (
            <div className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-3 py-2 text-xs text-rose-300">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={loading}
            className="w-full rounded-lg bg-indigo-600 hover:bg-indigo-500 disabled:opacity-60 py-2.5 text-sm font-medium text-white transition"
          >
            {loading ? 'Signing in...' : 'Sign in to Studio'}
          </button>
        </form>

        <div className="mt-6 flex items-center gap-2 rounded-lg bg-slate-900/60 border border-slate-800 px-3 py-2 text-xs text-slate-400">
          <ShieldCheck className="h-4 w-4 text-emerald-400 shrink-0" />
          <span>Multi-tenant JWT + AES-256-GCM Secret Vault enabled</span>
        </div>
      </div>
    </div>
  );
}

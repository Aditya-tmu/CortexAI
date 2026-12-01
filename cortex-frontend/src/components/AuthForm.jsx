import { useEffect, useState } from 'react'
import { api, extractErrorMessage } from '../api/client'

export default function AuthForm({ initialMode = 'login', onAuthenticated, onBack }) {
  const [mode, setMode] = useState(initialMode)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    setMode(initialMode)
    setError('')
  }, [initialMode])

  const isRegister = mode === 'register'

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setLoading(true)

    try {
      const endpoint = isRegister ? '/auth/register' : '/auth/login'
      const payload = isRegister
        ? { email: email.trim(), password, display_name: displayName.trim() || undefined }
        : { email: email.trim(), password }

      const { data } = await api.post(endpoint, payload)
      onAuthenticated(data)
    } catch (err) {
      setError(extractErrorMessage(err, isRegister ? 'Registration failed.' : 'Invalid email or password.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen bg-canvas text-ink flex flex-col items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-4xl">
        {onBack && (
          <div className="mb-4">
            <button
              type="button"
              onClick={onBack}
              className="btn-secondary rounded-lg px-3 py-1.5 text-xs font-semibold"
            >
              ← Back to Home
            </button>
          </div>
        )}

        <div className="grid grid-cols-1 md:grid-cols-12 rounded-2xl border border-line bg-surface shadow-sm overflow-hidden">
          <div className="md:col-span-5 bg-rail p-8 flex flex-col justify-between border-b md:border-b-0 md:border-r border-line">
            <div>
              <div className="flex items-center gap-2.5">
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#165b49] text-white font-serif text-lg font-semibold">
                  C
                </span>
                <span className="text-base font-bold tracking-tight text-ink">Cortex.ai</span>
              </div>

              <h1 className="mt-8 font-serif text-3xl font-medium leading-tight tracking-tight text-ink">
                Your quiet, searchable second brain.
              </h1>
              <p className="mt-3 text-sm leading-relaxed text-ink-secondary">
                Capture typed notes, PDFs, screenshots, and voice memos in one organized workspace—then retrieve answers grounded in your own thinking.
              </p>
            </div>

            <div className="mt-8 space-y-3 border-t border-line pt-6 text-xs text-ink-secondary">
              <div className="flex items-center justify-between">
                <span>Semantic retrieval</span>
                <span className="font-mono text-ink-muted">pgvector · 768d</span>
              </div>
              <div className="flex items-center justify-between">
                <span>Multi-modal capture</span>
                <span className="font-mono text-ink-muted">PDF · OCR · Audio</span>
              </div>
              <div className="flex items-center justify-between">
                <span>Grounded Q&amp;A</span>
                <span className="font-mono text-ink-muted">Cited sources</span>
              </div>
            </div>
          </div>

          <div className="md:col-span-7 p-8 sm:p-10">
            <div className="mb-6">
              <p className="font-mono text-[11px] uppercase tracking-widest text-ink-muted">
                {isRegister ? 'New Workspace' : 'Workspace Sign In'}
              </p>
              <h2 className="mt-1 text-xl font-bold tracking-tight text-ink">
                {isRegister ? 'Create your Cortex account' : 'Welcome back'}
              </h2>
            </div>

            <div className="mb-6 grid grid-cols-2 gap-1.5 rounded-lg border border-line bg-subtle p-1">
              <button
                type="button"
                onClick={() => { setMode('login'); setError('') }}
                className={`rounded-md px-4 py-2 text-xs font-semibold transition ${
                  !isRegister
                    ? 'bg-[#165b49] text-white shadow-sm'
                    : 'text-ink-secondary hover:text-ink'
                }`}
              >
                Sign In
              </button>
              <button
                type="button"
                onClick={() => { setMode('register'); setError('') }}
                className={`rounded-md px-4 py-2 text-xs font-semibold transition ${
                  isRegister
                    ? 'bg-[#165b49] text-white shadow-sm'
                    : 'text-ink-secondary hover:text-ink'
                }`}
              >
                Create Account
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              {isRegister && (
                <div>
                  <label className="block text-xs font-medium text-ink-secondary mb-1.5">
                    Display name
                  </label>
                  <input
                    type="text"
                    value={displayName}
                    onChange={(e) => setDisplayName(e.target.value)}
                    placeholder="Aditya"
                    maxLength={100}
                    className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-[#165b49] focus:bg-surface focus:outline-none"
                  />
                </div>
              )}

              <div>
                <label className="block text-xs font-medium text-ink-secondary mb-1.5">
                  Email address
                </label>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-[#165b49] focus:bg-surface focus:outline-none"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-ink-secondary mb-1.5">
                  Password
                </label>
                <input
                  type="password"
                  required
                  minLength={isRegister ? 6 : 1}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder={isRegister ? 'Minimum 6 characters' : 'Enter your password'}
                  className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-[#165b49] focus:bg-surface focus:outline-none"
                />
              </div>

              {error && (
                <div className="rounded-lg border border-red-300 bg-red-50 px-3.5 py-2.5 text-xs text-red-700">
                  {error}
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="btn-primary w-full rounded-lg px-4 py-2.5 text-sm font-semibold"
              >
                {loading ? 'Please wait...' : isRegister ? 'Create Workspace' : 'Sign In'}
              </button>
            </form>
          </div>
        </div>
      </div>
    </div>
  )
}

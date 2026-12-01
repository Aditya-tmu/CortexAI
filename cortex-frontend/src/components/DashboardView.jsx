import { useEffect, useState } from 'react'
import { api, extractErrorMessage } from '../api/client'

function getTimeGreeting() {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 17) return 'Good afternoon'
  return 'Good evening'
}

function formatShortDate(iso) {
  if (!iso) return ''
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
}

export default function DashboardView({ user, onOpenNote, onNavigate }) {
  const [dashboard, setDashboard] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [quickTitle, setQuickTitle] = useState('')
  const [quickContent, setQuickContent] = useState('')
  const [savingQuick, setSavingQuick] = useState(false)
  const [quickStatus, setQuickStatus] = useState('')

  useEffect(() => {
    loadDashboard()
  }, [])

  async function loadDashboard() {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get('/dashboard')
      setDashboard(data)
    } catch (err) {
      setError(extractErrorMessage(err, 'Unable to load dashboard summary.'))
    } finally {
      setLoading(false)
    }
  }

  async function handleQuickCapture(e) {
    e.preventDefault()
    if (!quickContent.trim() || savingQuick) return

    setSavingQuick(true)
    setQuickStatus('')
    setError('')
    try {
      const { data } = await api.post('/notes', {
        title: quickTitle.trim() || undefined,
        content: quickContent.trim(),
      })
      setQuickTitle('')
      setQuickContent('')
      setQuickStatus(`Saved "${data.title}" and indexed ${data.chunkCount} chunk${data.chunkCount === 1 ? '' : 's'}.`)
      await loadDashboard()
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save quick note.'))
    } finally {
      setSavingQuick(false)
    }
  }

  const displayName = dashboard?.displayName || user?.displayName || user?.email?.split('@')[0] || 'there'
  const todayLabel = new Date().toLocaleDateString(undefined, {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
  })

  const totalNotes = dashboard?.totalNotes ?? 0
  const totalChunks = dashboard?.totalChunks ?? 0
  const embeddedChunks = dashboard?.embeddedChunks ?? 0
  const totalSources = dashboard?.totalSources ?? 0
  const totalQuestions = dashboard?.totalQuestions ?? 0
  const indexCoverage = totalChunks > 0 ? Math.round((embeddedChunks / totalChunks) * 100) : 100

  return (
    <div className="space-y-6">
      <section className="flex flex-col gap-4 border-b border-line pb-5 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="font-mono text-[11px] uppercase tracking-widest text-ink-muted">
            {todayLabel}
          </p>
          <h1 className="mt-1 font-serif text-3xl font-medium tracking-tight text-ink">
            {getTimeGreeting()}, {displayName}
          </h1>
          <p className="mt-1.5 text-sm text-ink-secondary">
            {loading ? (
              'Loading your knowledge workspace...'
            ) : (
              <>
                <span className="font-mono text-ink">{totalNotes}</span> notes
                <span className="mx-2 text-ink-muted">·</span>
                <span className="font-mono text-ink">{embeddedChunks}</span> indexed vectors
                <span className="mx-2 text-ink-muted">·</span>
                <span className="font-mono text-ink">{totalQuestions}</span> questions answered
              </>
            )}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => onNavigate('notes', { mode: 'upload' })}
            className="btn-secondary rounded-lg px-3.5 py-2 text-xs font-semibold"
          >
            Upload File
          </button>
          <button
            type="button"
            onClick={() => onNavigate('ask')}
            className="btn-primary rounded-lg px-3.5 py-2 text-xs font-semibold"
          >
            Ask Cortex
          </button>
        </div>
      </section>

      {error && (
        <div className="rounded-lg border border-red-300 bg-red-50 px-4 py-2.5 text-xs text-red-700">
          {error}
        </div>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          <section className="rounded-xl border border-line bg-surface p-5">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-sm font-semibold text-ink">Quick Scratchpad</h2>
              <span className="font-mono text-[11px] text-ink-muted">Auto-chunks &amp; embeds</span>
            </div>

            <form onSubmit={handleQuickCapture} className="space-y-2.5">
              <input
                type="text"
                value={quickTitle}
                onChange={(e) => setQuickTitle(e.target.value)}
                placeholder="Optional title..."
                maxLength={255}
                className="w-full rounded-lg border border-line bg-canvas px-3 py-2 text-sm text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
              />
              <textarea
                rows={3}
                required
                value={quickContent}
                onChange={(e) => setQuickContent(e.target.value)}
                placeholder="Jot down a thought, study note, or reference snippet..."
                className="w-full rounded-lg border border-line bg-canvas px-3 py-2 text-sm leading-relaxed text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
              />
              <div className="flex items-center justify-between pt-1">
                <span className="text-xs text-pine-ink">{quickStatus}</span>
                <button
                  type="submit"
                  disabled={savingQuick || !quickContent.trim()}
                  className="btn-primary rounded-lg px-4 py-1.5 text-xs font-semibold"
                >
                  {savingQuick ? 'Indexing...' : 'Save Note'}
                </button>
              </div>
            </form>
          </section>

          <section className="rounded-xl border border-line bg-surface">
            <div className="flex items-center justify-between border-b border-line px-5 py-3.5">
              <h2 className="text-sm font-semibold text-ink">Recent Notes</h2>
              <button
                type="button"
                onClick={() => onNavigate('notes')}
                className="text-xs font-medium text-pine-ink hover:underline"
              >
                View all ({totalNotes})
              </button>
            </div>

            {loading ? (
              <div className="p-5 text-xs text-ink-muted">Loading recent notes...</div>
            ) : !dashboard?.recentNotes?.length ? (
              <div className="p-6 text-sm text-ink-secondary">
                Your knowledge base is empty. Capture a thought above or upload a PDF, image, or voice memo.
              </div>
            ) : (
              <div className="divide-y divide-line">
                {dashboard.recentNotes.map((note) => (
                  <button
                    key={note.id}
                    type="button"
                    onClick={() => onOpenNote(note.id)}
                    className="w-full px-5 py-3.5 text-left transition hover:bg-subtle/70 flex items-start justify-between gap-4"
                  >
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-2">
                        <span className="rounded border border-line bg-subtle px-1.5 py-0.5 font-mono text-[10px] uppercase text-ink-secondary">
                          {note.sourceType || 'text'}
                        </span>
                        <span className="truncate text-sm font-semibold text-ink">
                          {note.title || 'Untitled Note'}
                        </span>
                      </div>
                      <p className="mt-1 truncate text-xs text-ink-secondary">
                        {note.content}
                      </p>
                    </div>
                    <div className="shrink-0 text-right">
                      <span className="block font-mono text-[11px] text-ink-muted">
                        {formatShortDate(note.createdAt)}
                      </span>
                      <span className="mt-0.5 block font-mono text-[10px] text-ink-muted">
                        {note.chunkCount} ch
                      </span>
                    </div>
                  </button>
                ))}
              </div>
            )}
          </section>
        </div>

        <div className="space-y-6 lg:col-span-5">
          <section className="rounded-xl border border-line bg-surface p-5 space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-ink">Knowledge Index</h2>
              <span className="rounded-full bg-pine-soft px-2.5 py-0.5 font-mono text-[11px] font-medium text-pine-ink uppercase">
                {dashboard?.planTier || user?.planTier || 'free'} tier
              </span>
            </div>

            <div className="grid grid-cols-3 gap-2">
              <div className="rounded-lg border border-line bg-canvas p-3">
                <span className="block font-mono text-lg font-medium text-ink">{totalNotes}</span>
                <span className="text-[11px] text-ink-muted">Notes</span>
              </div>
              <div className="rounded-lg border border-line bg-canvas p-3">
                <span className="block font-mono text-lg font-medium text-ink">{totalSources}</span>
                <span className="text-[11px] text-ink-muted">Uploads</span>
              </div>
              <div className="rounded-lg border border-line bg-canvas p-3">
                <span className="block font-mono text-lg font-medium text-ink">{totalQuestions}</span>
                <span className="text-[11px] text-ink-muted">Q&amp;A Runs</span>
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between text-xs mb-1.5">
                <span className="text-ink-secondary">Vector index coverage</span>
                <span className="font-mono text-ink">
                  {embeddedChunks}/{totalChunks} ({indexCoverage}%)
                </span>
              </div>
              <div className="h-1.5 w-full overflow-hidden rounded-full bg-subtle">
                <div
                  className="h-full rounded-full bg-pine transition-all"
                  style={{ width: `${indexCoverage}%` }}
                />
              </div>
            </div>
          </section>

          <section className="rounded-xl border border-line bg-surface">
            <div className="flex items-center justify-between border-b border-line px-5 py-3.5">
              <h2 className="text-sm font-semibold text-ink">Recent Q&amp;A</h2>
              <button
                type="button"
                onClick={() => onNavigate('ask')}
                className="text-xs font-medium text-pine-ink hover:underline"
              >
                Open chat
              </button>
            </div>

            {loading ? (
              <div className="p-5 text-xs text-ink-muted">Loading history...</div>
            ) : !dashboard?.recentConversations?.length ? (
              <div className="p-5 text-xs leading-relaxed text-ink-secondary">
                No questions asked yet. Use <strong className="text-ink">Ask Cortex</strong> to synthesize answers directly from your notes.
              </div>
            ) : (
              <div className="divide-y divide-line">
                {dashboard.recentConversations.map((conv) => (
                  <div key={conv.id} className="p-4 space-y-1.5">
                    <p className="text-xs font-semibold text-ink line-clamp-1">
                      {conv.question}
                    </p>
                    <p className="text-xs leading-relaxed text-ink-secondary line-clamp-2">
                      {conv.answer}
                    </p>
                    {conv.sources?.length > 0 && (
                      <div className="flex flex-wrap gap-1 pt-1">
                        {conv.sources.map((src) => (
                          <button
                            key={src.id}
                            type="button"
                            onClick={() => onOpenNote(src.id)}
                            className="rounded border border-line bg-subtle px-2 py-0.5 text-[10px] text-ink-secondary hover:border-pine hover:text-pine-ink"
                          >
                            {src.title || 'Untitled Note'}
                          </button>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  )
}

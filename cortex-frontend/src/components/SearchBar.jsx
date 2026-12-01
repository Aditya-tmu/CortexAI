import { useEffect, useState } from 'react'
import { api, extractErrorMessage } from '../api/client'

export default function SearchBar({ initialQuery, onOpenNote }) {
  const [query, setQuery] = useState(initialQuery || '')
  const [results, setResults] = useState([])
  const [searchedQuery, setSearchedQuery] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (initialQuery && initialQuery.trim()) {
      setQuery(initialQuery)
      executeSearch(initialQuery.trim())
    }
  }, [initialQuery])

  async function executeSearch(trimmed) {
    setLoading(true)
    setError('')
    try {
      const { data } = await api.get('/search', {
        params: { q: trimmed, limit: 8 },
      })
      setResults(data)
      setSearchedQuery(trimmed)
    } catch (err) {
      setError(extractErrorMessage(err, 'Semantic search failed.'))
    } finally {
      setLoading(false)
    }
  }

  function handleSearch(e) {
    e.preventDefault()
    const trimmed = query.trim()
    if (!trimmed) return
    executeSearch(trimmed)
  }

  return (
    <div className="space-y-6 max-w-4xl">
      <section className="rounded-xl border border-line bg-surface p-6">
        <p className="font-mono text-[11px] uppercase tracking-widest text-ink-muted">
          Vector Similarity Retrieval
        </p>
        <h1 className="mt-1 font-serif text-2xl font-medium text-ink">Semantic Search</h1>
        <p className="mt-1 text-xs text-ink-secondary">
          Query across your embedded knowledge chunks by meaning rather than exact keywords.
        </p>

        <form onSubmit={handleSearch} className="mt-4 flex gap-2.5">
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="e.g. vector database architecture, project deadlines..."
            className="flex-1 rounded-lg border border-line bg-canvas px-4 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
          />
          <button
            type="submit"
            disabled={loading || !query.trim()}
            className="btn-primary rounded-lg px-5 py-2.5 text-xs font-semibold"
          >
            {loading ? 'Searching...' : 'Search'}
          </button>
        </form>

        {error && (
          <div className="mt-3 rounded-lg border border-red-300 bg-red-50 px-3.5 py-2 text-xs text-red-700">
            {error}
          </div>
        )}
      </section>

      {searchedQuery && !loading && (
        <section className="rounded-xl border border-line bg-surface">
          <div className="flex items-center justify-between border-b border-line px-5 py-3.5">
            <h2 className="text-xs font-semibold uppercase tracking-wider text-ink-secondary">
              {results.length} Match{results.length === 1 ? '' : 'es'} for &ldquo;{searchedQuery}&rdquo;
            </h2>
          </div>

          {results.length === 0 ? (
            <div className="p-6 text-sm text-ink-secondary">
              No matching chunks found. Try adding more notes or phrasing your query differently.
            </div>
          ) : (
            <div className="divide-y divide-line">
              {results.map((item) => {
                const scorePct = Math.max(0, Math.min(100, Math.round(item.similarity * 100)))
                return (
                  <article key={item.chunkId} className="p-5 transition hover:bg-subtle/50">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <button
                        type="button"
                        onClick={() => onOpenNote && onOpenNote(item.noteId)}
                        className="text-sm font-semibold text-ink hover:text-pine-ink hover:underline text-left"
                      >
                        {item.noteTitle || 'Untitled Note'}
                      </button>
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-[11px] text-ink-muted">
                          Chunk #{item.chunkIndex + 1}
                        </span>
                        <span className="rounded-full bg-pine-soft px-2.5 py-0.5 font-mono text-[11px] font-medium text-pine-ink">
                          {scorePct}% match
                        </span>
                      </div>
                    </div>
                    <p className="mt-2 whitespace-pre-wrap text-sm leading-relaxed text-ink-secondary">
                      {item.chunkText}
                    </p>
                  </article>
                )
              })}
            </div>
          )}
        </section>
      )}
    </div>
  )
}

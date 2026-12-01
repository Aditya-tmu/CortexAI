import { useEffect, useState } from 'react'
import { api, extractErrorMessage } from '../api/client'

export default function ChatPanel({ onOpenNote }) {
  const [question, setQuestion] = useState('')
  const [messages, setMessages] = useState([])
  const [loadingHistory, setLoadingHistory] = useState(true)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    loadHistory()
  }, [])

  async function loadHistory() {
    setLoadingHistory(true)
    try {
      const { data } = await api.get('/ask/history', { params: { limit: 15 } })
      const chronological = [...data].reverse()
      const hydrated = []
      for (const item of chronological) {
        hydrated.push({ id: `${item.id}-q`, role: 'user', text: item.question })
        hydrated.push({
          id: `${item.id}-a`,
          role: 'assistant',
          text: item.answer,
          sources: item.sources || [],
        })
      }
      setMessages(hydrated)
    } catch {
      // Non-fatal if history endpoint is empty/unavailable
    } finally {
      setLoadingHistory(false)
    }
  }

  async function handleAsk(e) {
    e.preventDefault()
    const trimmed = question.trim()
    if (!trimmed || loading) return

    setError('')
    setQuestion('')
    setMessages((prev) => [...prev, { id: crypto.randomUUID(), role: 'user', text: trimmed }])
    setLoading(true)

    try {
      const { data } = await api.post('/ask', { question: trimmed })
      setMessages((prev) => [
        ...prev,
        {
          id: data.conversationId || crypto.randomUUID(),
          role: 'assistant',
          text: data.answer,
          sources: data.sources || [],
          provider: data.provider,
        },
      ])
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to generate an answer.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="flex h-[calc(100vh-8.5rem)] min-h-[500px] max-w-4xl flex-col rounded-xl border border-line bg-surface overflow-hidden">
      <div className="flex items-center justify-between border-b border-line px-6 py-4">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-widest text-ink-muted">
            Retrieval-Augmented Generation
          </p>
          <h1 className="font-serif text-xl font-medium text-ink">Ask Cortex</h1>
        </div>
        <span className="font-mono text-[11px] text-ink-muted">Grounded in your notes</span>
      </div>

      <div className="flex-1 overflow-y-auto p-6 space-y-4 bg-canvas/50">
        {loadingHistory ? (
          <div className="text-xs text-ink-muted">Loading recent conversations...</div>
        ) : messages.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center text-center">
            <p className="font-serif text-lg text-ink">Ask a question across your knowledge base</p>
            <p className="mt-1 max-w-md text-xs text-ink-secondary">
              Cortex retrieves your top matching chunks and synthesizes an answer with direct source citations.
            </p>
          </div>
        ) : (
          messages.map((msg) =>
            msg.role === 'user' ? (
              <div key={msg.id} className="flex justify-end">
                <div className="max-w-xl rounded-2xl rounded-br-sm bg-[#165b49] px-4 py-2.5 text-sm text-white shadow-sm">
                  {msg.text}
                </div>
              </div>
            ) : (
              <div key={msg.id} className="flex justify-start">
                <div className="max-w-2xl rounded-2xl rounded-bl-sm border border-line bg-surface px-5 py-4 text-sm text-ink">
                  <p className="whitespace-pre-wrap leading-relaxed">{msg.text}</p>

                  {msg.sources && msg.sources.length > 0 && (
                    <div className="mt-3 border-t border-line pt-2.5">
                      <p className="font-mono text-[10px] font-semibold uppercase tracking-wider text-ink-muted">
                        Sources
                      </p>
                      <div className="mt-1.5 flex flex-wrap gap-1.5">
                        {msg.sources.map((src) => (
                          <button
                            key={src.id}
                            type="button"
                            onClick={() => onOpenNote && onOpenNote(src.id)}
                            className="rounded-md border border-line bg-subtle px-2.5 py-1 text-xs font-medium text-pine-ink transition hover:border-pine"
                          >
                            {src.title || 'Untitled Note'}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  {msg.provider && msg.provider !== 'none' && (
                    <p className="mt-2 font-mono text-[10px] text-ink-muted">
                      Model provider: {msg.provider}
                    </p>
                  )}
                </div>
              </div>
            )
          )
        )}

        {loading && (
          <div className="flex justify-start">
            <div className="rounded-xl border border-line bg-surface px-4 py-2.5 text-xs text-ink-secondary">
              Retrieving context &amp; synthesizing answer...
            </div>
          </div>
        )}
      </div>

      {error && (
        <div className="mx-6 my-2 rounded-lg border border-red-300 bg-red-50 px-3.5 py-2 text-xs text-red-700">
          {error}
        </div>
      )}

      <form onSubmit={handleAsk} className="border-t border-line bg-surface p-4 flex gap-2.5">
        <input
          type="text"
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Ask something based on your notes..."
          className="flex-1 rounded-lg border border-line bg-canvas px-4 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
        />
        <button
          type="submit"
          disabled={loading || !question.trim()}
          className="btn-primary rounded-lg px-5 py-2.5 text-xs font-semibold"
        >
          Ask
        </button>
      </form>
    </div>
  )
}

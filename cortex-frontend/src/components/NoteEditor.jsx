import { useEffect, useMemo, useState } from 'react'
import { api, extractErrorMessage } from '../api/client'

const UPLOAD_ACCEPT = {
  pdf: '.pdf,application/pdf',
  image: 'image/*',
  audio: 'audio/*',
}

const SOURCE_FILTERS = ['all', 'text', 'pdf', 'image', 'audio']

export default function NoteEditor({ initialNoteId, initialComposerMode }) {
  const [notes, setNotes] = useState([])
  const [loadingNotes, setLoadingNotes] = useState(true)
  const [filterText, setFilterText] = useState('')
  const [typeFilter, setTypeFilter] = useState('all')

  const [selectedNoteId, setSelectedNoteId] = useState(initialNoteId || null)
  const [composerMode, setComposerMode] = useState(initialComposerMode || null) // 'text' | 'upload' | null

  const [title, setTitle] = useState('')
  const [content, setContent] = useState('')
  const [uploadType, setUploadType] = useState('pdf')
  const [selectedFile, setSelectedFile] = useState(null)

  const [submitting, setSubmitting] = useState(false)
  const [deletingId, setDeletingId] = useState(null)
  const [error, setError] = useState('')
  const [statusMessage, setStatusMessage] = useState('')

  useEffect(() => {
    fetchNotes()
  }, [])

  useEffect(() => {
    if (initialNoteId) {
      setSelectedNoteId(initialNoteId)
      setComposerMode(null)
    } else if (initialComposerMode) {
      setComposerMode(initialComposerMode)
    }
  }, [initialNoteId, initialComposerMode])

  async function fetchNotes() {
    setLoadingNotes(true)
    setError('')
    try {
      const { data } = await api.get('/notes')
      setNotes(data)
      if (!selectedNoteId && !composerMode && data.length > 0) {
        setSelectedNoteId(data[0].id)
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load notes.'))
    } finally {
      setLoadingNotes(false)
    }
  }

  const filteredNotes = useMemo(() => {
    const q = filterText.trim().toLowerCase()
    return notes.filter((note) => {
      const noteType = (note.sourceType || 'text').toLowerCase()
      if (typeFilter !== 'all' && noteType !== typeFilter) return false
      if (!q) return true
      return (
        (note.title || '').toLowerCase().includes(q) ||
        (note.content || '').toLowerCase().includes(q)
      )
    })
  }, [notes, filterText, typeFilter])

  const activeNote = useMemo(
    () => notes.find((n) => n.id === selectedNoteId) || null,
    [notes, selectedNoteId]
  )

  async function handleCreateTextNote(e) {
    e.preventDefault()
    if (!content.trim()) return

    setSubmitting(true)
    setError('')
    setStatusMessage('')
    try {
      const { data } = await api.post('/notes', {
        title: title.trim() || undefined,
        content: content.trim(),
      })
      setNotes((prev) => [data, ...prev])
      setTitle('')
      setContent('')
      setComposerMode(null)
      setSelectedNoteId(data.id)
      setStatusMessage(`Saved "${data.title}" (${data.chunkCount} chunk${data.chunkCount === 1 ? '' : 's'} indexed).`)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to save note.'))
    } finally {
      setSubmitting(false)
    }
  }

  async function handleUploadFile(e) {
    e.preventDefault()
    if (!selectedFile) return

    setSubmitting(true)
    setError('')
    setStatusMessage('')
    try {
      const formData = new FormData()
      formData.append('file', selectedFile)
      formData.append('type', uploadType)
      if (title.trim()) {
        formData.append('title', title.trim())
      }

      const { data } = await api.post('/notes/upload', formData)
      setNotes((prev) => [data, ...prev])
      setTitle('')
      setSelectedFile(null)
      setComposerMode(null)
      setSelectedNoteId(data.id)
      setStatusMessage(`Ingested "${data.title}" (${data.chunkCount} chunk${data.chunkCount === 1 ? '' : 's'} indexed).`)
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to ingest file.'))
    } finally {
      setSubmitting(false)
    }
  }

  async function handleDelete(noteId) {
    setDeletingId(noteId)
    setError('')
    setStatusMessage('')
    try {
      await api.delete(`/notes/${noteId}`)
      const remaining = notes.filter((n) => n.id !== noteId)
      setNotes(remaining)
      if (selectedNoteId === noteId) {
        setSelectedNoteId(remaining[0]?.id || null)
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to delete note.'))
    } finally {
      setDeletingId(null)
    }
  }

  return (
    <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
      <aside className="lg:col-span-4 rounded-xl border border-line bg-surface flex flex-col max-h-[calc(100vh-8.5rem)]">
        <div className="border-b border-line p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-sm font-semibold text-ink">
              Library <span className="font-mono text-xs text-ink-muted">({notes.length})</span>
            </h2>
            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => { setComposerMode('text'); setError(''); setStatusMessage('') }}
                className={`rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                  composerMode === 'text'
                    ? 'btn-primary'
                    : 'btn-secondary'
                }`}
              >
                + Note
              </button>
              <button
                type="button"
                onClick={() => { setComposerMode('upload'); setError(''); setStatusMessage('') }}
                className={`rounded-md px-2.5 py-1 text-xs font-semibold transition ${
                  composerMode === 'upload'
                    ? 'btn-primary'
                    : 'btn-secondary'
                }`}
              >
                Upload
              </button>
            </div>
          </div>

          <input
            type="text"
            value={filterText}
            onChange={(e) => setFilterText(e.target.value)}
            placeholder="Filter notes..."
            className="w-full rounded-lg border border-line bg-canvas px-3 py-1.5 text-xs text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
          />

          <div className="flex flex-wrap gap-1">
            {SOURCE_FILTERS.map((f) => (
              <button
                key={f}
                type="button"
                onClick={() => setTypeFilter(f)}
                className={`rounded px-2 py-0.5 font-mono text-[10px] uppercase transition ${
                  typeFilter === f
                    ? 'bg-pine-soft text-pine-ink font-semibold'
                    : 'text-ink-muted hover:bg-subtle hover:text-ink'
                }`}
              >
                {f}
              </button>
            ))}
          </div>
        </div>

        <div className="flex-1 overflow-y-auto divide-y divide-line">
          {loadingNotes ? (
            <div className="p-4 text-xs text-ink-muted">Loading notes...</div>
          ) : filteredNotes.length === 0 ? (
            <div className="p-4 text-xs text-ink-secondary">No matching notes.</div>
          ) : (
            filteredNotes.map((note) => {
              const isActive = !composerMode && activeNote?.id === note.id
              return (
                <button
                  key={note.id}
                  type="button"
                  onClick={() => { setSelectedNoteId(note.id); setComposerMode(null); setStatusMessage('') }}
                  className={`w-full px-4 py-3 text-left transition ${
                    isActive ? 'bg-pine-soft/70 border-l-2 border-l-pine' : 'hover:bg-subtle/60'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="truncate text-xs font-semibold text-ink">
                      {note.title || 'Untitled Note'}
                    </span>
                    <span className="shrink-0 font-mono text-[10px] uppercase text-ink-muted">
                      {note.sourceType || 'text'}
                    </span>
                  </div>
                  <p className="mt-1 truncate text-xs text-ink-secondary">{note.content}</p>
                  <div className="mt-1.5 flex items-center justify-between font-mono text-[10px] text-ink-muted">
                    <span>{note.chunkCount} chunks</span>
                    <span>{note.createdAt ? new Date(note.createdAt).toLocaleDateString() : ''}</span>
                  </div>
                </button>
              )
            })
          )}
        </div>
      </aside>

      <section className="lg:col-span-8 rounded-xl border border-line bg-surface p-6 min-h-[520px] flex flex-col">
        {statusMessage && (
          <div className="mb-4 rounded-lg border border-pine/30 bg-pine-soft px-3.5 py-2 text-xs text-pine-ink">
            {statusMessage}
          </div>
        )}
        {error && (
          <div className="mb-4 rounded-lg border border-red-300 bg-red-50 px-3.5 py-2 text-xs text-red-700">
            {error}
          </div>
        )}

        {composerMode === 'text' ? (
          <form onSubmit={handleCreateTextNote} className="flex flex-1 flex-col space-y-4">
            <div className="flex items-center justify-between border-b border-line pb-3">
              <div>
                <p className="font-mono text-[10px] uppercase tracking-widest text-ink-muted">New Text Note</p>
                <h3 className="text-base font-semibold text-ink">Compose Note</h3>
              </div>
              <button
                type="button"
                onClick={() => setComposerMode(null)}
                className="text-xs text-ink-muted hover:text-ink"
              >
                Cancel
              </button>
            </div>

            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="Title (optional — auto-generated from first line)"
              maxLength={255}
              className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm font-medium text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
            />
            <textarea
              required
              value={content}
              onChange={(e) => setContent(e.target.value)}
              placeholder="Write your note content here..."
              className="w-full flex-1 min-h-[280px] rounded-lg border border-line bg-canvas px-3.5 py-3 text-sm leading-relaxed text-ink placeholder-ink-muted focus:border-pine focus:bg-surface focus:outline-none"
            />
            <div className="flex justify-end gap-2">
              <button
                type="submit"
                disabled={submitting || !content.trim()}
                className="btn-primary rounded-lg px-5 py-2 text-xs font-semibold"
              >
                {submitting ? 'Saving & Embedding...' : 'Save & Index Note'}
              </button>
            </div>
          </form>
        ) : composerMode === 'upload' ? (
          <form onSubmit={handleUploadFile} className="space-y-4">
            <div className="flex items-center justify-between border-b border-line pb-3">
              <div>
                <p className="font-mono text-[10px] uppercase tracking-widest text-ink-muted">Multi-Modal Ingestion</p>
                <h3 className="text-base font-semibold text-ink">Upload PDF, Image, or Audio</h3>
              </div>
              <button
                type="button"
                onClick={() => setComposerMode(null)}
                className="text-xs text-ink-muted hover:text-ink"
              >
                Cancel
              </button>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-medium text-ink-secondary mb-1.5">Source type</label>
                <select
                  value={uploadType}
                  onChange={(e) => { setUploadType(e.target.value); setSelectedFile(null) }}
                  className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink focus:border-pine focus:outline-none"
                >
                  <option value="pdf">PDF Document (Apache Tika)</option>
                  <option value="image">Image / Screenshot (Tesseract OCR)</option>
                  <option value="audio">Voice Memo / Audio (Whisper)</option>
                </select>
              </div>
              <div>
                <label className="block text-xs font-medium text-ink-secondary mb-1.5">Title (optional)</label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  placeholder="Defaults to filename"
                  maxLength={255}
                  className="w-full rounded-lg border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink placeholder-ink-muted focus:border-pine focus:outline-none"
                />
              </div>
            </div>

            <label className="flex cursor-pointer flex-col items-center justify-center rounded-xl border border-dashed border-line bg-canvas p-10 text-center transition hover:border-pine">
              <input
                type="file"
                accept={UPLOAD_ACCEPT[uploadType]}
                onChange={(e) => setSelectedFile(e.target.files?.[0] || null)}
                className="hidden"
              />
              <span className="text-sm font-medium text-ink">
                {selectedFile ? selectedFile.name : `Select a ${uploadType.toUpperCase()} file`}
              </span>
              <span className="mt-1 font-mono text-[11px] text-ink-muted">
                Stored in Supabase · Extracted &amp; embedded up to 25 MB
              </span>
            </label>

            <div className="flex justify-end">
              <button
                type="submit"
                disabled={submitting || !selectedFile}
                className="btn-primary rounded-lg px-5 py-2 text-xs font-semibold"
              >
                {submitting ? 'Extracting & Embedding...' : 'Upload & Ingest'}
              </button>
            </div>
          </form>
        ) : activeNote ? (
          <article className="flex flex-1 flex-col">
            <div className="flex flex-wrap items-start justify-between gap-4 border-b border-line pb-4">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <span className="rounded border border-line bg-subtle px-2 py-0.5 font-mono text-[10px] uppercase text-ink-secondary">
                    {activeNote.sourceType || 'text'}
                  </span>
                  <span className="font-mono text-[11px] text-ink-muted">
                    {activeNote.chunkCount} chunk{activeNote.chunkCount === 1 ? '' : 's'}
                  </span>
                  {activeNote.originalFilename && (
                    <span className="font-mono text-[11px] text-ink-muted">
                      · {activeNote.originalFilename}
                    </span>
                  )}
                </div>
                <h1 className="mt-2 font-serif text-2xl font-medium tracking-tight text-ink">
                  {activeNote.title || 'Untitled Note'}
                </h1>
                <p className="mt-1 font-mono text-[11px] text-ink-muted">
                  Captured {activeNote.createdAt ? new Date(activeNote.createdAt).toLocaleString() : ''}
                </p>
              </div>

              <button
                type="button"
                disabled={deletingId === activeNote.id}
                onClick={() => handleDelete(activeNote.id)}
                className="rounded-lg border border-line px-3 py-1.5 text-xs font-medium text-ink-secondary transition hover:border-red-300 hover:bg-red-50 hover:text-red-700 disabled:opacity-50"
              >
                {deletingId === activeNote.id ? 'Deleting...' : 'Delete'}
              </button>
            </div>

            <div className="mt-5 flex-1 whitespace-pre-wrap text-sm leading-7 text-ink">
              {activeNote.content}
            </div>
          </article>
        ) : (
          <div className="flex flex-1 flex-col items-center justify-center text-center p-8">
            <p className="font-serif text-xl text-ink">Select a note or start capturing</p>
            <p className="mt-1 text-xs text-ink-secondary">
              Choose an entry from your library or click <strong className="text-ink">+ Note</strong> or <strong className="text-ink">Upload</strong>.
            </p>
            <div className="mt-4 flex gap-2">
              <button
                type="button"
                onClick={() => setComposerMode('text')}
                className="btn-primary rounded-lg px-4 py-2 text-xs font-semibold"
              >
                New Text Note
              </button>
              <button
                type="button"
                onClick={() => setComposerMode('upload')}
                className="btn-secondary rounded-lg px-4 py-2 text-xs font-semibold"
              >
                Upload File
              </button>
            </div>
          </div>
        )}
      </section>
    </div>
  )
}

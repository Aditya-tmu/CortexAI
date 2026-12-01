import { useEffect, useRef, useState } from 'react'
import { clearAuthToken, setAuthToken, setUnauthorizedHandler } from './api/client'
import LandingPage from './components/LandingPage'
import AuthForm from './components/AuthForm'
import DashboardView from './components/DashboardView'
import NoteEditor from './components/NoteEditor'
import SearchBar from './components/SearchBar'
import ChatPanel from './components/ChatPanel'

const NAV_ITEMS = [
  { id: 'dashboard', label: 'Dashboard', hint: 'Home' },
  { id: 'notes', label: 'Notes', hint: 'Library' },
  { id: 'search', label: 'Semantic Search', hint: 'Ctrl+K' },
  { id: 'ask', label: 'Ask Cortex', hint: 'RAG' },
]

export default function App() {
  const [user, setUser] = useState(null)
  const [authView, setAuthView] = useState(null) // null | 'login' | 'register'
  const [activeTab, setActiveTab] = useState('dashboard')
  const [theme, setTheme] = useState('paper') // 'paper' | 'obsidian'

  const [selectedNoteId, setSelectedNoteId] = useState(null)
  const [composerMode, setComposerMode] = useState(null)
  const [globalSearch, setGlobalSearch] = useState('')
  const [pendingSearchQuery, setPendingSearchQuery] = useState('')
  const searchInputRef = useRef(null)

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
  }, [theme])

  useEffect(() => {
    setUnauthorizedHandler(() => {
      clearAuthToken()
      setUser(null)
      setAuthView('login')
    })
  }, [])

  useEffect(() => {
    function onKeyDown(e) {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        searchInputRef.current?.focus()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  function handleAuthenticated(authData) {
    setAuthToken(authData.token)
    setUser({
      id: authData.userId,
      email: authData.email,
      displayName: authData.displayName,
      planTier: authData.planTier,
    })
    setAuthView(null)
    setActiveTab('dashboard')
  }

  function handleLogout() {
    clearAuthToken()
    setUser(null)
    setAuthView(null)
    setSelectedNoteId(null)
    setComposerMode(null)
  }

  function handleNavigate(tab, options = {}) {
    setActiveTab(tab)
    if (options.mode) {
      setSelectedNoteId(null)
      setComposerMode(options.mode)
    } else if (tab !== 'notes') {
      setComposerMode(null)
    }
  }

  function handleOpenNote(noteId) {
    setSelectedNoteId(noteId)
    setComposerMode(null)
    setActiveTab('notes')
  }

  function handleGlobalSearchSubmit(e) {
    e.preventDefault()
    const trimmed = globalSearch.trim()
    if (!trimmed) return
    setPendingSearchQuery(trimmed)
    setActiveTab('search')
  }

  function toggleTheme() {
    setTheme((prev) => (prev === 'paper' ? 'obsidian' : 'paper'))
  }

  if (!user) {
    if (authView) {
      return (
        <AuthForm
          initialMode={authView}
          onAuthenticated={handleAuthenticated}
          onBack={() => setAuthView(null)}
        />
      )
    }
    return (
      <LandingPage
        onOpenAuth={(mode) => setAuthView(mode || 'login')}
        theme={theme}
        onToggleTheme={toggleTheme}
      />
    )
  }

  const displayName = user.displayName || user.email
  const initials = (displayName || 'C').slice(0, 2).toUpperCase()

  return (
    <div className="min-h-screen bg-canvas text-ink flex flex-col md:flex-row">
      <aside className="w-full md:w-64 shrink-0 border-b md:border-b-0 md:border-r border-line bg-rail flex flex-col justify-between">
        <div className="p-4 space-y-5">
          <div className="flex items-center justify-between px-1">
            <button
              type="button"
              onClick={() => handleNavigate('dashboard')}
              className="flex items-center gap-2.5 text-left"
            >
              <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-[#165b49] text-white font-serif text-base font-semibold">
                C
              </span>
              <span className="text-sm font-bold tracking-tight text-ink">Cortex.ai</span>
            </button>

            <button
              type="button"
              onClick={toggleTheme}
              title="Toggle Paper / Obsidian theme"
              className="btn-secondary rounded-md px-2 py-1 font-mono text-[10px]"
            >
              {theme === 'paper' ? 'Dark' : 'Paper'}
            </button>
          </div>

          <button
            type="button"
            onClick={() => handleNavigate('notes', { mode: 'text' })}
            className="btn-primary w-full rounded-lg px-3.5 py-2.5 text-xs font-semibold text-left flex items-center justify-between"
          >
            <span>+ New Note</span>
            <span className="font-mono text-[10px] opacity-85">Capture</span>
          </button>

          <nav className="flex md:flex-col gap-1.5 overflow-x-auto">
            {NAV_ITEMS.map((item) => {
              const active = activeTab === item.id
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => handleNavigate(item.id)}
                  className={`flex items-center justify-between rounded-lg px-3 py-2 text-xs transition whitespace-nowrap ${
                    active
                      ? 'bg-surface text-ink shadow-sm border border-line font-semibold'
                      : 'text-ink-secondary hover:bg-subtle hover:text-ink font-medium'
                  }`}
                >
                  <span>{item.label}</span>
                  <span className="hidden md:inline font-mono text-[10px] text-ink-muted">
                    {item.hint}
                  </span>
                </button>
              )
            })}
          </nav>
        </div>

        <div className="hidden md:flex items-center justify-between gap-2 border-t border-line p-4">
          <div className="flex items-center gap-2.5 min-w-0">
            <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-pine-soft font-mono text-xs font-semibold text-pine-ink">
              {initials}
            </span>
            <div className="min-w-0">
              <p className="truncate text-xs font-semibold text-ink">{displayName}</p>
              <p className="truncate font-mono text-[10px] text-ink-muted uppercase">
                {user.planTier || 'free'} plan
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleLogout}
            className="btn-secondary rounded-md px-2.5 py-1 text-[11px] font-medium"
          >
            Out
          </button>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-10 h-14 border-b border-line bg-canvas/95 backdrop-blur px-4 sm:px-8 flex items-center justify-between gap-4">
          <span className="font-mono text-xs uppercase tracking-wider text-ink-muted">
            {NAV_ITEMS.find((i) => i.id === activeTab)?.label || 'Workspace'}
          </span>

          <form onSubmit={handleGlobalSearchSubmit} className="flex-1 max-w-md">
            <input
              ref={searchInputRef}
              type="text"
              value={globalSearch}
              onChange={(e) => setGlobalSearch(e.target.value)}
              placeholder="Search your notes by meaning... (Ctrl+K)"
              className="w-full rounded-lg border border-line bg-surface px-3.5 py-1.5 text-xs text-ink placeholder-ink-muted focus:border-[#165b49] focus:outline-none"
            />
          </form>

          <button
            type="button"
            onClick={handleLogout}
            className="md:hidden btn-secondary rounded-md px-2.5 py-1 text-xs"
          >
            Sign out
          </button>
        </header>

        <main className="flex-1 px-4 py-6 sm:px-8 max-w-6xl w-full mx-auto">
          {activeTab === 'dashboard' && (
            <DashboardView
              user={user}
              onOpenNote={handleOpenNote}
              onNavigate={handleNavigate}
            />
          )}
          {activeTab === 'notes' && (
            <NoteEditor
              initialNoteId={selectedNoteId}
              initialComposerMode={composerMode}
            />
          )}
          {activeTab === 'search' && (
            <SearchBar
              initialQuery={pendingSearchQuery}
              onOpenNote={handleOpenNote}
            />
          )}
          {activeTab === 'ask' && (
            <ChatPanel onOpenNote={handleOpenNote} />
          )}
        </main>
      </div>
    </div>
  )
}

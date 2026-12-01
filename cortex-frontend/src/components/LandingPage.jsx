import { useEffect, useState } from 'react'

const FEATURES = [
  {
    code: '01',
    tag: 'MULTI-MODAL CAPTURE',
    title: 'Text, PDFs, screenshots, and voice memos in one place',
    description:
      'Type quick thoughts or upload documents, images, and audio. Apache Tika, Tesseract OCR, and Whisper extract clean plain text automatically.',
  },
  {
    code: '02',
    tag: 'SEMANTIC RETRIEVAL',
    title: 'Search by meaning, never trapped by exact keywords',
    description:
      'Notes are split into overlapping passages, converted into 768-dimension Gemini vectors, and ranked with pgvector cosine similarity.',
  },
  {
    code: '03',
    tag: 'GROUNDED RAG',
    title: 'Ask natural questions and get source-cited answers',
    description:
      'Retrieves your top matching chunks and synthesizes honest answers with clickable source citations, backed by Gemini with Groq fallback.',
  },
]

const PIPELINE_STEPS = [
  { step: '01', title: 'Capture & Extract', detail: 'Typed note, PDF (Tika), Screenshot (Tesseract OCR), or Audio (Whisper)' },
  { step: '02', title: 'Chunk & Embed', detail: '~500-token passages embedded via Gemini into 768-dim vectors' },
  { step: '03', title: 'Vector Retrieval', detail: 'PostgreSQL + pgvector cosine distance filtered strictly by your user ID' },
  { step: '04', title: 'Cited Synthesis', detail: 'Grounded LLM response citing the exact notes used as evidence' },
]

export default function LandingPage({ onOpenAuth, theme, onToggleTheme }) {
  const [scrollProgress, setScrollProgress] = useState(0)

  useEffect(() => {
    function handleScroll() {
      const scrollTop = window.scrollY
      const docHeight = document.documentElement.scrollHeight - window.innerHeight
      const pct = docHeight > 0 ? Math.min(100, Math.round((scrollTop / docHeight) * 100)) : 0
      setScrollProgress(pct)
    }

    window.addEventListener('scroll', handleScroll, { passive: true })
    handleScroll()
    return () => window.removeEventListener('scroll', handleScroll)
  }, [])

  useEffect(() => {
    const elements = document.querySelectorAll('.reveal-on-scroll')
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible')
            observer.unobserve(entry.target)
          }
        })
      },
      { threshold: 0.12, rootMargin: '0px 0px -40px 0px' }
    )

    elements.forEach((el) => observer.observe(el))
    return () => observer.disconnect()
  }, [])

  return (
    <div className="min-h-screen bg-canvas text-ink">
      <div className="fixed top-0 left-0 right-0 z-50 h-0.5 bg-transparent">
        <div
          className="h-full bg-[#165b49] transition-[width] duration-75"
          style={{ width: `${scrollProgress}%` }}
        />
      </div>

      <header className="sticky top-0 z-40 border-b border-line bg-canvas/95 backdrop-blur">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-3.5 sm:px-8">
          <a href="#top" className="flex items-center gap-2.5">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#165b49] text-white font-serif text-lg font-semibold shadow-sm">
              C
            </span>
            <span className="text-base font-bold tracking-tight text-ink">Cortex.ai</span>
          </a>

          <nav className="hidden md:flex items-center gap-7 text-xs font-medium text-ink-secondary">
            <a href="#features" className="hover:text-ink transition">Features</a>
            <a href="#workflow" className="hover:text-ink transition">How It Works</a>
            <a href="#architecture" className="hover:text-ink transition">Stack</a>
            <a href="#contact" className="hover:text-ink transition">Creator &amp; Contact</a>
          </nav>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={onToggleTheme}
              className="btn-secondary rounded-lg px-2.5 py-1.5 font-mono text-[11px]"
              title="Switch theme"
            >
              {theme === 'paper' ? 'Dark' : 'Paper'}
            </button>
            <button
              type="button"
              onClick={() => onOpenAuth('login')}
              className="btn-secondary rounded-lg px-3.5 py-2 text-xs font-semibold"
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => onOpenAuth('register')}
              className="btn-primary rounded-lg px-4 py-2 text-xs font-semibold"
            >
              Create Workspace
            </button>
          </div>
        </div>
      </header>

      <main id="top">
        <section className="mx-auto max-w-6xl px-4 pt-14 pb-20 sm:px-8 sm:pt-20 sm:pb-28">
          <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-6 space-y-6">
              <div className="animate-hero-1 inline-flex items-center gap-2 rounded-full border border-line bg-surface px-3.5 py-1 font-mono text-[11px] uppercase tracking-wider text-ink-secondary">
                <span className="h-2 w-2 rounded-full bg-[#165b49]" />
                Personal Semantic Knowledge Platform
              </div>

              <h1 className="animate-hero-2 font-serif text-4xl font-medium leading-[1.1] tracking-tight text-ink sm:text-5xl lg:text-[54px]">
                Remember everything you read, write, and hear.
              </h1>

              <p className="animate-hero-3 max-w-xl text-base leading-relaxed text-ink-secondary">
                Cortex.ai turns your scattered notes, PDFs, screenshots, and voice memos into a private, vector-indexed second brain. Search by meaning and ask questions grounded directly in your own knowledge.
              </p>

              <div className="animate-hero-4 flex flex-wrap items-center gap-3 pt-1">
                <button
                  type="button"
                  onClick={() => onOpenAuth('register')}
                  className="btn-primary rounded-lg px-5 py-3 text-sm font-semibold"
                >
                  Start Your Workspace
                </button>
                <button
                  type="button"
                  onClick={() => onOpenAuth('login')}
                  className="btn-secondary rounded-lg px-5 py-3 text-sm font-semibold"
                >
                  Sign In
                </button>
                <a
                  href="#workflow"
                  className="px-3 py-2 text-xs font-semibold text-ink-secondary hover:text-ink transition"
                >
                  See how it works →
                </a>
              </div>
            </div>

            <div className="lg:col-span-6 animate-hero-4">
              <div className="animate-float-slow rounded-2xl border border-line bg-surface p-5 shadow-lg">
                <div className="flex items-center justify-between border-b border-line pb-3">
                  <div className="flex items-center gap-2">
                    <span className="h-2.5 w-2.5 rounded-full bg-line" />
                    <span className="h-2.5 w-2.5 rounded-full bg-line" />
                    <span className="h-2.5 w-2.5 rounded-full bg-[#165b49]" />
                    <span className="ml-2 font-mono text-[11px] text-ink-muted">
                      cortex.workspace / ask
                    </span>
                  </div>
                  <span className="rounded-full bg-pine-soft px-2.5 py-0.5 font-mono text-[10px] font-medium text-pine-ink">
                    768d pgvector
                  </span>
                </div>

                <div className="mt-4 space-y-3">
                  <div className="rounded-xl border border-line bg-canvas p-3.5">
                    <p className="font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                      Semantic Query
                    </p>
                    <p className="mt-1 text-sm font-medium text-ink">
                      &ldquo;How does Cortex store and retrieve note embeddings?&rdquo;
                    </p>
                  </div>

                  <div className="rounded-xl border border-line bg-surface p-4 space-y-2.5">
                    <div className="flex items-center justify-between">
                      <span className="font-mono text-[10px] uppercase tracking-wider text-pine-ink font-semibold">
                        Grounded Answer
                      </span>
                      <span className="font-mono text-[10px] text-ink-muted">94% cosine match</span>
                    </div>
                    <p className="text-xs leading-relaxed text-ink-secondary">
                      Each note is split into ~500-token chunks, embedded via Gemini into 768-dimension vectors, and queried with pgvector cosine distance before generating an answer.
                    </p>
                    <div className="flex flex-wrap gap-1.5 pt-1">
                      <span className="rounded border border-line bg-subtle px-2 py-0.5 font-mono text-[10px] text-ink">
                        Source: System Architecture.pdf
                      </span>
                      <span className="rounded border border-line bg-subtle px-2 py-0.5 font-mono text-[10px] text-ink">
                        Source: Build Guide
                      </span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <section id="features" className="border-t border-line bg-rail/60 py-20">
          <div className="mx-auto max-w-6xl px-4 sm:px-8">
            <div className="reveal-on-scroll max-w-2xl">
              <p className="font-mono text-[11px] uppercase tracking-widest text-pine-ink font-semibold">
                Core Capabilities
              </p>
              <h2 className="mt-2 font-serif text-3xl font-medium tracking-tight text-ink sm:text-4xl">
                Built to reduce friction from thought to recall.
              </h2>
            </div>

            <div className="mt-12 grid grid-cols-1 gap-6 md:grid-cols-3">
              {FEATURES.map((feat, idx) => (
                <article
                  key={feat.code}
                  style={{ transitionDelay: `${idx * 90}ms` }}
                  className="reveal-on-scroll rounded-2xl border border-line bg-surface p-6 flex flex-col justify-between transition hover:border-ink-muted"
                >
                  <div>
                    <div className="flex items-center justify-between">
                      <span className="font-mono text-xs font-semibold text-pine-ink">{feat.code}</span>
                      <span className="font-mono text-[10px] tracking-wider text-ink-muted">
                        {feat.tag}
                      </span>
                    </div>
                    <h3 className="mt-4 font-serif text-xl font-medium leading-snug text-ink">
                      {feat.title}
                    </h3>
                    <p className="mt-2.5 text-sm leading-relaxed text-ink-secondary">
                      {feat.description}
                    </p>
                  </div>
                </article>
              ))}
            </div>
          </div>
        </section>

        <section id="workflow" className="border-t border-line py-20">
          <div className="mx-auto max-w-6xl px-4 sm:px-8">
            <div className="reveal-on-scroll flex flex-col gap-3 md:flex-row md:items-end md:justify-between">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-widest text-pine-ink font-semibold">
                  End-to-End Pipeline
                </p>
                <h2 className="mt-2 font-serif text-3xl font-medium tracking-tight text-ink">
                  How Cortex processes your knowledge
                </h2>
              </div>
              <p className="max-w-md text-xs leading-relaxed text-ink-secondary">
                Every note and uploaded document moves through one unified ingestion, vectorization, and retrieval flow.
              </p>
            </div>

            <div className="mt-10 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
              {PIPELINE_STEPS.map((item, idx) => (
                <div
                  key={item.step}
                  style={{ transitionDelay: `${idx * 90}ms` }}
                  className="reveal-on-scroll rounded-xl border border-line bg-surface p-5 space-y-2"
                >
                  <span className="inline-flex h-7 w-7 items-center justify-center rounded-md bg-pine-soft font-mono text-xs font-semibold text-pine-ink">
                    {item.step}
                  </span>
                  <h3 className="text-sm font-bold text-ink pt-1">{item.title}</h3>
                  <p className="text-xs leading-relaxed text-ink-secondary">{item.detail}</p>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section id="architecture" className="border-t border-line bg-rail/60 py-16">
          <div className="mx-auto max-w-6xl px-4 sm:px-8">
            <div className="reveal-on-scroll grid grid-cols-1 gap-8 lg:grid-cols-12 items-center">
              <div className="lg:col-span-5">
                <p className="font-mono text-[11px] uppercase tracking-widest text-pine-ink font-semibold">
                  Engineering Stack
                </p>
                <h2 className="mt-2 font-serif text-2xl font-medium text-ink">
                  Production architecture, zero wasted layers.
                </h2>
                <p className="mt-2 text-sm text-ink-secondary leading-relaxed">
                  Stateless Spring Security JWT auth, Supabase PostgreSQL with pgvector, and multi-provider AI inference.
                </p>
              </div>
              <div className="lg:col-span-7 grid grid-cols-2 sm:grid-cols-3 gap-3">
                {[
                  ['Backend', 'Spring Boot 3 · Java 17'],
                  ['Vector Store', 'Supabase + pgvector'],
                  ['Embeddings', 'Gemini 768d'],
                  ['RAG Inference', 'Gemini + Groq Fallback'],
                  ['Ingestion', 'Tika · Tess4J · Whisper'],
                  ['Frontend', 'React + Tailwind CSS'],
                ].map(([label, value]) => (
                  <div key={label} className="rounded-xl border border-line bg-surface p-3.5">
                    <span className="block font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                      {label}
                    </span>
                    <span className="mt-1 block text-xs font-semibold text-ink">{value}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </section>

        <section id="contact" className="border-t border-line py-20">
          <div className="mx-auto max-w-6xl px-4 sm:px-8">
            <div className="reveal-on-scroll rounded-2xl border border-line bg-surface p-8 sm:p-10 grid grid-cols-1 gap-8 lg:grid-cols-12 items-center">
              <div className="lg:col-span-7 space-y-4">
                <p className="font-mono text-[11px] uppercase tracking-widest text-pine-ink font-semibold">
                  Creator &amp; Contact
                </p>
                <h2 className="font-serif text-3xl font-medium tracking-tight text-ink">
                  Designed &amp; engineered by Aditya
                </h2>
                <p className="text-sm leading-relaxed text-ink-secondary max-w-xl">
                  B.Tech Computer Science Engineering (IBM Collaboration Program), Teerthanker Mahaveer University, Moradabad. Explore my portfolio, repositories, or reach out directly for collaborations and opportunities.
                </p>

                <div className="flex flex-wrap gap-3 pt-2">
                  <a
                    href="https://aditya-tmu.github.io/Aditya-Portfolio/"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="btn-primary inline-flex items-center gap-2 rounded-lg px-4 py-2.5 text-xs font-semibold"
                  >
                    Visit Portfolio Website ↗
                  </a>
                  <a
                    href="https://github.com/Aditya-tmu"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="btn-secondary inline-flex items-center gap-2 rounded-lg px-4 py-2.5 text-xs font-semibold"
                  >
                    GitHub Profile ↗
                  </a>
                </div>
              </div>

              <div className="lg:col-span-5 rounded-xl border border-line bg-canvas p-5 space-y-3.5">
                <div>
                  <span className="block font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                    Email
                  </span>
                  <a
                    href="mailto:hpaditya87857@gmail.com"
                    className="mt-0.5 block text-sm font-semibold text-ink hover:text-pine-ink hover:underline break-all"
                  >
                    hpaditya87857@gmail.com
                  </a>
                </div>
                <div className="border-t border-line pt-3">
                  <span className="block font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                    Phone
                  </span>
                  <a
                    href="tel:7505762707"
                    className="mt-0.5 block font-mono text-sm font-semibold text-ink hover:text-pine-ink hover:underline"
                  >
                    +91 7505762707
                  </a>
                </div>
                <div className="border-t border-line pt-3">
                  <span className="block font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                    GitHub
                  </span>
                  <a
                    href="https://github.com/Aditya-tmu"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-0.5 block text-xs font-medium text-pine-ink hover:underline break-all"
                  >
                    https://github.com/Aditya-tmu
                  </a>
                </div>
                <div className="border-t border-line pt-3">
                  <span className="block font-mono text-[10px] uppercase tracking-wider text-ink-muted">
                    Portfolio
                  </span>
                  <a
                    href="https://aditya-tmu.github.io/Aditya-Portfolio/"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="mt-0.5 block text-xs font-medium text-pine-ink hover:underline break-all"
                  >
                    https://aditya-tmu.github.io/Aditya-Portfolio/
                  </a>
                </div>
              </div>
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-line bg-rail/70 py-8">
        <div className="mx-auto flex max-w-6xl flex-col gap-4 px-4 sm:flex-row sm:items-center sm:justify-between sm:px-8 text-xs text-ink-secondary">
          <div className="flex items-center gap-2">
            <span className="font-bold text-ink">Cortex.ai</span>
            <span>·</span>
            <span>Built by Aditya</span>
          </div>
          <div className="flex flex-wrap items-center gap-4">
            <a
              href="https://aditya-tmu.github.io/Aditya-Portfolio/"
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-ink"
            >
              Portfolio
            </a>
            <a
              href="https://github.com/Aditya-tmu"
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-ink"
            >
              GitHub
            </a>
            <a href="mailto:hpaditya87857@gmail.com" className="hover:text-ink">
              hpaditya87857@gmail.com
            </a>
            <button
              type="button"
              onClick={() => onOpenAuth('login')}
              className="font-semibold text-pine-ink hover:underline"
            >
              Open Workspace →
            </button>
          </div>
        </div>
      </footer>
    </div>
  )
}

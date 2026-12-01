# Cortex.ai — Personal Semantic Knowledge Platform

**Cortex.ai** is a full-stack semantic knowledge workspace that turns typed notes, PDFs, screenshots, and voice memos into a private, vector-indexed second brain. Instead of relying on brittle keyword matching, Cortex chunks and embeds your content into 768-dimension vectors so you can search by meaning and ask questions grounded strictly in your own notes with source citations.

---

## Product Demo Video

https://github.com/Aditya-tmu/CortexAI/raw/main/docs/media/cortex-ai-demo.mp4

> If the inline player does not load in your browser, you can [watch or download the 1080p MP4 demo directly](docs/media/cortex-ai-demo.mp4).

---

## Screenshots

### Landing Page (Obsidian Dark & Paper Themes)
| Obsidian Theme | Paper Theme |
| :---: | :---: |
| ![Landing Page - Obsidian](docs/media/landing-obsidian.png) | ![Landing Page - Paper](docs/media/landing-paper.png) |

### Workspace & Knowledge Management
| Workspace Dashboard | Notes Library |
| :---: | :---: |
| ![Workspace Dashboard](docs/media/dashboard.png) | ![Notes Library](docs/media/notes-library.png) |

| Multi-Modal File Ingestion | Semantic Vector Search |
| :---: | :---: |
| ![Multi-Modal Upload](docs/media/notes-upload.png) | ![Semantic Search](docs/media/semantic-search.png) |

### Grounded RAG Q&A (`Ask Cortex`)
![Ask Cortex RAG](docs/media/ask-cortex-rag.png)

---

## Key Features

- **Multi-Modal Capture & Ingestion (up to 25 MB):**
  - **Typed Notes:** Quick Scratchpad on the dashboard and full note composer in the library.
  - **PDF Documents:** Automatic text extraction via **Apache Tika**.
  - **Images & Screenshots:** OCR text extraction via **Tess4J (Tesseract OCR)**.
  - **Audio & Voice Memos:** Speech-to-text transcription via **Groq Whisper** (`whisper-large-v3-turbo`).
  - Uploaded source files are stored in **Supabase Storage**.
- **Overlapping Chunking & Vector Indexing:**
  - Splits content into ~500-token passages (`380` words per chunk with `40`-word overlap) in `EmbeddingService`.
  - Generates `768`-dimension embeddings using Google **Gemini** (`models/gemini-embedding-001`) and stores them in **PostgreSQL + pgvector** (`IVFFlat` cosine index).
- **Semantic Search (`Ctrl+K`):**
  - Queries note chunks by conceptual similarity (`1 - (embedding <=> query_vector)`) strictly filtered by the authenticated user's `user_id`.
- **Grounded RAG (`Ask Cortex`):**
  - Retrieves the top `6` most relevant chunks, synthesizes answers strictly from your notes, and returns clickable source note citations.
  - Uses **Gemini** (`gemini-3.8-flash`) as the primary LLM with automatic fallback to **Groq** (`openai/gpt-oss-120b`), and persists conversation history.
- **Stateless Security & Dual Theme UI:**
  - BCrypt password hashing and stateless **JWT** authentication (`JJWT`) kept strictly in client memory.
  - Editorial **Paper** and **Obsidian** themes with keyboard-first `Ctrl+K` navigation.

---

## Architecture

```text
┌─────────────────────────┐      REST + Bearer JWT       ┌────────────────────────────────────┐
│  React 19 + Vite UI     │ ───────────────────────────▶ │  Spring Boot 3.4 (Java 17)         │
│  Tailwind CSS           │ ◀─────────────────────────── │  Spring Security · JPA · WebFlux   │
└─────────────────────────┘                              └───────────┬────────────────────────┘
                                                                     │
                       ┌─────────────────────────────────────────────┼──────────────────────────────────┐
                       ▼                                             ▼                                  ▼
      ┌────────────────────────────────┐           ┌──────────────────────────────────┐   ┌──────────────────────────┐
      │ Multi-Modal Extractors         │           │ AI Embedding & RAG Layer         │   │ Supabase                 │
      │ • Apache Tika (PDF)            │           │ • Gemini Embedding (768d)        │   │ • PostgreSQL + pgvector  │
      │ • Tess4J (Image OCR)           │           │ • Gemini Chat (Primary)          │   │   (IVFFlat cosine index) │
      │ • Groq Whisper (Audio)         │           │ • Groq Chat (Automatic Fallback) │   │ • Storage Bucket         │
      └────────────────────────────────┘           └──────────────────────────────────┘   └──────────────────────────┘
```

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Frontend** | React 19, Vite, Tailwind CSS, Axios |
| **Backend** | Java 17, Spring Boot 3.4.1, Spring Web, Spring Data JPA, Spring Security, Spring WebFlux, JJWT `0.12.6` |
| **Database & Storage** | Supabase PostgreSQL, `pgvector` (`vector(768)` + `ivfflat`), Supabase Storage REST API |
| **Ingestion** | Apache Tika `2.9.2`, Tess4J `5.13.0` (Tesseract OCR), Groq Whisper (`whisper-large-v3-turbo`) |
| **Embeddings & LLM** | Google Gemini (`gemini-embedding-001`, `gemini-3.8-flash`), Groq (`openai/gpt-oss-120b`) |

---

## Repository Structure

```text
CortexAI/
├── cortex-backend/          # Spring Boot 3 REST API, ingestion, embeddings, RAG, and JUnit tests
├── cortex-frontend/         # React 19 + Vite + Tailwind CSS client
├── supabase/
│   └── schema.sql           # PostgreSQL + pgvector schema (users, sources, notes, note_chunks, tags, conversations)
├── docs/
│   └── media/               # UI screenshots and product demo MP4
├── .env.example             # Environment variable template
└── README.md
```

---

## Running Locally

### Prerequisites

1. **Java 17** and **Maven 3.9+**
2. **Node.js 20+** and **npm**
3. **Supabase** project (PostgreSQL with `pgvector` enabled + a Storage bucket named `cortex-uploads`)
4. **API Keys:**
   - Google **Gemini** API key
   - **Groq** API key (for audio transcription and LLM fallback)
5. **Tesseract OCR** (optional, required only if uploading images for OCR):
   - Install Tesseract OCR on your system and note the `tessdata` directory path (default on Windows: `C:/Program Files/Tesseract-OCR/tessdata`).

---

### 1. Clone the Repository

```bash
git clone https://github.com/Aditya-tmu/CortexAI.git
cd CortexAI
```

---

### 2. Set Up the Database & Storage (Supabase)

1. Open your Supabase project dashboard → **SQL Editor**.
2. Paste and run the contents of [`supabase/schema.sql`](supabase/schema.sql). This enables the `vector` extension and creates `users`, `sources`, `notes`, `note_chunks`, `tags`, `note_tags`, and `conversations`.
3. Go to **Storage** in Supabase and create a bucket named `cortex-uploads` (matching `supabase.storage-bucket=cortex-uploads` in `application.properties`).

---

### 3. Configure Environment Variables

Copy `.env.example` to `.env` in the repository root and fill in your credentials:

```bash
cp .env.example .env
```

```env
# Supabase Postgres connection
SUPABASE_HOST=db.your-project-ref.supabase.co
SUPABASE_PORT=5432
SUPABASE_DB=postgres
SUPABASE_USERNAME=postgres
SUPABASE_DB_PASSWORD=your-database-password

# AI providers
GEMINI_API_KEY=your-gemini-api-key
GROQ_API_KEY=your-groq-api-key

# Supabase Storage
SUPABASE_URL=https://your-project-ref.supabase.co
SUPABASE_SERVICE_ROLE_KEY=your-supabase-service-role-key

# JWT (minimum 32 characters)
JWT_SECRET=replace-with-at-least-32-character-random-secret
```

> **Note:** On non-Windows systems (or custom Tesseract installs), also set `TESSDATA_PREFIX` to your `tessdata` path if you plan to upload images for OCR.

---

### 4. Start the Backend (`cortex-backend`)

```bash
cd cortex-backend
mvn spring-boot:run
```

The Spring Boot API starts on `http://localhost:8080` and automatically imports `../.env` during local development.

To run the backend unit test suite:

```bash
mvn test
```

---

### 5. Start the Frontend (`cortex-frontend`)

In a second terminal from the repository root:

```bash
cd cortex-frontend
npm install
npm run dev
```

The Vite dev server starts on `http://localhost:5173` and proxies `/api/*` requests to `http://localhost:8080`.

Open `http://localhost:5173` in your browser, create an account, and start capturing notes, uploading files, searching semantically, and asking questions.

---

## API Overview

| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Health check |
| `POST` | `/api/auth/register` | Public | Create user account and return JWT |
| `POST` | `/api/auth/login` | Public | Authenticate user and return JWT |
| `GET` | `/api/dashboard` | JWT | Workspace metrics, recent notes, recent Q&A |
| `POST` | `/api/notes` | JWT | Create text note, chunk, and embed |
| `POST` | `/api/notes/upload` | JWT | Upload `pdf`, `image`, or `audio`, extract text, store & embed |
| `GET` | `/api/notes` | JWT | List user notes |
| `GET` | `/api/notes/{id}` | JWT | Get a specific note |
| `DELETE` | `/api/notes/{id}` | JWT | Delete a note and its chunks |
| `GET` | `/api/search?q=...&limit=8` | JWT | Cosine vector similarity search across user chunks |
| `POST` | `/api/ask` | JWT | Grounded RAG Q&A with source citations |
| `GET` | `/api/ask/history?limit=20` | JWT | Fetch recent RAG conversations |

---

## Author

Built by **Aditya**
- Portfolio: [aditya-tmu.github.io/Aditya-Portfolio](https://aditya-tmu.github.io/Aditya-Portfolio/)
- GitHub: [@Aditya-tmu](https://github.com/Aditya-tmu)
- Email: `hpaditya87857@gmail.com`

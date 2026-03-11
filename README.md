# 🤖 Codebase Q&A Agent

> Ask natural language questions about any GitHub repository and get intelligent, context-aware answers — powered by Spring Boot, Spring AI, and RAG (Retrieval-Augmented Generation).

---

## 🏗️ Architecture

```
GitHub Repo URL
      │
      ▼
┌─────────────────┐
│  GitCloneService│  ← Shallow clone via JGit
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│FileParserService│  ← Walk files, filter by extension, split into chunks
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│ EmbeddingService│  ← OpenAI text-embedding-ada-002 via Spring AI
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│   pgvector DB   │  ← Store vectors + metadata (repoName, filePath)
└────────┬────────┘
         │
   (query time)
         │
         ▼
┌─────────────────┐
│RetrievalService │  ← Cosine similarity search, filtered by repo
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│   LlmService    │  ← GPT-4o answers using retrieved context
└─────────────────┘
```

---

## 🚀 Getting Started

### Prerequisites
- Java 21+
- Maven 3.8+
- Docker & Docker Compose
- OpenAI API key

### 1. Start PostgreSQL with pgvector

```bash
docker-compose up -d
```

### 2. Set your OpenAI API key

```bash
export OPENAI_API_KEY=sk-your-key-here
```

### 3. Run the app

```bash
./mvnw spring-boot:run
```

---

## 📡 API Usage

### Step 1 — Ingest a repository

```bash
curl -X POST http://localhost:8080/api/repositories \
  -H "Content-Type: application/json" \
  -d '{"repoUrl": "https://github.com/spring-projects/spring-petclinic"}'
```

Response:
```json
{
  "repositoryId": 1,
  "repoUrl": "https://github.com/spring-projects/spring-petclinic",
  "status": "PENDING",
  "message": "Ingestion started. Poll /api/repositories/1/status to track progress."
}
```

### Step 2 — Poll ingestion status

```bash
curl http://localhost:8080/api/repositories/1/status
```

Response when done:
```json
{
  "id": 1,
  "repoName": "spring-petclinic",
  "status": "COMPLETED",
  "totalChunks": 342
}
```

### Step 3 — Ask a question

```bash
curl -X POST http://localhost:8080/api/query \
  -H "Content-Type: application/json" \
  -d '{
    "repositoryId": 1,
    "question": "Where is the owner service implemented and what does it do?"
  }'
```

Response:
```json
{
  "answer": "The owner service is implemented in `src/main/java/org/springframework/samples/petclinic/owner/OwnerRepository.java`. It is a Spring Data JPA repository that provides...",
  "repoName": "spring-petclinic",
  "chunksUsed": 4
}
```

---

## ⚙️ Configuration

Key settings in `application.yml`:

| Property | Default | Description |
|---|---|---|
| `app.ingestion.chunk-size` | 800 | Characters per code chunk |
| `app.ingestion.chunk-overlap` | 150 | Overlap between chunks |
| `app.ingestion.max-file-size-kb` | 500 | Skip files larger than this |
| `app.retrieval.top-k` | 5 | Chunks retrieved per query |
| `app.retrieval.similarity-threshold` | 0.7 | Min similarity score |

---

## 🧩 Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.3 |
| AI Library | Spring AI 1.0 |
| LLM | OpenAI GPT-4o |
| Embeddings | OpenAI text-embedding-ada-002 |
| Vector DB | PostgreSQL + pgvector |
| Git Integration | JGit |
| Build | Maven |
| Infrastructure | Docker Compose |

---

## 💡 Ideas for Extension

- **Authentication** — Add JWT so multiple users can have private repo contexts
- **Re-ingestion** — Endpoint to refresh a repo's embeddings after code changes
- **Streaming** — Stream the LLM response using Spring AI's streaming API
- **Multi-repo queries** — Ask questions across multiple repos at once
- **UI** — Add a simple React frontend

# SkinCare AI — Plan de proiect

Aplicație web de skincare/dermatologie care folosește AI pentru recomandări personalizate de îngrijire a pielii.

## 1. Arhitectură

```
┌──────────────┐   REST + JWT    ┌──────────────────────┐   REST (intern)   ┌─────────────────────┐
│  React SPA   │ ──────────────► │  Backend Spring Boot │ ────────────────► │  AI service FastAPI │
│  (frontend)  │ ◄────────────── │  (Java 17, :8080)    │ ◄──────────────── │  (Python, :8000)    │
└──────────────┘                 └──────────┬───────────┘                   └─────────┬───────────┘
        │ Google OAuth2 (redirect)          │ JPA / Flyway                            │
        ▼                                   ▼                                         ├─ model CNN (transfer learning)
   Google Identity                   PostgreSQL (:5432)                               └─ LLM prin API (chatbot)
```

Principii:
- **Frontend-ul vorbește doar cu backend-ul Java.** Serviciul AI este intern (nu e expus public), deci cheile API pentru LLM și modelul stau într-un singur loc.
- **Backend-ul este sursa de adevăr**: utilizatori, roluri, istoric analize, conversații, forum, catalog de produse, rapoarte de moderare.
- **Autentificare stateless cu JWT.** Login local (email + parolă, BCrypt) sau Google OAuth2; ambele se termină cu un JWT emis de backend.
- Backend-ul are un **mod mock pentru AI** (`app.ai.mock=true`) ca să poată fi dezvoltat și testat fără serviciul Python.

## 2. Componente și responsabilități

### 2.1 Backend (Spring Boot) — implementat în `backend/`
| Modul | Responsabilitate |
|---|---|
| `auth` | Înregistrare, login local, emitere JWT, `GET /me` |
| `security` | Filtru JWT, Google OAuth2 (creare/legare cont), handler-e 401/403 |
| `user` | Profil utilizator, roluri `USER` / `ADMIN`, blocare cont |
| `analysis` | Upload poză, apel AI, salvare rezultat (tip piele, probleme + încredere, recomandări), istoric, produse potrivite |
| `chat` | Conversații și mesaje; trimite istoricul + contextul pielii (ultima analiză) către LLM |
| `forum` | Postări, comentarii, like-uri, raportare conținut |
| `product` | Catalog de produse (filtrare după tip de piele / problemă), folosit în recomandări |
| `admin` | Statistici, gestionare utilizatori, moderare rapoarte, ascundere conținut, CRUD produse |
| `ai` | Client HTTP către FastAPI + implementare mock |

### 2.2 AI service (FastAPI) — etapa următoare
- `POST /api/v1/analyze` — primește imaginea (multipart, câmp `file`), întoarce tipul de piele și problemele detectate.
- `POST /api/v1/chat` — primește istoricul conversației + contextul utilizatorului, apelează LLM-ul (OpenAI / Gemini etc.) cu un system prompt de skincare (cu disclaimer medical) și întoarce răspunsul.
- `GET /health`.

**Model de clasificare (transfer learning):**
1. Backbone preantrenat pe ImageNet: EfficientNet-B0 / ResNet50 / MobileNetV3 (PyTorch `torchvision` sau Keras).
2. Două „capete”:
   - **tip de piele** (multi-class, softmax): normal / uscat / gras / mixt / sensibil;
   - **probleme** (multi-label, sigmoid): acnee, roșeață, pete (hiperpigmentare), riduri.
3. Seturi de date publice candidate: *Oily, Dry and Normal Skin Types* (Kaggle), *Acne04*, *Skin Problems / Facial skin conditions* (Kaggle), *DermNet* (subset relevant). Se unifică etichetele într-o schemă comună.
4. Antrenare: întâi doar capul (backbone înghețat), apoi fine-tuning pe ultimele blocuri cu learning rate mic; augmentări (flip, rotație, color jitter moderat), class weights pentru dezechilibru.
5. Evaluare: accuracy / F1 macro pentru tipul de piele, F1 per etichetă + AUC pentru probleme, matrice de confuzie; prag per etichetă ales pe setul de validare.
6. Recomandările textuale se generează din reguli (tip piele × probleme → rutină: curățare, tratament, hidratare, SPF, ingrediente active recomandate/de evitat), opțional rafinate de LLM.

**Contractul JSON (deja folosit de backend):**
```json
// POST /api/v1/analyze  ->
{
  "skin_type": "OILY",
  "skin_type_confidence": 0.87,
  "conditions": [{"name": "ACNE", "confidence": 0.72}, {"name": "REDNESS", "confidence": 0.31}],
  "recommendations": ["Folosește un gel de curățare cu acid salicilic...", "..."],
  "model_version": "effnet-b0-v1"
}

// POST /api/v1/chat  <-
{
  "messages": [{"role": "user", "content": "Ce ordine aplic serul și crema?"}],
  "user_context": {"skin_type": "OILY", "concerns": ["ACNE"]}
}
// ->
{ "reply": "..." }
```
Valori: `skin_type` ∈ `NORMAL, DRY, OILY, COMBINATION, SENSITIVE`; `conditions[].name` ∈ `ACNE, REDNESS, HYPERPIGMENTATION, WRINKLES`.

### 2.3 Frontend (React) — etapa ulterioară
- Vite + React + TypeScript, React Router, TanStack Query, un UI kit (MUI sau Tailwind + shadcn/ui).
- Pagini: Login / Register / callback OAuth (`/oauth2/callback#token=...`), Dashboard, Analiză nouă (upload + preview + rezultat), Istoric analize, Chat, Forum (listă, detaliu, editor), Produse, Profil, Admin (statistici, utilizatori, rapoarte, postări, produse).
- JWT păstrat în memorie + `localStorage`, trimis ca `Authorization: Bearer`.

## 3. Model de date (PostgreSQL)

- `users` (email unic, parolă hash — null la conturi Google, `role`, `provider`, `google_id`, `enabled`)
- `skin_analyses` (+ `analysis_conditions`, `analysis_recommendations`) — legate de user
- `chat_conversations`, `chat_messages`
- `forum_posts` (contori like/comentarii, `status` VISIBLE/HIDDEN), `forum_comments`, `post_likes` (unic pe post+user)
- `reports` (țintă POST/COMMENT, motiv, status OPEN/RESOLVED/DISMISSED, cine a rezolvat)
- `products` (+ `product_skin_types`, `product_concerns`)

Migrările sunt gestionate cu Flyway (`backend/src/main/resources/db/migration`).

## 4. API backend (rezumat)

| Metodă | Endpoint | Acces |
|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | public |
| GET | `/oauth2/authorization/google` | public (pornește login Google) |
| GET | `/api/auth/me` | autentificat |
| PUT | `/api/users/me` | autentificat |
| POST/GET | `/api/analyses`, `/api/analyses/{id}`, `/api/analyses/{id}/image` | autentificat (doar ale proprii) |
| DELETE | `/api/analyses/{id}` | proprietar |
| POST/GET/DELETE | `/api/chat/conversations[/{id}]` | autentificat |
| GET/POST | `/api/chat/conversations/{id}/messages` | proprietar |
| GET | `/api/forum/posts`, `/api/forum/posts/{id}`, `/api/forum/posts/{id}/comments` | public |
| POST/PUT/DELETE | `/api/forum/posts[/{id}]`, `/api/forum/posts/{id}/comments`, `/api/forum/comments/{id}` | autentificat (autor sau admin) |
| POST | `/api/forum/posts/{id}/like`, `/api/forum/reports` | autentificat |
| GET | `/api/products` | public |
| * | `/api/admin/**` (stats, users, reports, posts, comments, products) | ADMIN |

Documentație interactivă: Swagger UI la `http://localhost:8080/swagger-ui.html`.

## 5. Securitate și aspecte non-funcționale
- Parole BCrypt; JWT HS256 cu secret din variabilă de mediu; expirare configurabilă.
- Rolul și starea contului se citesc din DB la fiecare request → blocarea / schimbarea rolului au efect imediat.
- Validare input (Bean Validation), răspunsuri de eroare uniforme (RFC 7807 `ProblemDetail`).
- Upload: doar JPEG/PNG/WEBP, max 10 MB, nume de fișier generate (UUID), imagini servite doar proprietarului.
- CORS restricționat la URL-ul frontend-ului.
- Disclaimer: aplicația nu oferă diagnostic medical — afișat în UI și inclus în system prompt-ul chatbot-ului.
- GDPR: utilizatorul își poate șterge analizele (și imaginile).

## 6. Etape de implementare
1. **Backend** (Spring Boot) cu AI în mod mock — *făcut în această etapă*.
2. **AI service**: schelet FastAPI cu contractul de mai sus, endpoint de chat cu LLM.
3. **Model**: pregătire dataset, antrenare transfer learning, export (TorchScript/ONNX), integrare în FastAPI.
4. **Frontend** React.
5. Integrare end-to-end, `docker-compose` pentru toate serviciile, teste, documentație.
6. (Opțional) îmbunătățiri: Grad-CAM pentru a evidenția zonele detectate, comparare progres între analize, notificări.

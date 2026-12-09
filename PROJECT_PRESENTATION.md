# SkinCare AI (Lumière)

## What is implemented, how it works, and what is still missing

Project review: 21 November 2026

---

# 1. Executive summary

- This is a functional full-stack MVP.
- The React interface and Spring Boot API are implemented.
- Users, analyses, chats, forum data, and products are persisted.
- The “AI” works in demo mode by default. It is not a trained model.

**Current status:** the application flow is real; the intelligence is simulated.

---

# 2. Architecture

```text
React web app
      |
      | REST + JWT
      v
Spring Boot API ----> PostgreSQL
      |
      +----> Local image storage
      |
      +----> Mock AI now / external AI service later
```

- Frontend: React 19, TypeScript, Vite, React Query.
- Backend: Java 17, Spring Boot, Spring Security, JPA.
- Database: PostgreSQL with Flyway migrations.
- AI integration: mock client or HTTP client selected by configuration.

---

# 2A. Target deployment architecture

![SkinCare AI deployment architecture](docs/deployment-architecture.png)

**Editable diagram source**

```mermaid
flowchart LR
    USER[User browser]
    GITHUB[GitHub repository]

    subgraph FRONTEND_HOST[Cloudflare Pages]
        FRONTEND[React + Vite frontend]
    end

    subgraph BACKEND_HOST[Render Web Service]
        BACKEND[Spring Boot REST API]
    end

    subgraph EXTERNAL_SERVICES[Managed cloud services]
        GEMINI[Google Gemini API<br/>Image analysis + chat]
        NEON[(Neon PostgreSQL<br/>Application data)]
        CLOUDINARY[(Cloudinary<br/>Private image storage)]
    end

    GITHUB -->|Automatic frontend deployment| FRONTEND
    GITHUB -->|Docker backend deployment| BACKEND

    USER -->|1. Loads static application| FRONTEND
    FRONTEND -->|2. HTTPS REST requests<br/>JWT + JSON or photo upload| BACKEND

    BACKEND -->|3. JDBC over TLS<br/>Read and write data| NEON
    BACKEND -->|4. Upload, read, and delete photos| CLOUDINARY
    BACKEND -->|5. Photo or chat prompt over HTTPS| GEMINI
    GEMINI -->|6. Structured JSON response| BACKEND

    BACKEND -->|7. API response| FRONTEND
    BACKEND -->|Authorized signed image URL| FRONTEND
```

**Where each part is hosted**

- **React frontend:** Cloudflare Pages as a static website.
- **Spring Boot backend:** Render as a Docker web service.
- **Database:** Neon as managed PostgreSQL.
- **Photos:** Cloudinary as private media storage.
- **AI:** Google-hosted Gemini API for image analysis and chat.
- **Source and deployments:** GitHub triggers frontend and backend deployments.

**Important security rule**

- The frontend communicates only with the Spring Boot backend.
- Gemini, Neon, and Cloudinary credentials exist only on the backend.
- The browser never receives database, Gemini, or Cloudinary API secrets.
- Cloudinary stores the photo; Neon stores its identifier and the analysis result.

**Analysis request flow**

1. The frontend uploads a photo to Spring Boot.
2. Spring Boot validates the file and stores it privately in Cloudinary.
3. Spring Boot sends the image and prompt to Gemini.
4. Gemini returns structured analysis JSON.
5. Spring Boot stores the result and Cloudinary image identifier in Neon.
6. The frontend receives and displays the saved result.

**Chat request flow**

1. The frontend sends the user's message to Spring Boot.
2. Spring Boot loads recent chat messages and the latest analysis from Neon.
3. Spring Boot sends this context to Gemini.
4. The answer is saved in Neon and returned to the frontend.

> This is the intended deployment architecture. The current repository still uses mock AI and local image storage by default.

---

# 3. Public landing page

**Implemented**

- Marketing page with features, benefits, and calls to action.
- Login and registration links.
- Logged-in users are redirected to the dashboard.

**How it is supposed to work**

- Explain the product before account creation.
- The AI claims describe the final product, not the current mock mode.

---

# 4. Email registration and login

**Implemented**

- Register with name, email, and password.
- Login with email and password.
- Passwords are hashed with BCrypt.
- A JWT is returned and stored in browser `localStorage`.

**How it works**

- The frontend sends credentials to the backend.
- The backend validates them and issues a 24-hour token by default.
- Protected requests include `Authorization: Bearer <token>`.

**Intended behavior**

- Only authenticated users enter the main application.
- No email verification or forgotten-password flow exists yet.

---

# 5. Google login

**Implemented in code**

- Google OAuth2 redirect and callback flow.
- New Google users are created automatically.
- A verified Google email can link to an existing local account.
- The backend returns its own JWT to the frontend callback.

**Required to work**

- Real Google client ID, secret, and redirect URI.
- The repository contains placeholders only.

---

# 6. Session and access security

**Implemented**

- JWT authentication and `USER` / `ADMIN` roles.
- Account state and role are reloaded from the database on every request.
- A blocked user loses access immediately.
- Admin routes are checked in both frontend and backend.
- CORS and uniform API error responses are configured.

**Intended behavior**

- Users only access their own analyses and conversations.
- Admin operations are rejected for normal users.

---

# 7. Dashboard

**Implemented**

- Personal greeting and current date.
- Latest skin analysis and confidence.
- Top detected concerns and first three recommendations.
- Static “tip of the day.”
- Latest community posts.
- Shortcuts to analysis, chat, and details.

**How it is supposed to work**

- Give one quick overview after login.
- It shows existing data; it does not calculate new insights itself.

---

# 8. Photo upload

**Implemented**

- File picker and drag-and-drop.
- Image preview before upload.
- JPEG, PNG, and WEBP support.
- 10 MB limit in frontend and backend.
- Photo guidance and medical disclaimer.

**How it works**

- The browser checks type and size.
- The backend checks the real file signature, not only its filename.
- The image is stored with a generated UUID filename.

---

# 9. Skin analysis

**Implemented**

- Produces skin type, confidence, concerns, and recommendations.
- Saves the result and image to the user's history.
- Returns up to six matching products.
- Rejects invalid images.

**How it works now**

- Default mode is `AI_MOCK=true`.
- Image bytes are converted into deterministic demo results.
- The same image gives the same result.
- No face, skin, or medical model examines the image.

**How it is supposed to work later**

- Send the photo to a Python/FastAPI service.
- A trained model should classify skin type and concerns.
- That service is not present in this repository.

---

# 10. Analysis result

**Implemented**

- Displays the private photo and analysis date.
- Shows skin type and confidence.
- Shows concern confidence bars.
- Shows routine recommendations and matched products.
- Links to the chat assistant.
- Includes a medical disclaimer.

**How it is supposed to work**

- Explain the model result in simple language.
- It is informational and not a diagnosis.

---

# 11. Analysis history and privacy

**Implemented**

- Paginated history with thumbnails and result summaries.
- Owner-only access to result data and images.
- Permanent deletion removes both database data and the image file.

**Current limitation**

- The page lists old analyses but does not compare them.
- Progress charts and before/after tracking are not implemented.

---

# 12. Product recommendations

**Implemented**

- Products are matched to skin type or detected concerns.
- Only active products are recommended.
- Results are limited to six and sorted by name.

**How it is supposed to work**

- Give relevant product options beside an analysis.
- Matching is rule-based metadata filtering, not AI ranking.

---

# 13. AI chat assistant

**Implemented**

- Create, list, open, and delete conversations.
- Save user and assistant messages.
- Use the first question as the conversation title.
- Send up to 20 recent messages to the AI client.
- Include the latest skin analysis as user context.

**How it works now**

- The mock assistant returns a fixed demo-style answer.
- It repeats the question and may mention the latest skin type.

**How it is supposed to work later**

- An external LLM should answer using history and skin context.
- The Python/LLM service is not implemented here.

---

# 14. Community forum

**Implemented**

- Search and paginated post list.
- Create, read, edit, and delete posts.
- Add and delete comments.
- Toggle likes with live counters.
- Authors control their own content; admins can delete it.

**How it is supposed to work**

- Users share routines and experiences.
- Public read APIs exist, but the current forum web page requires login.
- Comment editing exists in the backend but has no frontend action.

---

# 15. Reporting and moderation

**Implemented**

- Report a post or comment with a reason.
- Prevent duplicate open reports from the same user.
- Admin can dismiss, resolve, or resolve and hide content.
- Hidden content is removed from normal public views.
- Authors and admins can still see hidden posts.

**How it is supposed to work**

- Give the community a simple safety workflow.
- Closing one report also closes other open reports for the same content.

---

# 16. Product catalog

**Implemented**

- Fourteen starter products are added on an empty database.
- Search by product name or brand.
- Filter by skin type, concern, and category.
- Show ingredients, suitability tags, image, and external product link.
- Inactive products are excluded from the normal list.

**How it is supposed to work**

- Act as a curated catalog, not a shop.
- There is no cart, checkout, stock, or price management.

---

# 17. User profile

**Implemented**

- Edit display name and avatar URL.
- Change the password after confirming the current password.
- Google users can set a local password.
- Logout clears the token and cached frontend data.

**Current limitation**

- Users cannot delete their own account.
- Avatars are external URLs; image upload is not implemented.

---

# 18. Admin overview

**Implemented**

- Counts for users, admins, analyses, posts, comments, and reports.
- Counts for hidden posts.
- Distribution of detected skin types and concerns.

**How it is supposed to work**

- Give moderators a simple operational snapshot.
- Values are live database totals, not historical analytics.

---

# 19. Admin user management

**Implemented**

- Search and paginate users.
- Promote or demote administrators.
- Block or unblock accounts.
- Delete a user and their related data.
- Prevent an admin from demoting, blocking, or deleting themselves.

**How it is supposed to work**

- Role and block changes take effect on the next API request.
- User deletion also removes stored analysis images.

---

# 20. Admin content and reports

**Implemented**

- Filter posts and comments by visibility.
- Hide, restore, or permanently delete content.
- View reported content and its author.
- Resolve or dismiss reports.

**How it is supposed to work**

- Moderators can act from reports or directly from content lists.
- Comment counters are updated when comments are hidden or restored.

---

# 21. Admin product management

**Implemented**

- Create, edit, search, and delete products.
- Set category, description, ingredients, URLs, and active state.
- Assign supported skin types and targeted concerns.

**How it is supposed to work**

- Active products appear in the catalog and recommendations.
- Inactive products remain manageable by admins.

---

# 22. Data and storage

**Implemented**

- Flyway creates the complete relational schema.
- PostgreSQL stores users, analyses, chats, forum data, reports, and products.
- Analysis images are stored on disk, outside the database.
- Database relationships use cascade cleanup where appropriate.
- Docker Compose provides PostgreSQL and an optional backend container.

**Current limitation**

- Docker Compose does not include the frontend or an AI service.
- Production backups and cloud object storage are not configured.

---

# 23. API and developer support

**Implemented**

- REST API with 49 mapped routes in the running test application.
- Swagger UI and OpenAPI documentation.
- Health endpoint.
- Environment variables for database, JWT, OAuth, storage, CORS, and AI mode.
- Development proxy from Vite to the backend.

**How it is supposed to work**

- Frontend talks only to the Java API.
- Java can switch from mock AI to an HTTP AI service without changing the UI.

---

# 24. Validation result

**Passed**

- Frontend TypeScript and production build.
- 15 backend flow tests on H2.
- Covered flows: auth, profile, analysis, image privacy, chat, products, forum, reports, and admin.

**Environment-limited check**

- The embedded PostgreSQL schema test could not start its local server here.
- The failure was startup timeout/connection refusal, not an assertion failure.
- Real Google OAuth and a real AI service were not available to test.

---

# 25. What is not implemented

- Trained skin-analysis model.
- Python/FastAPI AI service.
- Real LLM chatbot integration.
- Analysis comparison and progress charts.
- Email verification and password recovery.
- Self-service account deletion.
- Frontend automated tests and CI pipeline.
- Full production deployment configuration.
- Frontend and AI containers in Docker Compose.

---

# 26. Final assessment

**Strong parts**

- Complete end-to-end application structure.
- Good ownership checks, roles, moderation, validation, and cleanup.
- Frontend and backend are connected across all main screens.

**Main gap**

- The central AI promise is still a demo.

**Best description today**

> A working skincare community and tracking MVP with simulated AI analysis and chat, ready to integrate with a real AI service.

---

# Code map

- UI routes: `frontend/src/App.tsx`
- API calls: `frontend/src/api/endpoints.ts`
- Authentication: `backend/src/main/java/com/skincareai/auth`
- Analysis: `backend/src/main/java/com/skincareai/analysis`
- AI clients: `backend/src/main/java/com/skincareai/ai`
- Chat: `backend/src/main/java/com/skincareai/chat`
- Forum: `backend/src/main/java/com/skincareai/forum`
- Products: `backend/src/main/java/com/skincareai/product`
- Admin: `backend/src/main/java/com/skincareai/admin`
- Database schema: `backend/src/main/resources/db/migration/V1__init_schema.sql`

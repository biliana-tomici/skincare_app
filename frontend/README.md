# SkinCare AI — Frontend (React)

React 19 + Vite + TypeScript client for the Lumière skincare app: landing page, local/Google login, AI skin
analysis, chat assistant, forum, product catalog and admin panel. UI language: Romanian.

## Running locally

Start the backend first (see [`../backend/README.md`](../backend/README.md)), then:

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

In development the Vite server proxies `/api`, `/oauth2/authorization` and `/login/oauth2` to the backend, so the
browser only needs port 5173. With the proxy, the Google redirect URI is
`http://localhost:5173/login/oauth2/code/google`.

| Variable | Default |
|---|---|
| `BACKEND_URL` | `http://localhost:8080` — proxy target (dev server only) |
| `VITE_API_URL` | empty (same origin); set it to call the backend directly, e.g. in a production build |

Default admin account: `admin@skincare.local` / `Admin123!`.

## Scripts
- `npm run build` — type-check and production build into `dist/`
- `npm run lint` — oxlint

## Structure
```
src/
├── api/         fetch client (JWT in localStorage), endpoints, DTO types
├── auth/        AuthContext (login, register, Google callback)
├── components/  layout, UI primitives, forum/skin widgets
├── lib/         labels (RO), formatting helpers
├── pages/       landing, auth, dashboard, analysis, chat, forum, products, profile, admin/
└── styles/      global.css — design system (tokens, components, layouts)
```

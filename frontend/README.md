# Bankly Frontend

The React client for **Bankly**, a full-stack bank management system. It gives customers a dashboard for their accounts and transfers, and gives administrators tools to manage customers, accounts, bank branches, and teller operations.

Built with **React 19**, **TypeScript**, **Vite**, **TanStack Query**, **React Hook Form**, **Zod**, and **React Router**.

## Features

### Customer workspace
- Register, sign in, and restore a session using rotating refresh tokens
- Dashboard with total balance, monthly credits/debits, and recent transactions
- Open savings, current, or fixed deposit accounts at active bank branches
- View account details, deposit and withdraw funds, and close accounts
- Paginated account statement with date range filters
- Transfer money between Bankly accounts with idempotency keys
- Manage saved beneficiaries (add, edit, remove) and reuse them while transferring
- Update profile details and change password
- Fully responsive layout with a mobile bottom navigation bar

### Admin workspace
- Institution overview: customers, accounts, deposits, and today's activity
- Customer directory with search, pagination, status control, and role changes
- Account register with status/product filters and freeze/close controls
- Bank branch management: add, edit, deactivate, and delete branches
- Teller desk to post deposits, withdrawals, and transfers for customers
- Audit trail of recent transactions

### Engineering
- Typed API client with automatic access-token refresh on `401`
- Centralized query keys and cached server state via TanStack Query
- Form validation with Zod schemas shared by all forms
- Server-side field errors mapped onto the matching form fields
- Friendly loading, empty, error, and confirmation states
- Error boundary for unexpected UI failures
- Component and utility tests with Vitest and Testing Library

## Project structure

```text
frontend/
├── src/
│   ├── api/           # Fetch client, auth API, banking/admin API helpers
│   ├── auth/          # Auth provider, context, refresh-token storage
│   ├── components/    # Layouts, guards, shared UI components
│   ├── lib/           # Formatting, validation schemas, query keys/client
│   ├── pages/         # Customer pages
│   │   └── admin/     # Admin pages
│   ├── styles/        # Extra page-level styles
│   ├── test/          # Vitest setup
│   ├── types/         # Shared TypeScript API types
│   ├── App.tsx        # Route definitions
│   └── main.tsx       # App entry point
├── nginx.conf         # Production reverse-proxy config
├── vite.config.ts     # Dev proxy + Vitest config
└── package.json
```

## Run locally

Prerequisites: Node.js 20+ and the Spring Boot backend running at `http://localhost:8080`.

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. In development, Vite proxies API routes (`/auth`, `/account`, `/bank`, `/transactions`, `/beneficiaries`, `/dashboard`, `/admin`, etc.) to the backend.

### Demo accounts

Seeded by the backend on first start:

| Role | Email | Password |
|---|---|---|
| Admin | `admin@bankly.local` | `Admin@12345` |
| Customer | Register from the sign-up page | — |

### Environment variables

Copy `.env.example` to `.env.local` when you need a separate backend host:

```env
VITE_API_BASE_URL=https://your-backend-domain
```

Leave it empty to use the Vite dev proxy or the Nginx reverse proxy.

## Scripts

| Command | Description |
|---|---|
| `npm run dev` | Start the Vite development server |
| `npm run build` | Build the production bundle (`dist/`) |
| `npm run preview` | Preview the production build locally |
| `npm run typecheck` | Run TypeScript checks |
| `npm run lint` | Lint source files with Oxlint |
| `npm test` | Run the Vitest suite once |
| `npm run test:watch` | Run tests in watch mode |
| `npm run coverage` | Generate a test coverage report |

## Production build

```powershell
npm run build
```

The `Dockerfile` builds the app and serves it with Nginx. `nginx.conf` proxies API routes to the `app` service on port `8080` and falls back to `index.html` for client-side routes.

To run the frontend together with the backend and PostgreSQL in one step:

```powershell
cd ../backend
docker compose up --build
```

Then open http://localhost:3000 (or override host ports with `FRONTEND_PORT`, `BACKEND_PORT`, and `POSTGRES_PORT`).

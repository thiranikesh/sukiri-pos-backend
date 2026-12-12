# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project layout

Sukiri Hotel POS is a restaurant point-of-sale system. Its prices are in Rs. and it uses the Asia/Colombo time zone. The project is split into three sibling folders under `sukiri-hotel-pos/`, opened together through `sukiri-pos/sukiri-pos.code-workspace`:

| Folder | What | Git |
|---|---|---|
| `sukiri-pos/` | React 19 + Vite frontend (JavaScript/JSX, not TypeScript) | own repo (`sukiri-pos-frontend`) |
| `sukiri_pos/` | Spring Boot 4.2 / Java 17 backend, Maven, WAR packaging, MySQL | own repo |
| `docs/` | `spec.md` (functional spec) and `architecture.md` (structure and conventions) | not in a repo |

The two code folders are **separate git repositories**. Run git commands inside the right one.

**Read `../docs/spec.md` and `../docs/architecture.md` before implementing anything.** They are the source of truth for features, business rules, the data model, REST endpoints, folder and package structure, and conventions. Both projects are still close to their fresh templates, so most of the structure described there does not exist yet. Follow the build order in architecture.md §7.

## Git workflow

- `main` and `development` are long-lived branches. Never commit directly to either of them.
- For every new feature, create a branch from an up-to-date `development`:
  ```
  git checkout development
  git pull origin development
  git checkout -b feature/<short-kebab-name>      # e.g. feature/pos-orders, feature/item-crud
  ```
- Open pull requests into `development`, not `main`.
- When a feature touches both the frontend and the backend, use the same branch name in both repos.

## Commands

Frontend (`sukiri-pos/`):
- `npm run dev`: Vite dev server on http://localhost:5173
- `npm run build` / `npm run preview`
- `npm run lint`: ESLint flat config (react-hooks, react-refresh)
- No test runner is configured yet (Vitest is optional per architecture.md §5)

Backend (`sukiri_pos/`, on Windows use `mvnw.cmd` instead of `./mvnw`):
- `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`: API on :8080, base path `/api`
- `./mvnw clean package`: builds `target/sukiri_pos-0.0.1-SNAPSHOT.war`
- `./mvnw test`: all tests. To run a single test: `./mvnw test -Dtest=ClassName#methodName`
- The app needs MySQL. Database settings come from the `DB_URL`/`DB_USERNAME`/`DB_PASSWORD` environment variables or a git-ignored `application-local.properties`. `JWT_SECRET` must be set.

## Architecture essentials

These rules apply across the whole codebase. The details are in architecture.md.

**Backend:** base package `lk.acpt.pos.sukiri_pos`.
- Layers: `controller → service` (interface) `→ service.impl → repository → entity`. Controllers accept and return DTOs only. Entities never leave the service layer.
- Entity ↔ DTO mapping uses ModelMapper and is done only in service impls. Lombok is used, but never `@Data` on entities.
- Errors: custom exceptions in `exception/` are turned by `GlobalExceptionHandler` into the `ErrorResponse` JSON from spec §7.3 (`status`, `error`, `message`, `fieldErrors[]`). Controllers do not catch exceptions.
- Security: stateless JWT (`security/`), roles `ADMIN` and `CASHIER`. URL-level rules are in `SecurityConfig`. Rules that depend on data (e.g. a cashier may cancel an order only if no KOT was printed) are checked in services. CORS allows the Vite origin through a `CorsConfigurationSource` bean.
- Schema: `spring.jpa.hibernate.ddl-auto=update`, with no migration tool.

**Money and history:**
- All money is `BigDecimal`, scale 2, rounded HALF_UP, stored as `DECIMAL(12,2)`.
- The backend recalculates every order total (spec §6.1) and ignores totals sent by the client.
- Order lines copy the item's `unit_price`/`unit_cost` when added, and orders copy the tax and service charge rates when created. This keeps past bills and reports unchanged when prices or settings change.
- Reports count only `PAID` orders, grouped by their `paidAt` time. Weekly and monthly reports are **rolling** periods (last 7 / last 30 days).

**Frontend:**
- shadcn/ui (with `tsx: false`) + Tailwind v4. Style only with Tailwind utility classes. The one exception is `print.css`, which holds the 80mm receipt `@page` rules.
- Use the `@/` alias for `src/` imports.
- All HTTP calls go through `src/api/axiosClient.js` and one API file per module. Pages never call axios directly.
- Forms use React Hook Form + Zod with the shadcn `Form` component. Server `fieldErrors` are mapped onto the form with `setError`.
- Global state is React Context only (`AuthContext`, `SettingsContext`). The POS order shown on screen is always replaced by the server's response after each change.
- Folder split: `components/ui` holds shadcn-generated code only. `components/common` holds reusable components. `pages/<module>/` holds route pages, with their page-only subcomponents in `pages/<module>/components/`.

## Repo-specific rules

<!-- Add rules that apply only to this repository below. -->

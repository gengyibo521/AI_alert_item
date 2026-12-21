# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

青盾 AI 校园霸凌智能预警系统 (campus bullying AI alert system). Three parts, all under `ai_alert_boot/` (the git repo root):

- **`ai_alert_v1/`** — Spring Boot 3.5 / Java 21 backend (port **8080**)
- **`ai_alert_vue3/`** — Vue 3 + Vite + Element Plus admin frontend (dev port **5174**)
- **`ai_alert_v1/src/main/resources/static/device-simulator.html`** — hardware device simulator (fake mic/camera/intercom talking to the backend). Served by the backend itself at `http://localhost:8080/device-simulator.html`.

The loose `.txt` files at the repo root (`项目总览.txt`, `项目前端.txt`, `项目草稿.txt`) are Chinese architecture docs / project notes; `项目总览.txt` contains a detailed front/back-end module breakdown worth reading before large changes.

## Commands

### Backend (`ai_alert_boot/ai_alert_v1/`)

No Maven wrapper is checked in (only `.mvn/wrapper/maven-wrapper.properties`), so use a system `mvn`.

```bash
mvn spring-boot:run          # run on :8080
mvn clean package            # build target/ai_alert_v1-0.0.1-SNAPSHOT.jar
mvn test                     # run all tests
mvn -Dtest=AiRecognitionServiceTest test   # single test class
```

Running requires: MySQL 8 with database `ai_alert_db` (schema in `src/main/resources/db/init_database.sql`), Redis on `localhost:6379`, and FFmpeg (path configured in `application.yaml` under `ffmpeg.path`).

API docs: Knife4j at `http://localhost:8080/doc.html` (group "AI告警系统", scans `com.gengyibo.controller`).

### Frontend (`ai_alert_boot/ai_alert_vue3/`)

Requires Node ^20.19.0 || >=22.12.0.

```bash
npm install
npm run dev        # vite dev server on :5174, proxies /api -> localhost:8080
npm run build
npm run lint       # run-s: oxlint --fix, then eslint --fix --cache
npm run format     # prettier --write src/
```

## Database Change Convention (important)

Per `项目草稿.txt`: schema changes MUST be applied to `src/main/resources/db/init_database.sql` (the full structure of record) **and** the incremental CREATE/ALTER statements must be given to the user separately (appended to `src/main/resources/db/database_changes.sql`) so they only execute the delta. Never ask the user to re-run the whole init script.

## Architecture

### Backend (`com.gengyibo`)

Layering: `controller/` (13 REST controllers) → `service/` interfaces split into `service/ai/`, `service/alert/`, `service/system/`, `service/report/` with implementations in `service/impl/` → `mapper/` (MyBatis-Plus) → MySQL. `dao/entity` (tables), `dao/dto` (requests), `dao/vo` (responses, incl. the `Result` wrapper every endpoint returns — the frontend response interceptor unwraps it and checks `code`, treating 401 as "redirect to login").

Key cross-cutting pieces:
- **Auth**: JWT (jjwt) via `utils/JwtUtil`; `common/AuthInterceptor` validates the Bearer token and puts the user into `utils/UserContext` (ThreadLocal) — services read the current user from there, not from method params. `config/WebMvcConfig` sets which paths are intercepted.
- **WebSocket** (`websocket/`): two endpoints — `AlertWebSocketHandler` (`/ws/alert/{token}`, pushes new alerts/notifications to browser users) and `DeviceWebSocketHandler` (server→device commands, e.g. "start recording video", "play intervention audio"). Alert detection results flow to devices through this.
- **AI pipeline** (`service/ai/`, DashScope/Alibaba Cloud):
  - Audio path: device uploads audio → `AsrService` (qwen3-asr-flash) → `LlmService` (qwen-plus) semantic bullying judgment → alert event → device told to record video via WebSocket → teachers/security notified.
  - Video path: `VideoRecognitionServiceImpl` extracts key frames with `utils/FFmpegUtils` → qwen-vl-max multimodal analysis.
  - Face matching: `FaceRecognitionServiceImpl` → frames uploaded to OSS → Alibaba facebody `SearchFace` → matched students written into the alert's involved-students JSON (deduped, keeping highest confidence).
  - Auto-grading: AI confidence ≥0.9 → severity 3 (high), <0.7 → 1 (low), else 2 (mid), then LLM second-pass semantic adjustment.
- **Files**: uploads (audio/video/reports/face photos/temp frames) land in `./uploads/...` **relative to the working directory the jar runs from** — in practice `ai_alert_boot/uploads/`. Do not run the backend from a different cwd expecting to find them.
- **Roles**: `admin` / `teacher` / `security`, enforced both by backend interceptors and frontend router guards.

### Frontend (`src/`)

- `api/request.js` — single Axios instance, `baseURL=/api`, attaches `Authorization: Bearer <token>` from the Pinia user store, unwraps `res.data` (so API functions return the payload directly). One module per backend domain under `src/api/`, re-exported from `api/index.js`.
- `router/index.js` — 12 routes + navigation guard chain: token check → fetch user info → role check. `stores/user.js` (Pinia) owns token (persisted in localStorage) and userInfo, and connects the WebSocket (`/ws/alert/{token}`) on login.
- `utils/websocket.js` — `WebSocketClient` class with auto-reconnect (5×/3s), 30s heartbeat, and on/off/emit; Home/Dashboard/Notification views all subscribe to live alert pushes.
- `constants/index.js` — the canonical enum maps (event type, severity, alert status, device type, role, notification status) — always add new codes here rather than hardcoding strings in views.
- Views use Composition API with `<script setup>`; audio recording (MediaRecorder) lives in AlertListView and InterventionView.

## Known Issues / Caveats

- `application.yaml` contains hardcoded Alibaba Cloud AK/SK and a DashScope API key (the API key falls back to `${DASHSCOPE_API_KEY:...}` — prefer the env var). `dashscope.api-key` is the only one env-overridable today.
- `sys_user` passwords are stored in plaintext — no hashing (noted in `项目总览.txt`; flagged for the school-assignment context, don't silently "fix" the scheme without being asked).
- Backend dev runs through IntelliJ (`.idea/` present); the compiled jar and `target/` exist in-tree.

# AGENTS.md

青盾 AI campus-bullying alert system. The git repo root is `ai_alert_boot/` (the workspace root is one level up and is NOT a git repo). Three parts:

- `ai_alert_boot/ai_alert_v1/` — Spring Boot 3.5 / Java 21 backend, port 8080
- `ai_alert_boot/ai_alert_vue3/` — Vue 3 + Vite + Element Plus admin frontend, dev port 5174
- `ai_alert_v1/src/main/resources/static/device-simulator.html` — fake-device simulator served by the backend at `http://localhost:8080/device-simulator.html`

Chinese architecture docs (`项目总览.txt`, `项目前端.txt`, `项目草稿.txt`) live in the workspace-root `项目文档/` folder (NOT in the git repo). Read `项目总览.txt` before large changes.

## Commands

Backend (cwd `ai_alert_boot/ai_alert_v1/`; no Maven wrapper checked in — use system `mvn`):

```bash
mvn spring-boot:run                        # :8080
mvn -Dtest=AiRecognitionServiceTest test   # single test class
mvn clean package                          # target/ai_alert_v1-0.0.1-SNAPSHOT.jar
```

Backend run prerequisites: MySQL 8 with db `ai_alert_db` (schema: `src/main/resources/db/init_database.sql`), Redis on `localhost:6379`, FFmpeg (hardcoded Windows path in `application.yaml` under `ffmpeg.path` — adjust if the machine differs). Knife4j API docs: `http://localhost:8080/doc.html` (scans `com.gengyibo.controller`).

Frontend (cwd `ai_alert_boot/ai_alert_vue3/`, Node ^20.19.0 || >=22.12.0):

```bash
npm run dev      # :5174, proxies /api -> localhost:8080
npm run lint     # oxlint --fix then eslint --fix --cache (both auto-fix)
npm run format   # prettier --write src/
```

No CI workflows exist.

## Database change convention (important)

Schema changes MUST go to `src/main/resources/db/init_database.sql` (full structure of record) AND the incremental CREATE/ALTER statements must be appended to `src/main/resources/db/database_changes.sql` so the user only executes the delta. Never ask the user to re-run the whole init script.

## Architecture notes that aren't obvious from filenames

Backend (`com.gengyibo`): `controller/` → `service/` interfaces split into `service/ai|alert|system|report` (impls in `service/impl/`) → `mapper/` (MyBatis-Plus) → MySQL. Entities/DTOs/VOs in `dao/`. Every endpoint returns the `Result` wrapper, which the frontend Axios interceptor unwraps and checks for `code` (401 → redirect to login).

- Auth: JWT via `utils/JwtUtil`; `common/AuthInterceptor` puts the current user into `utils/UserContext` (ThreadLocal) — services read it from there, not method params. Interception paths configured in `config/WebMvcConfig`. Roles: `admin` / `teacher` / `security`, also enforced by frontend router guards.
- WebSocket (`websocket/`): two endpoints — `AlertWebSocketHandler` (`/ws/alert/{token}`, pushes alerts to browsers) and `DeviceWebSocketHandler` (server→device commands like "start recording" / "play intervention audio"). Detection results reach devices through this.
- AI pipeline (`service/ai/`, DashScope/Alibaba Cloud): audio → `AsrService` (qwen3-asr-flash) → `LlmService` (qwen-plus) judgment → alert → WebSocket command to record video → notify teachers/security. Video: `VideoRecognitionServiceImpl` extracts keyframes via `utils/FFmpegUtils` → qwen-vl-max. Face match: frames → OSS → Alibaba `SearchFace` → matched students into the alert's involved-students JSON (dedup, keep highest confidence). Auto-grading: confidence ≥0.9 → severity 3, <0.7 → 1, else 2, then LLM second-pass adjustment.
- Uploaded files land in `./uploads/...` relative to the jar's working directory (in practice `ai_alert_boot/uploads/`). Don't run the backend from a different cwd.

Frontend (`ai_alert_vue3/src/`): single Axios instance in `api/request.js` (`baseURL=/api`, attaches Bearer token from the Pinia store, unwraps `res.data` — so API functions return payloads directly); one module per backend domain under `src/api/`, re-exported from `api/index.js`. `stores/user.js` owns the token (localStorage) and connects the alert WebSocket on login. `utils/websocket.js` is a `WebSocketClient` class (auto-reconnect 5×/3s, 30s heartbeat). Views are `<script setup>` Composition API; MediaRecorder audio recording lives in AlertListView and InterventionView.

**Enum codes go in `constants/index.js`** (event type, severity, alert status, device type, role, notification status) — never hardcode status strings in views.

## Caveats

- `application.yaml` has a hardcoded Alibaba Cloud AK/SK and DashScope key; only `dashscope.api-key` is env-overridable (`${DASHSCOPE_API_KEY:...}` — prefer the env var).
- `sys_user` passwords are stored in plaintext by design for this school assignment — don't silently "fix" the scheme without being asked.
- Backend dev normally runs through IntelliJ (`.idea/` present); compiled jar and `target/` exist in-tree.

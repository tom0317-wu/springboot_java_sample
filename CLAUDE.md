# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Purpose

Two **independent** Maven projects used as **教育訓練教材** (training materials) for engineers new to Spring Boot / JSP. Every change must keep things **simple, well-commented in 中文, and beginner-friendly** — do not introduce advanced patterns, reactive code, Kotlin DSLs, or framework magic. Add JavaDoc to classes and inline `// 中文註解` to non-obvious logic.

## Repository Layout

```
witsClassSample1/
├── apache-tomcat-11.0.22/    # Bundled Tomcat for system B (port edited to 8082)
├── system-a-springboot/      # System A: Spring Boot 3.4 REST API → jar
├── system-b-jsp/             # System B: JSP + Servlet UI → war (deploys into the tomcat above)
└── docs/                     # Authoritative documentation — read before non-trivial changes
    ├── README.md             # Overview + startup order
    ├── SYSTEM-A.md           # System A deep dive
    ├── SYSTEM-B.md           # System B deep dive
    ├── TRAINING-NOTES.md     # Instructor pacing / FAQ / extension exercises
    └── TEST-REPORT-*.md      # Cross-test results and post-fix verification
```

The two projects are **not** a multi-module build. Run Maven inside each directory separately.

## Environment Prereqs

- JDK 22 (`C:\Programs\jdk-22.0.1`), Maven 3.9.7 (`C:\Programs\apache-maven-3.9.7`)
- Local MySQL on `localhost:3306`, user `root` / password `11111111`, schema `world` with `city` table populated
- Tomcat lives at `apache-tomcat-11.0.22/`; `conf/server.xml` has been edited to listen on **8082** (backup at `server.xml.bak`)

## Common Commands

```bash
# --- System A (Spring Boot REST API, port 8080) ---
cd system-a-springboot
mvn -q clean package -DskipTests           # produces target/system-a-springboot-1.0.0.jar
java -jar target/system-a-springboot-1.0.0.jar
# Swagger UI:   http://localhost:8080/swagger-ui/index.html
# OpenAPI JSON: http://localhost:8080/v3/api-docs
# Login creds for the demo /api/auth/login: admin / admin123
# All /api/city/** endpoints require header  X-Auth-Token: demo-token-<anything>

# Switch profile (default is dev)
java -jar target/system-a-springboot-1.0.0.jar --spring.profiles.active=prod

# --- System B (JSP war on Tomcat, port 8082) ---
cd system-b-jsp
mvn -q clean package                       # produces target/system-b-jsp.war
cp target/system-b-jsp.war ../apache-tomcat-11.0.22/webapps/
cd ../apache-tomcat-11.0.22/bin
./startup.bat       # or catalina.bat run for foreground
./shutdown.bat
# Then open http://localhost:8082/system-b-jsp/  (login admin / admin123)
```

Run **system A first**, then system B — B calls A at `http://localhost:8080` via `ApiClient` (override with `-Dworldapi.base=...`).

There is no test suite; verify by running the apps and exercising the endpoints. See `docs/TEST-REPORT-A.md` / `TEST-REPORT-B.md` for the canonical curl-based smoke set.

## Architecture (big picture across both projects)

```
Browser  ──XHR──▶  Tomcat:8082 (System B war)  ──HttpClient──▶  JVM:8080 (System A jar)  ──MyBatis-Plus──▶  MySQL world.city
                  LoginServlet / CityServlet     ApiClient        Filter → Interceptor → AOP → Controller → Service
                  Session holds X-Auth-Token     forwards req
```

### System A request pipeline (order matters when debugging)
1. `filter/RequestLogFilter` — assigns an 8-char `traceId`, puts it in `MDC`, logs `>>>` in / `<<<` out + cost. Logback pattern `[%X{traceId}]` propagates it across every line of that request.
2. `interceptor/AuthInterceptor` — registered in `config/WebMvcConfig` for `/api/**` excluding `/api/auth/**` and Swagger paths; rejects requests whose `X-Auth-Token` header does not start with `demo-token-`.
3. `aop/TimingAspect` — `@Around("execution(* com.example.worldapi.controller..*(..))")`; logs `[TimingAspect] {Class}.{method} executed in NNms`.
4. Controller → Service → Mapper. **HTTP methods are intentionally split into separate Controller classes** (`CityGetController`, `CityPostController`, `CityPutController`, `CityPatchController`, `CityDeleteController`, plus `AuthController`) — keep that shape; do not consolidate.
5. Persistence shows **both** styles side-by-side: `CityMapper extends BaseMapper<City>` (MyBatis-Plus auto-CRUD) **and** a hand-written `selectByCountryCode` in `resources/mapper/CityMapper.xml`. Preserve both as teaching examples.
6. All responses wrap in `common/ApiResponse<T>` (`{code,message,data}`) and return `ResponseEntity<ApiResponse<T>>`. Exceptions flow through `exception/GlobalExceptionHandler` (`@RestControllerAdvice`) which converts `MethodArgumentNotValidException`, `BusinessException`, and `Exception` into the same shape.
7. `@Transactional` lives on `CityServiceImpl`. `demoRollback()` is a deliberate teaching method that inserts then throws — do not "fix" it.

Config split: `application.yml` (shared + `active: dev`), `application-dev.yml` (real MySQL, DEBUG), `application-prod.yml` (placeholders, INFO, Swagger disabled). Keep this three-file structure intact when touching config.

### System B flow
- `index.jsp` → redirects to `login.jsp`
- `login.jsp` posts JSON via **native `XMLHttpRequest`** (do not switch to fetch/jQuery — it's a teaching choice) to `LoginServlet` → `ApiClient.login()` → System A `/api/auth/login` → stores `token` + `username` in `HttpSession`
- `filter/LoginCheckFilter` guards `city.jsp` and `/city/*`; missing session token → redirect to `login.jsp`
- `filter/CorsFilter` handles preflight + CORS headers on `/*`
- `CityServlet` is mapped to `/city/*` and **overrides `service()`** (not just `doGet/doPost`) because `HttpServlet` has no `doPatch`; it pulls the token from session and calls `ApiClient.forward(method, path, token, body)`, returning A's status + body unchanged

### Cross-system contract (easy to break)
- System A wraps **every** response in `ApiResponse` → `{code, message, data}`. Anywhere in B that consumes A's body must strip the envelope:
  - Java side: `ApiClient.login()` reads `node.path("data").path("token")` — do not change.
  - JS side: `city.jsp`'s `ajax()` helper calls `unwrap(payload)` inside `onreadystatechange`, so every `render` / `onEdit` / etc. callback receives **unwrapped** business data. New callbacks should rely on this and not re-unwrap.
- `PATCH /api/city/{id}/population` only accepts a **JSON body** (`{"population": N}`). Query-string variants will fail. See JavaDoc on `CityPatchController.patchPopulation`.
- SpringDoc must stay at **2.7.0+** for Spring Boot 3.4 (2.6.0 throws `NoSuchMethodError: ControllerAdviceBean.<init>(Object)` on `/v3/api-docs`).

### city.jsp UX conventions
- After Create / PUT / PATCH / DELETE succeed, the callback calls `reloadKeepFilter()` so the table stays scoped to whatever `CountryCode` the user typed in the filter box. The "全部" button (`btnReload`) is the only path that clears the filter.
- After a successful Create (HTTP 2xx), `clearCreateForm()` blanks the four input fields; on failure the inputs are preserved so the user can fix and resubmit.
- When adding new mutating actions, follow the same `→ reloadKeepFilter()` pattern (and `clearXxxForm()` if a form is involved). Do not call bare `loadList()` from a mutation callback.

## When making changes

- Touching either project → rebuild and re-verify end-to-end by curl against both ports; the **test reports under `docs/` are the canonical case list**, not unit tests.
- Adding a controller endpoint in A → also add a Swagger `@Tag`/`@Operation` with 中文 description so it appears usefully in the UI students see.
- Adding new tables / CRUD targets → update `SYSTEM-A.md` and `SYSTEM-B.md` so the docs stay teach-ready.
- If you stop A or Tomcat, identify processes by command line (don't blanket-kill `java.exe` — the VS Code Java language server also runs as `java.exe`):
  ```powershell
  Get-CimInstance Win32_Process -Filter "Name='java.exe'" | ? { $_.CommandLine -like '*system-a-springboot*' } | % { Stop-Process -Id $_.ProcessId -Force }
  ```

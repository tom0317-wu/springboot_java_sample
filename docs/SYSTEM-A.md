# 系統 A：Spring Boot REST API

> 路徑：`system-a-springboot\`　／　Port：**8080**　／　打包：**jar**

---

## 1. 技術全覽

| 技術 | 版本 | 用途 | 對應檔案 |
|---|---|---|---|
| Spring Boot Starter | 3.4.1 | 應用骨架（內嵌 Tomcat 10） | `pom.xml` |
| Spring Web MVC | 3.4.x（含） | REST Controller | `controller/` |
| Spring Validation | 3.4.x（含） | JSR-380 表單驗證 | DTO + `@Valid` |
| Spring AOP | 3.4.x（含） | 切面計時 | `aop/TimingAspect.java` |
| MyBatis-Plus | 3.5.9 (+ jsqlparser) | ORM；BaseMapper + XML 兼用 | `mapper/`、`config/MybatisPlusConfig.java` |
| MySQL Connector/J | 9.x | JDBC | `pom.xml` |
| SpringDoc OpenAPI | **2.7.0** | Swagger UI（含 X-Auth-Token 全域 header） | `config/SwaggerConfig.java` |
| Lombok | 1.18+ | `@Data` / `@Slf4j` / `@RequiredArgsConstructor` | 各 entity / service |
| Logback + MDC | starter 內建 | 結構化 log + traceId | `resources/logback-spring.xml` |

---

## 2. 目錄與職責

```
src/main/java/com/example/worldapi/
├── WorldApiApplication.java         # main()；@MapperScan
├── config/
│   ├── SwaggerConfig.java           # OpenAPI bean、全域 X-Auth-Token header
│   ├── WebMvcConfig.java            # 註冊 AuthInterceptor，排除 /api/auth/**
│   ├── CorsConfig.java              # CORS 範例（教學）
│   └── MybatisPlusConfig.java       # 分頁 Interceptor
├── controller/                      # ★ 5 種 HTTP method 各一個 Controller
│   ├── CityGetController            # GET 列表/單筆
│   ├── CityPostController           # POST 新增
│   ├── CityPutController            # PUT 整筆覆寫
│   ├── CityPatchController          # PATCH 部分更新（人口）
│   ├── CityDeleteController         # DELETE
│   └── AuthController               # POST /api/auth/login（給 B 系統呼叫）
├── service/
│   ├── CityService.java             # 介面
│   └── impl/CityServiceImpl.java    # @Transactional；含 demoRollback() 示範交易回滾
├── mapper/
│   └── CityMapper.java              # extends BaseMapper<City> + 自訂 selectByCountryCode
├── entity/City.java                 # @TableName("city") + @TableId AUTO
├── dto/
│   ├── CityCreateDTO / CityUpdateDTO / PopulationPatchDTO   # @Valid 來源
│   └── LoginDTO
├── common/
│   ├── ApiResponse<T>               # 統一回傳格式 {code, message, data}
│   └── ResultCode                   # 0/400/401/404/500
├── exception/
│   ├── BusinessException
│   └── GlobalExceptionHandler       # @RestControllerAdvice 攔截各種例外
├── filter/RequestLogFilter.java     # 產生 traceId → MDC，記 in/out + 耗時
├── interceptor/AuthInterceptor.java # 檢查 X-Auth-Token header
└── aop/TimingAspect.java            # @Around 所有 controller method，印耗時
src/main/resources/
├── application.yml                  # 共用 + 預設 active=dev
├── application-dev.yml              # 本機 MySQL、DEBUG log
├── application-prod.yml             # ${DB_URL} 預留、INFO log、關 Swagger
├── logback-spring.xml               # pattern 含 [%X{traceId}]
└── mapper/CityMapper.xml            # 自訂 selectByCountryCode
```

---

## 3. API 端點清單

| Method | Path | 說明 | 需 X-Auth-Token | 範例 body |
|---|---|---|:-:|---|
| POST | `/api/auth/login` | 登入取 token（admin/admin123） | ✗ | `{"username":"admin","password":"admin123"}` |
| GET | `/api/city` | 列出全部，可選 `?country=USA` 走 XML SQL | ✓ | — |
| GET | `/api/city/{id}` | 依 ID 查 | ✓ | — |
| POST | `/api/city` | 新增 | ✓ | `{"name":"X","countryCode":"USA","district":"D","population":1}` |
| PUT | `/api/city/{id}` | 整筆覆寫 | ✓ | 同 POST |
| PATCH | `/api/city/{id}/population` | **只能用 JSON body** | ✓ | `{"population":99999}` |
| DELETE | `/api/city/{id}` | 刪除（回 204） | ✓ | — |

統一回傳：
```json
{ "code": 0, "message": "成功", "data": { ... } }
```
失敗時 `code != 0` 且帶相對應 HTTP status。

---

## 4. 操作方式

### 4.1 用 Swagger UI（推薦給新人）
1. 瀏覽 http://localhost:8080/swagger-ui/index.html
2. 先打 `POST /api/auth/login`，把回傳的 `data.token` 複製
3. 點右上角 **Authorize**，貼到 `X-Auth-Token` 欄
4. 之後操作 city 端點都會自動帶 header

### 4.2 用 curl
```bash
# 登入
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}' | jq -r .data.token)

# 查 USA 城市（走 mapper.xml）
curl -H "X-Auth-Token: $TOKEN" "http://localhost:8080/api/city?country=USA"

# 新增
curl -X POST http://localhost:8080/api/city \
  -H "Content-Type: application/json" -H "X-Auth-Token: $TOKEN" \
  -d '{"name":"Demo","countryCode":"USA","district":"DC","population":100}'

# 改人口（PATCH 一定用 JSON body）
curl -X PATCH http://localhost:8080/api/city/4080/population \
  -H "Content-Type: application/json" -H "X-Auth-Token: $TOKEN" \
  -d '{"population":99999}'
```

---

## 5. 三大切面元件對照

| 元件 | 註冊方式 | 攔截範圍 | 在系統 A 內做的事 | 講師可示範的擴充 |
|---|---|---|---|---|
| **Filter** (`RequestLogFilter`) | `@Component` + `@Order(1)` | 所有 request（Servlet 層級） | 產生 8 碼 traceId 放進 MDC、印 `>>> METHOD URI` 與 `<<< status=NN cost=NNms` | 加 IP 白名單、加 request body 紀錄 |
| **Interceptor** (`AuthInterceptor`) | `WebMvcConfig.addInterceptors` | `/api/**` 但排除 `/api/auth/**` | 檢查 Header `X-Auth-Token` 是否以 `demo-token-` 開頭，否則 401 | 換成 JWT 驗證、權限 RBAC |
| **AOP** (`TimingAspect`) | `@Aspect` + `@Around` | `execution(* com.example.worldapi.controller..*(..))` | 計算每個 controller method 耗時 → `[TimingAspect] {class}.{method} executed in NNms` | 同樣的 pattern 可量 service 層、加 method 入參/回傳的 debug log |

執行順序：**Filter → Interceptor → AOP → Controller method → AOP → Interceptor → Filter**（教學重點：三者層級不同，責任也不同）。

---

## 6. 例外與驗證

- DTO 用 JSR-380：`@NotBlank`、`@Size(min=3, max=3)`、`@Min(0)` 等
- Controller method 加 `@Valid`
- `GlobalExceptionHandler` 統一處理：
  - `MethodArgumentNotValidException` → 400（取第一個欄位錯誤訊息）
  - `BusinessException` → 用其內 code（401/404 等）
  - `Exception` → 500 + log.error 完整 stacktrace
- 全部包成 `ApiResponse.fail(code, msg)` 回出去

---

## 7. 多環境設定

| 檔案 | 用途 | 重點不同 |
|---|---|---|
| `application.yml` | 共用 | `spring.profiles.active: dev`、`server.port: 8080`、`springdoc.swagger-ui.path` |
| `application-dev.yml` | 本機開發 | MySQL 連線寫死、`logging.level.com.example.worldapi: DEBUG` |
| `application-prod.yml` | 部署用 | `${DB_URL:...}` 環境變數、log INFO、**關閉 Swagger UI / api-docs** |

切換：`java -jar xxx.jar --spring.profiles.active=prod` 或設 `SPRING_PROFILES_ACTIVE=prod`。

---

## 8. 交易控制示範

`CityServiceImpl.demoRollback()` 範例：先 `insert` 一筆 city，再 `throw new RuntimeException("故意觸發 rollback")`。
因為標了 `@Transactional`，整筆 insert 會回滾，DB 不會留資料。
新人可以對照標 `@Transactional` 與不標的差別，理解 Spring 預設只對 unchecked exception 回滾。

---

## 9. 常見錯誤排除

| 現象 | 可能原因 |
|---|---|
| 啟動 `Communications link failure` | MySQL 未啟動或密碼不對 |
| `/v3/api-docs` 500 `NoSuchMethodError ControllerAdviceBean` | SpringDoc 與 Spring Boot 版本不合（本專案已使用 SpringDoc 2.7.0 對 SB 3.4） |
| 全部 API 都 401 | 忘記帶 `X-Auth-Token`；或 token 字首不是 `demo-token-` |
| Swagger 上打 API 401 | 沒按 Authorize 帶 token |
| PATCH 失敗 | 用 query string 而非 JSON body（看 `CityPatchController` JavaDoc） |

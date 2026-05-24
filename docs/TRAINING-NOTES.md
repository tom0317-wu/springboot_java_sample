# 講師教學筆記

> 給帶課的人用：教學節奏、常被問到的問題、可以延伸的練習。

---

## 建議節奏（半天 × 2）

### Day 1 — 系統 A（後端）
| 時段 | 主題 | 對應檔案 |
|---|---|---|
| 30m | Spring Boot 起手式：starter parent、main class、application.yml 三段式 | `WorldApiApplication.java`、`application*.yml` |
| 30m | Controller 五種 method 與 ResponseEntity | `controller/*Controller.java` |
| 45m | Service + MyBatis-Plus（BaseMapper vs XML） | `service/`、`mapper/`、`resources/mapper/CityMapper.xml` |
| 30m | DTO 驗證 + GlobalExceptionHandler 串接 | `dto/`、`exception/` |
| 45m | Filter / Interceptor / AOP 三件套 | `filter/`、`interceptor/`、`aop/` |
| 20m | Swagger UI 操作 + Profile 切換 | `config/SwaggerConfig.java`、`application-prod.yml` |

### Day 2 — 系統 B（前端 + 串接）
| 時段 | 主題 |
|---|---|
| 20m | war 與 jar 差別、Tomcat 結構 |
| 40m | JSP 內嵌 Java 與純 JS 的取捨；為何用原生 XHR |
| 40m | Servlet 三個 method（doGet/doPost/service for PATCH） |
| 40m | ApiClient 串接 + Session 維護 + LoginCheckFilter |
| 30m | CORS：何時會發生、preflight 是什麼 |
| 30m | 對著兩邊的 log 看一次完整鏈路（B → A → MySQL） |

---

## 教學重點與常見新人問題

### 1. 「為什麼 PATCH 不能用 query string？」
本專案 `CityPatchController` 用 `@RequestBody`，是現代 REST 慣例（PATCH 是部分更新，常用 JSON Patch / Merge Patch）。
要讓學生看 Swagger 點 Try it Out，會自動填 JSON body。

### 2. 「Filter / Interceptor / AOP 到底差在哪？」
用一張表：

| | 層級 | 範圍 | 看得到 HandlerMethod？ | 例 |
|---|---|---|:-:|---|
| Filter | Servlet（最底） | 所有 HTTP request（含靜態資源） | ✗ | log、CORS、字元編碼 |
| Interceptor | Spring MVC | 只到 Controller method | ✓（preHandle 有） | 登入、權限 |
| AOP | Spring Bean | 任何 Bean method | 不適用 | 耗時、log、交易、retry |

新人最容易混 Interceptor 與 AOP — 強調「Interceptor 是 MVC 的，AOP 是 Bean 的」。

### 3. 「@Transactional 為什麼有時候沒回滾？」
- 預設只對 `RuntimeException` / `Error` 回滾，**checked exception 不會**（除非 `rollbackFor = Exception.class`）
- self-invocation（同類別 method 互呼）會繞過代理，所以也不會回滾
- 用 `CityServiceImpl.demoRollback()` 現場示範

### 4. 「token 為什麼不是 JWT？」
教學取捨：先讓學生看清「**Header → 攔截 → 通過/擋下**」這條鏈路。
JWT 是後一階段（可以開一節「升級成 JWT + Spring Security」）。

### 5. 「為何 Tomcat 是 8082 不是預設 8080？」
因為系統 A 已經占了 8080。本機教學的好處：兩個都跑，學生看得到「兩個 JVM 互相串接」的真實樣貌。

### 6. 「JSP 裡寫 `<%= %>` 與 JS 裡寫變數混在一起會怎樣？」
強調：JSP 的 Java 程式碼**在伺服器端先執行**，產生最終 HTML 後才送到瀏覽器；瀏覽器看到的只有 HTML + JS。打開 view source 對比看一次就懂。

---

## 延伸練習（給學生作業）

1. **A 系統**：把 `AuthInterceptor` 改成檢查 JWT（用 `jjwt`）；簽發放到 `/api/auth/login`。
2. **A 系統**：給 `CityService.demoRollback()` 加一支正向版本，示範 `try/catch` 內 throw vs 不 throw 對交易的影響。
3. **B 系統**：把 city.jsp 的「修改」從 `prompt()` 換成 Bootstrap modal 表單。
4. **B 系統**：加一頁 country.jsp，需擴充 A 系統新增 `/api/country/*` 端點（學會「先動後端、再動前端」）。
5. **跨系統**：把 traceId 從 A 傳回給 B（response header），B 印在自己的 log，做到真正的 distributed trace。

---

## 講師常用指令速查

```bash
# 看系統 A 的 log，過濾 traceId
tail -f system-a-springboot/run.log | grep --line-buffered "TimingAspect\|RequestLogFilter"

# 看 Tomcat 即時 log
tail -f apache-tomcat-11.0.22/logs/catalina.$(date +%Y-%m-%d).log

# MySQL 一行驗連線
mysql -uroot -p11111111 world -e "select count(*) from city;"

# 重新打包 + 部署 B 一鍵
(cd system-b-jsp && mvn -q clean package) && cp system-b-jsp/target/system-b-jsp.war apache-tomcat-11.0.22/webapps/

# 快速 kill 系統 A（找出 -jar system-a 那個 java PID）
jps | grep system-a-springboot
```

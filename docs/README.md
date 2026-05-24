# witsClassSample1 — 教學用雙系統

兩個獨立 Java 專案，給「第一次接觸 Spring Boot 與 JSP」的新人做教育訓練。

```
witsClassSample1\
├── apache-tomcat-11.0.22\       # Tomcat（B 系統部署）
├── system-a-springboot\         # 系統 A：Spring Boot REST API（jar）
├── system-b-jsp\                # 系統 B：JSP + Servlet 前端（war）
└── docs\
    ├── README.md                # 本檔（總覽 + 啟動順序）
    ├── SYSTEM-A.md              # 系統 A 完整說明
    ├── SYSTEM-B.md              # 系統 B 完整說明
    ├── TRAINING-NOTES.md        # 給講師的教學重點
    ├── TEST-REPORT-A.md         # 系統 A 交叉測試報告
    ├── TEST-REPORT-B.md         # 系統 B 交叉測試報告
    └── TEST-REPORT-FIXES.md     # 修復補充報告
```

---

## 環境

| 項目 | 值 |
|---|---|
| JDK | 22.0.1 |
| Maven | 3.9.7 |
| MySQL | `localhost:3306`，帳 `root` / 密 `11111111`，schema `world`（city 表必存在） |
| Tomcat | `apache-tomcat-11.0.22`（已改 port 8082，避開 A 的 8080） |

---

## 啟動順序

### 1. 啟動系統 A（Spring Boot，port 8080）

```bash
cd system-a-springboot
mvn -q clean package -DskipTests
java -jar target/system-a-springboot-1.0.0.jar
```

啟動後可開：
- Swagger UI：http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON：http://localhost:8080/v3/api-docs

### 2. 啟動系統 B（war 部署到 Tomcat，port 8082）

```bash
cd system-b-jsp
mvn -q clean package
cp target/system-b-jsp.war ../apache-tomcat-11.0.22/webapps/
cd ../apache-tomcat-11.0.22/bin
# Windows
startup.bat
```

啟動後瀏覽：http://localhost:8082/system-b-jsp/

**測試帳密：`admin` / `admin123`**

登入成功後會導到 `city.jsp`，可對 `world.city` 表做：
- 列表（可依 CountryCode 篩選）
- 新增 / 修改 / 改人口 / 刪除

---

## 系統互動圖

```
[瀏覽器]                  [Tomcat 8082 — 系統 B]               [JVM 8080 — 系統 A]
  │ login.jsp/city.jsp     │                                     │
  │── 原生 XHR ──────────▶ │ LoginServlet / CityServlet          │
  │                        │── JDK HttpClient ─────────────────▶ │ /api/auth/login
  │                        │   帶 X-Auth-Token                   │ /api/city/**
  │                        │                                     │  ↓
  │                        │                                     │  Controller → Service
  │                        │                                     │  → MyBatis-Plus → MySQL
  │                        │                                     │  + Filter/Interceptor/AOP
```

---

## 關鍵技術清單

**系統 A**：Spring Boot 3.4 / MyBatis-Plus 3.5.9 / SpringDoc 2.7（Swagger）/ Bean Validation (JSR-380) / AOP / Filter / Interceptor / Multi-Profile (dev/prod) / slf4j + MDC traceId

**系統 B**：Jakarta Servlet 6 / JSP / 原生 XMLHttpRequest / JDK 內建 `java.net.http.HttpClient` / Jackson / Session / CORS Filter / Login Filter / Logback

---

## 已知限制（教學取捨）

- 登入是寫死的 admin/admin123，token 也只是 UUID 字串，不是真的 JWT。實務系統請改用 Spring Security + JWT。
- AuthInterceptor 只檢查 token 前綴 `demo-token-`，無到期或撤銷機制。
- B 系統 city.jsp 的「修改」用 `prompt()`，是為了讓新人聚焦在 AJAX 流程，實務應換成 modal 表單。
- CORS Filter 設 `Allow-Origin: *`，正式環境必須收斂。

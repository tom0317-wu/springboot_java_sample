# 系統 B：JSP + Servlet 前端

> 路徑：`system-b-jsp\`　／　Port：**8082**（Tomcat 11.0.22）／　打包：**war**

---

## 1. 技術全覽

| 技術 | 版本 | 用途 |
|---|---|---|
| Jakarta Servlet API | 6.0 (provided) | Servlet 容器互動；注意是 `jakarta.*` 非 `javax.*` |
| JSP + JSTL | 3.0 | 簡單頁面樣板（本專案 JSP 內主要放 HTML + JS） |
| `java.net.http.HttpClient` | JDK 22 內建 | 從 Servlet 呼叫系統 A REST API（不引第三方） |
| Jackson | 2.17.2 | JSON 解析、組裝 |
| slf4j + Logback | 2.0.13 / 1.5.6 | 每個 Servlet 進出 / API 呼叫狀態與耗時 |
| 原生 XMLHttpRequest | 瀏覽器內建 | 前端 AJAX，**刻意不用 fetch / jQuery 讓新人看清流程** |

---

## 2. 目錄與職責

```
src/main/java/com/example/worldweb/
├── servlet/
│   ├── LoginServlet      # POST /login → 呼叫 A /api/auth/login → 寫 session
│   ├── LogoutServlet     # GET  /logout → session.invalidate
│   └── CityServlet       # /city/* 各 method：把請求轉發到 A 的 /api/city/**
├── client/
│   └── ApiClient         # 包裝 JDK HttpClient，提供 login() 與 forward()
├── filter/
│   ├── CorsFilter        # 處理 OPTIONS preflight 與 CORS headers
│   └── LoginCheckFilter  # /city.jsp 與 /city/* 未登入 → 導 login.jsp
└── util/
    └── JsonUtil          # 包 ObjectMapper

src/main/webapp/
├── index.jsp             # 進入點，redirect 到 login.jsp
├── login.jsp             # 登入表單 + 原生 XHR POST /login
├── city.jsp              # 主畫面：列表 / 新增 / 改名 / 改人口 / 刪除
└── WEB-INF/web.xml       # session-timeout 30、welcome-file
```

---

## 3. 流程圖

```
①  使用者瀏覽 /system-b-jsp/
         │ (index.jsp → redirect)
         ▼
②  /login.jsp（HTML 表單）
         │ 填帳密 → 按登入
         │ 原生 XHR POST /system-b-jsp/login (JSON)
         ▼
③  LoginServlet.doPost
         │ ApiClient.login() → HttpClient POST http://localhost:8080/api/auth/login
         │ 拿 data.token → 寫進 HttpSession (key: "token","username")
         │ 回 {ok:true, redirect:"city.jsp"}
         ▼
④  前端 JS 收到 ok:true → location.href = "city.jsp"
         │
         ▼
⑤  /city.jsp（先被 LoginCheckFilter 檢查 session 有 token）
         │ onload 跑 loadList() → XHR GET /system-b-jsp/city
         ▼
⑥  CityServlet.service()
         │ 取 session.token → ApiClient.forward("GET","/api/city",token,null)
         │ 把 A 的 status + body 原樣回前端
         ▼
⑦  前端拿到 JSON → ajax() 內以 unwrap() 脫掉 ApiResponse 外層 →
         │ render <table>，每列附「修改 / 改人口 / 刪除」按鈕
         │ 操作對應到：PUT /city/{id} / PATCH /city/{id}/population / DELETE /city/{id}
         │ 新增 / 修改 / 改人口 / 刪除完成 → reloadKeepFilter() 沿用目前 CountryCode 重查
         ▼
⑧  /logout → session.invalidate → 導回 login.jsp
```

---

## 4. AJAX 為什麼用原生 XHR？

教學取捨：fetch 與 jQuery.ajax 把細節包掉了。新人用原生 `XMLHttpRequest` 可以看清四件事：
1. `xhr.open(method, url)`
2. `xhr.setRequestHeader(...)`
3. `xhr.onreadystatechange = function() { if (xhr.readyState===4) {...} }`
4. `xhr.send(JSON.stringify(body))`

學會這個之後再切到 fetch / axios 會非常順。

### 4.1 envelope 自動脫殼（city.jsp 的 `unwrap()`）

系統 A 一律回 `{code, message, data}`。如果前端直接把 response 當業務資料用，`render()` 會看到物件不是陣列、`onEdit` 會拿到 `undefined`。
city.jsp 的 `ajax()` 在 `JSON.parse` 後立刻呼叫 `unwrap(payload)`：偵測到 `{code, data}` 形狀就回 `payload.data`，其餘（純字串、null、204 空 body）原樣帶走。所有 callback 從此都只看到「乾淨的業務資料」。
這跟 `ApiClient.login()` 取 `data.token` 是**同一個契約**，新功能新增 callback 時不必再各自處理外層。

### 4.2 CRUD 完成後保留篩選（`reloadKeepFilter()` / `clearCreateForm()`）

- 新增 / 修改（PUT）/ 改人口（PATCH）/ 刪除四個按鈕完成後，都呼叫 `reloadKeepFilter()` — 它讀取目前 `filterCountry` 輸入框值再呼叫 `loadList(country)`，避免「篩 JPN 後一改完就跳回全部」的不直覺體驗。
- 「全部」按鈕（btnReload）才會清掉 filter 再 `loadList()`；首次進頁的 `loadList()` 也維持空 filter。
- 新增**成功**（HTTP 2xx）後額外呼叫 `clearCreateForm()` 把 Name / CountryCode / District / Population 四個欄位清空；新增失敗時欄位保留，讓使用者直接修正再送一次。

---

## 5. CORS 設計（教學情境兩種）

| 情境 | 是否跨域 | 由誰處理 |
|---|---|---|
| 瀏覽器 → 系統 B `/city` Servlet（同源 8082） | ✗ | 不需要 |
| 瀏覽器 → 直接呼系統 A `:8080/api/...` | ✓ | 系統 A 的 `CorsConfig` 開放，**且需在 Swagger 或前端帶 X-Auth-Token** |
| 第三方頁面 → 系統 B `/login` | ✓ | 系統 B 的 `CorsFilter` 處理（preflight OPTIONS 直接 200） |

`CorsFilter` 範例設定（教學用，正式環境必收斂 Origin）：
- `Access-Control-Allow-Origin: *`
- `Access-Control-Allow-Methods: GET, POST, PUT, PATCH, DELETE, OPTIONS`
- `Access-Control-Allow-Headers: Content-Type, X-Auth-Token`

---

## 6. Log 設計

`logback.xml` 兩個 appender：
- **console**：開發時看
- **`${catalina.base}/logs/system-b.log`**：部署到 Tomcat 後寫進 `apache-tomcat-11.0.22/logs/`

每個 Servlet 與 ApiClient 方法都會印：
- 進入：`[ApiClient] forward POST http://localhost:8080/api/city`
- 完成：`[ApiClient] forward 完成 status=201 耗時=42ms`

對應到系統 A 的 `RequestLogFilter` traceId log，就能 trace 一個動作從瀏覽器 → 系統 B → 系統 A → MySQL 全鏈路。

---

## 7. 部署步驟

```bash
cd system-b-jsp
mvn -q clean package
cp target/system-b-jsp.war ../apache-tomcat-11.0.22/webapps/

# Tomcat 已經改 port 8082（conf/server.xml.bak 是原始 8080 備份）
cd ../apache-tomcat-11.0.22/bin
startup.bat        # 或 catalina.bat run（前景）
```

部署成功後檢查：
- `logs/catalina.YYYY-MM-DD.log` 看部署訊息
- 瀏覽 http://localhost:8082/system-b-jsp/

關閉：`shutdown.bat`

---

## 8. 操作示範

1. http://localhost:8082/system-b-jsp/ → 自動到 login.jsp
2. 輸入 `admin` / `admin123` → 看 Network 面板會看到 `POST /system-b-jsp/login`
3. 進入 city.jsp：
   - 上方輸入 `JPN` 按查詢 → 表格只剩日本城市
   - 在篩選態下用下方表單新增 → 新城市出現在表格、表單四欄自動清空、表格仍只顯示 JPN（reloadKeepFilter 沿用 filter）
   - 「修改」按鈕 → 連續 prompt 改各欄 → PUT 成功 → 表格更新、JPN 篩選保留
   - 「改人口」按鈕 → 跳 prompt 輸入新數字 → PATCH 成功 → 表格更新、JPN 篩選保留
   - 「刪除」按鈕 → DELETE → 該列消失、JPN 篩選保留
   - 按「全部」按鈕才會清空 filter 並查全部
4. 右上「登出」→ 回到 login.jsp（再點 city.jsp 會被 Filter 擋回來）

---

## 9. 常見錯誤排除

| 現象 | 可能原因 |
|---|---|
| 登入按了沒反應 | F12 看 console，可能系統 A 沒起來（refused）或 8080 被別人占 |
| 一直被導回 login | 系統 A 回的 token 結構不是 `{data:{token}}`，檢查 `ApiClient.login()` |
| city.jsp 列表顯示「沒有資料或回應格式錯誤」 | 系統 A response 沒被 unwrap；確認 city.jsp 的 `ajax()` 內有呼叫 `unwrap(data)`（envelope 是 `{code,message,data}`） |
| 新增成功後表格跳回全部、欄位沒清 | callback 沒走 `reloadKeepFilter()` + `clearCreateForm()`；檢查 btnCreate 的 click handler |
| Tomcat 啟動失敗 port in use | 8082 被占；改 `conf/server.xml` 的 Connector port |
| jar/war 跑 javax.servlet ClassNotFound | Tomcat 11 = Servlet 6 用 jakarta.*；確認 import 沒帶錯 |
| CORS preflight 失敗 | `Access-Control-Request-Headers` 沒列在 `CorsFilter.Allow-Headers` |

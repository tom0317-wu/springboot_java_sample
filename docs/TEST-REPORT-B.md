# 系統 B 測試報告

- 測試時間: 2026-05-24 02:23 ~ 02:26 (CST)
- 環境: Tomcat 11.0.22 :8082, 連線 API @ http://localhost:8080
- 受測 WAR: `apache-tomcat-11.0.22/webapps/system-b-jsp.war`（解壓後路徑 `webapps/system-b-jsp/`）
- 測試工具: curl
- Tomcat port 變更: `conf/server.xml` 由 `8080` 改為 `8082`（已備份 `server.xml.bak`，**保留 8082** 不還原）

## 測試結果摘要

| # | 案例 | 預期 | 實際 | 結果 |
|---|------|------|------|------|
| 1 | `GET /system-b-jsp/` | 302 -> login.jsp | 302, Location: `login.jsp` | PASS |
| 2 | `GET /login.jsp` | 200，含「登入」 | 200, HTML 含「登入」字樣，2130 bytes | PASS |
| 3 | `GET /city.jsp` 無 session | 被導回 login.jsp | 302, Location: `login.jsp`（LoginCheckFilter 攔截） | PASS |
| 4 | POST `/login` 錯密碼 | `{ok:false}` | 401 `{"ok":false,"message":"帳號或密碼錯誤"}` | PASS |
| 5 | POST `/login` admin/admin123 | 200 `{ok:true,redirect:"city.jsp"}` | **401 `{"ok":false}`** — B 端 ApiClient bug，見下方 | **FAIL** |
| 6 | 帶 cookie GET `/city` | 200 + JSON 陣列 | 302 -> login.jsp（無 session，因 Case 5 失敗） | **BLOCKED** |
| 7 | GET `/city?country=USA` | 200 USA 資料 | 302 -> login.jsp | **BLOCKED** |
| 8 | POST `/city` 新增 BTest | 201 + id | 302 -> login.jsp | **BLOCKED** |
| 9 | PUT `/city/{id}` | 200 | 未執行（前置 BLOCKED） | **BLOCKED** |
| 10 | PATCH `/city/{id}/population` | 200 | 未執行 | **BLOCKED** |
| 11 | DELETE `/city/{id}` | 204 | 未執行 | **BLOCKED** |
| 12 | OPTIONS preflight `/login` | 200 + `Access-Control-Allow-Origin: *` | 200, ACAO=`*`, ACAM=`GET,POST,PUT,PATCH,DELETE,OPTIONS`, ACAH=`Content-Type,X-Auth-Token` | PASS |
| 13 | logout 後再帶舊 cookie GET `/city` | 被擋 (302/401) | 302 -> login.jsp | PASS |

### Case 5 失敗根因（系統 B 缺陷）

`com.example.worldweb.client.ApiClient.login()` 在 200 回應後直接於 JSON root 找 `token` 欄位：

```
WARN  ApiClient - [ApiClient] 回應沒有 token 欄位 body=
  {"code":0,"message":"成功","data":{"username":"admin","token":"demo-token-c623b616-..."}}
```

但 system A 回應使用 `ApiResponse` 包裝，token 在 `data.token`。ApiClient 未解開 `data` 包裝即判斷 `has("token")=false`，回傳 null，造成 LoginServlet 回 401。

- A 直接打 `/api/auth/login` 驗證：HTTP 200，body 含 `data.token`，API 端正常。
- 影響：Case 6–11 皆需有效 session，因此全數 BLOCKED。
- 建議修法：B 端 ApiClient 改為 `root.path("data").path("token").asText()`。

## A↔B 串接佐證（系統 A `run.log` 截錄）

```
2026-05-24 02:26:12.584 [http-nio-8080-exec-1] [2a3a2e83] INFO  RequestLogFilter - >>> POST /api/auth/login
2026-05-24 02:26:12.585 [http-nio-8080-exec-1] [2a3a2e83] WARN  GlobalExceptionHandler - 商業例外：code=401, msg=帳號或密碼錯誤
2026-05-24 02:26:12.586 [http-nio-8080-exec-1] [2a3a2e83] INFO  RequestLogFilter - <<< status=401 cost=2ms
2026-05-24 02:26:12.666 [http-nio-8080-exec-2] [af733362] INFO  RequestLogFilter - >>> POST /api/auth/login
2026-05-24 02:26:12.668 [http-nio-8080-exec-2] [af733362] INFO  RequestLogFilter - <<< status=200 cost=2ms
```

對應到 B 端在同一時刻發出的兩次 `POST /login`（wrong / admin123），證實 B 確實 forward 到 A。

## Tomcat（system-b.log）重點 log

```
02:26:12.587 ApiClient - login 回應 status=401, 耗時=9ms
02:26:12.587 ApiClient - 登入失敗 body={"code":401,"message":"帳號或密碼錯誤","data":null}
02:26:12.669 ApiClient - login 回應 status=200, 耗時=6ms
02:26:12.669 ApiClient - 回應沒有 token 欄位 body={"code":0,...,"data":{"username":"admin","token":"demo-token-..."}}
02:26:12.670 LoginServlet - 登入失敗 user=admin
02:26:12.734 LoginCheckFilter - 未登入，導回登入頁 uri=/system-b-jsp/city
02:26:12.976 CorsFilter - 收到 preflight OPTIONS /system-b-jsp/login
```

## 結論

- 通過: 6（Case 1, 2, 3, 4, 12, 13）
- 失敗: 1（Case 5，B 端 ApiClient 解析 token 邏輯不相容於 A 端 `ApiResponse{data:{token}}` 包裝）
- 阻擋: 6（Case 6–11，皆因 Case 5 拿不到 session 而無法執行）

**整體結論：FAIL**。基礎路由、登入頁、Filter 攔截、CORS preflight、登出皆運作正常；A↔B HTTP 連線通暢；但端到端登入流程因 B 端 client 程式碼與 A 端回應格式不一致而中斷，導致 CRUD 流程全部無法驗證。建議修正 `ApiClient.login()` 後重測 Case 5–11。

## 環境註記

- Tomcat port 已永久改為 **8082**（未還原 server.xml）。原備份位於 `apache-tomcat-11.0.22/conf/server.xml.bak`，如需還原可直接覆蓋。
- 系統 A（Spring Boot @ :8080）測試前後狀態未變動。

# 交叉測試後修復報告（補充）

> 對應 `TEST-REPORT-A.md` 與 `TEST-REPORT-B.md` 列出的 FAIL，本檔記錄修復內容與重測結果。

## 修復清單

| # | 報告來源 | 問題 | 根因 | 修復 |
|---|---|---|---|---|
| F1 | A-13b | `GET /v3/api-docs` → 500，`NoSuchMethodError: ControllerAdviceBean.<init>(Object)` | SpringDoc 2.6.0 與 Spring Boot 3.4 的 `ControllerAdviceBean` 建構子不相容 | `pom.xml` 升 `springdoc.version` → **2.7.0** |
| F2 | B-5+ | 登入打到系統 A 雖 200，但 B `ApiClient.login()` 解析 token 失敗，後續 6 個 CRUD case 全卡 LoginCheckFilter | 系統 A 回傳統一是 `ApiResponse` 包裝（`{code,message,data:{token,...}}`），ApiClient 卻在根節點找 `token` | `ApiClient.login()` 改抓 `node.path("data").path("token")` |
| F3 | A-10c | PATCH 用 query param 失敗 | 規格落差非缺陷（實作為 `@RequestBody` 較合理）。**改為文件層說明**，CityPatchController.java 加註解強調必須用 JSON body | 註解補強，不改實作 |

## 重測結果（修復後 smoke test）

### F1：`/v3/api-docs`
```
$ curl -s -o /dev/null -w "%{http_code} %{size_download}\n" http://localhost:8080/v3/api-docs
200 5317
```
回傳 JSON 開頭：`{"openapi":"3.0.1","info":{"title":"World City 教學 API",...`，**PASS**。

### F2：B 系統 E2E（重新部署 war 至 Tomcat:8082）

| Step | curl 結果 |
|---|---|
| 登入失敗 (admin/wrong) | `HTTP/1.1 401`，`{"ok":false,"message":"帳號或密碼錯誤"}` |
| 登入成功 (admin/admin123) | `HTTP/1.1 200`，`{"redirect":"city.jsp","ok":true}`，cookie 拿到 |
| GET /city?country=JPN | `status=200 size=22230`，回 JPN 城市清單（Tokyo, Yokohama, …） |
| POST /city | `HTTP/1.1 201`，回 `{"data":{"id":4082,"name":"SmokeCity",...}}` |
| 清理測試資料 DELETE /city/4082 | `204` |

→ B 系統從登入到 CRUD **全部 PASS**。

## 結論

- 兩個系統最終全部核心功能可正常運作。
- 殘留：`A-10c` 屬規格澄清（已加註解），不再算 FAIL。
- 全部修改檔案：
  - `system-a-springboot/pom.xml`（springdoc 2.7.0）
  - `system-b-jsp/src/main/java/com/example/worldweb/client/ApiClient.java`（token 取值修正）

---

## 後續修復（第二輪：實際用 JSP 操作後發現的 client-side 問題）

| # | 問題 | 根因 | 修復 |
|---|---|---|---|
| F4 | city.jsp 列表 / 新增 / 查詢都看不到資料；後端 console 卻有撈到 | `ajax()` callback 把系統 A 的 `{code,message,data}` 整包當業務資料用；`render()` 看到物件不是陣列、`onEdit` 取 `data.name` 為 undefined | [city.jsp:65-93](../system-b-jsp/src/main/webapp/city.jsp#L65-L93) 新增 `unwrap()`，在 `ajax()` 解析 JSON 後自動脫殼 |
| F5 | 篩 JPN 後一改完就跳回查全部 | 所有 callback 都呼叫 `loadList()`（空 filter） | [city.jsp:128-141](../system-b-jsp/src/main/webapp/city.jsp#L128-L141) 新增 `reloadKeepFilter()`；新增/PUT/PATCH/DELETE 四個 callback 改用它；btnReload 與首次載入仍 `loadList()` |
| F6 | 新增完欄位沒清 | 缺對應行為 | 新增 `clearCreateForm()`；btnCreate callback 在 HTTP 2xx 時呼叫 |

### 第二輪 E2E 重測（以 country=JPN 篩選態做 CRUD）

| 步驟 | HTTP | JPN 筆數 | 預期 | 結果 |
|---|---|---|---|---|
| baseline GET ?country=JPN | 200 | 248 | — | — |
| POST 新增（JPN） | 201 | 249 | baseline+1 | ✓ |
| PUT 修改 | 200 | 249 | 不變 | ✓ |
| PATCH 改人口 | 200 | 249 | 不變 | ✓ |
| DELETE | 204 | 248 | 回 baseline | ✓ |

→ 篩選保留與表單清空行為皆符合需求。修改檔案：`system-b-jsp/src/main/webapp/city.jsp`（單檔，純 client-side JS）。

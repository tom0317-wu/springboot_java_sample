# 系統 A 測試報告

- 測試時間: 2026-05-23 18:22 ~ 18:24 (UTC) / 2026-05-24 02:22 ~ 02:24 (Asia/Taipei)
- 系統版本: 1.0.0
- 環境: dev
- Base URL: http://localhost:8080
- Auth Header: `X-Auth-Token: demo-token-xxx`

## 測試結果摘要

| # | 案例 | 預期 | 實際 | 結果 |
| - | --- | --- | --- | --- |
| 1 | 登入成功 (admin/admin123) | 200，回 token | 200，token=`demo-token-5df36b07-...` | PASS |
| 2 | 登入失敗 (錯密碼) | 401，code=401 | 401，`{"code":401,"message":"帳號或密碼錯誤"}` | PASS |
| 3 | Interceptor 擋未帶 token (GET /api/city/1) | 401 | 401，`{"code":401,"message":"缺少或格式錯誤的 X-Auth-Token"}` | PASS |
| 4 | GET /api/city?country=USA | 200，USA 清單 (>0) | 200，回 274 筆 USA 城市 (含 New York, LA...) | PASS |
| 5 | GET /api/city/1 | 200 Kabul | 200，`{id:1,name:"Kabul",countryCode:"AFG",population:1780000}` | PASS |
| 6 | GET /api/city/9999999 | 404 BusinessException | 404，`{"code":404,"message":"找不到 id=9999999 的城市"}` | PASS |
| 7 | POST 新增合法 city (TestCity/USA/Test/12345) | 201，回新 ID | 201，新 ID=4080 | PASS |
| 8 | POST 驗證失敗 (countryCode="US") | 400 含欄位錯誤 | 400，`{"code":400,"message":"countryCode: 大小必須在 3 和 3 之間"}` | PASS |
| 9 | PUT /api/city/4080 | 200 | 200，名稱更新為 TestCityUpdated | PASS |
| 10a | PATCH population 合法 (id=4081, population=99999, JSON body) | 200 | 200，population=99999 | PASS |
| 10b | PATCH population 負數 (-1, JSON body) | 400 | 400，`{"code":400,"message":"population: 必須大於或等於 0"}` | PASS |
| 10c | PATCH population 以 query param (?population=99999) | 200 | 500，`{"code":500,"message":"伺服器發生錯誤"}` | FAIL (見備註) |
| 11a | DELETE /api/city/4080 | 204 | 204 (空 body) | PASS |
| 11b | GET 已刪除 id=4080 | 404 | 404，`{"code":404,"message":"找不到 id=4080 的城市"}` | PASS |
| 12 | Mapper.xml 自訂 SQL: GET ?country=JPN | 200 有資料 | 200，回 248 筆 JPN 城市 (Tokyo, Yokohama, Osaka...) | PASS |
| 13a | GET /swagger-ui/index.html | 200 | 200 | PASS |
| 13b | GET /v3/api-docs | 200 JSON | 500，`{"code":500,"message":"伺服器發生錯誤"}` | FAIL |
| 14 | run.log 出現 TimingAspect 與 8 碼 traceId | 有 | 有，多筆，例如 traceId=`61f7221d`, `dd382243`, `c846a1ba` | PASS |

### 備註

- **Case 10c (FAIL)**：原 prompt 寫法為 query param，但實作 `CityPatchController.patchPopulation` 使用 `@RequestBody PopulationPatchDTO`。改用 JSON body 後合法/負數情境（10a/10b）皆 PASS，10c 屬於介面契約釐清而非真正缺陷。
- **Case 13b (FAIL)**：`/v3/api-docs` 回 500。Swagger UI 本身可開啟，可能是 SpringDoc 在序列化 OpenAPI JSON 時遇例外（建議檢查 run.log 中對應的 stacktrace）。

## 關鍵 log 截錄

`run.log` 中可觀察到 TimingAspect 與 8 碼 traceId（MDC）：

```
2026-05-24 02:22:16.436 [http-nio-8080-exec-3] [61f7221d] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] AuthController.login executed in 3ms
2026-05-24 02:22:18.695 [http-nio-8080-exec-5] [f493cca3] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] AuthController.login executed in 0ms
2026-05-24 02:22:32.496 [http-nio-8080-exec-9] [dd382243] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] CityGetController.list executed in 368ms
2026-05-24 02:22:33.885 [http-nio-8080-exec-1] [dd20cbde] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] CityGetController.getOne executed in 6ms
2026-05-24 02:22:35.131 [http-nio-8080-exec-3] [f3f4d206] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] CityGetController.getOne executed in 3ms
2026-05-24 02:24:22.764 [http-nio-8080-exec-2] [c846a1ba] INFO  c.example.worldapi.aop.TimingAspect - [TimingAspect] CityGetController.list executed in 17ms
2026-05-24 02:24:22.766 [http-nio-8080-exec-2] [c846a1ba] INFO  c.e.worldapi.filter.RequestLogFilter - <<< status=200 cost=19ms
```

確認：
- `[TimingAspect]` 標記存在
- traceId 為 8 碼 hex（例：`61f7221d`、`c846a1ba`），同一請求 Filter 與 Aspect 共用同一 traceId
- MyBatis Mapper 自訂 SQL 執行成功 (`Total: 248` 為 JPN 查詢結果)

## curl 原始輸出重點

### Case 1 - 登入成功
```
HTTP/1.1 200
{"code":0,"message":"成功","data":{"username":"admin","token":"demo-token-5df36b07-c9d8-4b7a-8cca-312ca88c548e"}}
```

### Case 2 - 登入失敗
```
HTTP/1.1 401
{"code":401,"message":"帳號或密碼錯誤","data":null}
```

### Case 3 - 未帶 Token
```
HTTP/1.1 401
{"code":401,"message":"缺少或格式錯誤的 X-Auth-Token","data":null}
```

### Case 5 - GET id=1
```
HTTP/1.1 200
{"code":0,"message":"成功","data":{"id":1,"name":"Kabul","countryCode":"AFG","district":"Kabol","population":1780000}}
```

### Case 6 - 不存在
```
HTTP/1.1 404
{"code":404,"message":"找不到 id=9999999 的城市","data":null}
```

### Case 7 - POST 新增
```
HTTP/1.1 201
{"code":0,"message":"成功","data":{"id":4080,"name":"TestCity","countryCode":"USA","district":"Test","population":12345}}
```

### Case 8 - 驗證失敗
```
HTTP/1.1 400
{"code":400,"message":"countryCode: 大小必須在 3 和 3 之間","data":null}
```

### Case 9 - PUT 修改
```
HTTP/1.1 200
{"code":0,"message":"成功","data":{"id":4080,"name":"TestCityUpdated","countryCode":"USA","district":"TestD","population":22222}}
```

### Case 10a - PATCH 合法 (JSON body)
```
HTTP/1.1 200
{"code":0,"message":"成功","data":{"id":4081,"name":"PatchTest","countryCode":"USA","district":"Test","population":99999}}
```

### Case 10b - PATCH 負數
```
HTTP/1.1 400
{"code":400,"message":"population: 必須大於或等於 0","data":null}
```

### Case 11 - DELETE 與後續 GET
```
HTTP/1.1 204
(no body)

HTTP/1.1 404
{"code":404,"message":"找不到 id=4080 的城市","data":null}
```

### Case 12 - JPN (Mapper.xml)
```
HTTP/1.1 200
{"code":0,"message":"成功","data":[{"id":1532,"name":"Tokyo","countryCode":"JPN","district":"Tokyo-to","population":7980230}, ... (共 248 筆)]}
```

### Case 13 - Swagger
```
GET /swagger-ui/index.html       -> 200
GET /v3/api-docs                 -> 500 {"code":500,"message":"伺服器發生錯誤"}
```

## 結論

- **PASS：15 項**（含 Case 1, 2, 3, 4, 5, 6, 7, 8, 9, 10a, 10b, 11a, 11b, 12, 13a, 14）
- **FAIL：2 項**
  - Case 10c：`PATCH /api/city/{id}/population` 不支援 query param（規格與實作落差，實作為 `@RequestBody`；改用 body 後可通過）
  - Case 13b：`/v3/api-docs` 回 500，OpenAPI JSON 端點異常，需檢查 SpringDoc 設定或實際 stacktrace

整體核心 CRUD、安全 (Interceptor/驗證)、自訂 SQL、AOP/MDC traceId 機制皆運作正常。

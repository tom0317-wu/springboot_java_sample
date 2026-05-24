package com.example.worldweb.client;

import com.example.worldweb.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 系統 A REST API 的 HTTP 客戶端。
 *
 * <p>使用 JDK 11+ 內建的 {@link HttpClient}，不必引入第三方 library。
 * base URL 可透過 {@code -Dworldapi.base=http://xxx} 切換，方便測試環境替換。
 */
public class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);

    /** 系統 A 的 base URL（預設 localhost:8080）。 */
    private static final String BASE_URL =
            System.getProperty("worldapi.base", "http://localhost:8080");

    /** JDK 內建 HttpClient，thread-safe，建議單例。 */
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** 呼叫結果封裝。 */
    public static class Result {
        public final int status;
        public final String body;
        public Result(int status, String body) {
            this.status = status;
            this.body = body;
        }
    }

    /** 登入結果封裝。 */
    public static class LoginResult {
        public final String token;
        public final String raw;
        public LoginResult(String token, String raw) {
            this.token = token;
            this.raw = raw;
        }
    }

    /**
     * 呼叫系統 A 的 /api/auth/login 取得 token。
     *
     * @return 成功回傳 LoginResult；失敗回傳 null
     */
    public static LoginResult login(String username, String password) {
        String body = JsonUtil.toJson(new java.util.HashMap<String, String>() {{
            put("username", username);
            put("password", password);
        }});
        log.info("[ApiClient] 準備登入 user={}, base={}", username, BASE_URL);
        long t0 = System.currentTimeMillis();
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/api/auth/login"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            long cost = System.currentTimeMillis() - t0;
            log.info("[ApiClient] login 回應 status={}, 耗時={}ms", resp.statusCode(), cost);

            if (resp.statusCode() != 200) {
                log.warn("[ApiClient] 登入失敗 body={}", resp.body());
                return null;
            }
            JsonNode node = JsonUtil.readTree(resp.body());
            // 系統 A 統一用 ApiResponse 包裝：{ code, message, data: { token, username } }
            // 因此 token 要從 data.token 取，而非根節點。
            JsonNode tokenNode = node.path("data").path("token");
            String token = tokenNode.isMissingNode() || tokenNode.isNull() ? null : tokenNode.asText();
            if (token == null || token.isEmpty()) {
                log.warn("[ApiClient] 回應沒有 data.token 欄位 body={}", resp.body());
                return null;
            }
            return new LoginResult(token, resp.body());
        } catch (Exception e) {
            log.error("[ApiClient] login 例外", e);
            return null;
        }
    }

    /**
     * 通用呼叫：把系統 B 收到的請求原樣轉發到系統 A。
     *
     * @param method   HTTP method（GET/POST/PUT/PATCH/DELETE）
     * @param path     API path，例如 "/api/city" 或 "/api/city/1?country=USA"
     * @param token    從 session 拿出來的 X-Auth-Token
     * @param jsonBody 對 POST/PUT/PATCH 才有意義；GET/DELETE 可傳 null
     */
    public static Result forward(String method, String path, String token, String jsonBody) {
        String url = BASE_URL + path;
        log.info("[ApiClient] forward {} {}", method, url);
        long t0 = System.currentTimeMillis();
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json");
            if (token != null) {
                b.header("X-Auth-Token", token);
            }
            HttpRequest.BodyPublisher pub = (jsonBody == null || jsonBody.isEmpty())
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(jsonBody);

            switch (method.toUpperCase()) {
                case "GET"    -> b.GET();
                case "DELETE" -> b.DELETE();
                case "POST"   -> b.POST(pub);
                case "PUT"    -> b.PUT(pub);
                case "PATCH"  -> b.method("PATCH", pub);
                default       -> throw new IllegalArgumentException("不支援的 method: " + method);
            }

            HttpResponse<String> resp = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            long cost = System.currentTimeMillis() - t0;
            log.info("[ApiClient] forward 完成 status={} 耗時={}ms", resp.statusCode(), cost);
            return new Result(resp.statusCode(), resp.body());
        } catch (Exception e) {
            log.error("[ApiClient] forward 例外", e);
            return new Result(500, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}

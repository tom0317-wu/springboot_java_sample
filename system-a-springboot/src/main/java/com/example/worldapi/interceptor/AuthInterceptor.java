package com.example.worldapi.interceptor;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.common.ResultCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 簡易 Token 攔截器（教學示範）。
 * <p>
 * 規則：除了 /api/auth/** 與 Swagger 相關路徑外，所有 /api/** 都需要帶
 * Header {@code X-Auth-Token}，且值必須以 {@code demo-token-} 開頭。
 * </p>
 * <p>
 * <b>注意：</b>這只是教學示範。實際專案應該用 Spring Security + JWT/OAuth2 等成熟方案。
 * </p>
 */
@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    /** Header 名稱 */
    public static final String HEADER_NAME = "X-Auth-Token";
    /** Token 必須以這個字串開頭 */
    public static final String TOKEN_PREFIX = "demo-token-";

    /** 用來把 ApiResponse 物件序列化成 JSON 寫回 response */
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();

        // 白名單：登入、Swagger UI、OpenAPI JSON 全部放行
        if (isWhitelisted(uri)) {
            return true;
        }

        String token = request.getHeader(HEADER_NAME);
        if (token == null || !token.startsWith(TOKEN_PREFIX)) {
            log.warn("AuthInterceptor 攔截：缺少或格式錯誤的 token，uri={}", uri);
            writeUnauthorized(response);
            return false; // 回 false 表示不再往下執行 Controller
        }

        // 教學示範：只要 prefix 對就放行；正式環境應該驗 JWT 簽章與過期時間
        return true;
    }

    /** 判斷此路徑是否在白名單。 */
    private boolean isWhitelisted(String uri) {
        return uri.startsWith("/api/auth/")
                || uri.startsWith("/swagger-ui")
                || uri.startsWith("/v3/api-docs")
                || uri.equals("/swagger-ui.html");
    }

    /** 寫出 401 + 統一 JSON 回應。 */
    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        ApiResponse<?> body = ApiResponse.fail(ResultCode.UNAUTHORIZED.getCode(),
                "缺少或格式錯誤的 " + HEADER_NAME);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}

package com.example.worldweb.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * CORS Filter：允許跨來源請求。
 *
 * <p>CORS 是什麼？
 * 瀏覽器基於同源政策 (Same-Origin Policy)，預設不允許 JS 跨網域呼叫 API。
 * 例如：頁面在 http://a.com，要呼叫 http://b.com/api，瀏覽器會擋下來，
 * 除非伺服器在回應 header 中宣告允許（這就是 CORS）。
 *
 * <p>什麼時候會觸發 preflight？
 * 當瀏覽器發出 "非簡單請求"（例如有 Content-Type: application/json、自訂 header、
 * 或方法為 PUT/PATCH/DELETE），它會先送一個 OPTIONS 探路，叫做 preflight。
 * 我們對 OPTIONS 直接回 200 即可。
 */
@WebFilter("/*")
public class CorsFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(CorsFilter.class);

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        HttpServletResponse httpResp = (HttpServletResponse) resp;

        httpResp.setHeader("Access-Control-Allow-Origin", "*");
        httpResp.setHeader("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS");
        httpResp.setHeader("Access-Control-Allow-Headers", "Content-Type,X-Auth-Token");

        if ("OPTIONS".equalsIgnoreCase(httpReq.getMethod())) {
            log.debug("[CorsFilter] 收到 preflight OPTIONS {}", httpReq.getRequestURI());
            httpResp.setStatus(HttpServletResponse.SC_OK);
            return;
        }
        chain.doFilter(req, resp);
    }
}

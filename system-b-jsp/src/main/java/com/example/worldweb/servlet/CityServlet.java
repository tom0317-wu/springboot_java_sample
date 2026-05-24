package com.example.worldweb.servlet;

import com.example.worldweb.client.ApiClient;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;

/**
 * City Servlet：把前端的 CRUD 請求轉發到系統 A。
 *
 * <p>URL 規劃：
 * <ul>
 *   <li>GET    /city                  → A /api/city（可帶 ?country=）</li>
 *   <li>GET    /city/{id}             → A /api/city/{id}</li>
 *   <li>POST   /city                  → A POST /api/city</li>
 *   <li>PUT    /city/{id}             → A PUT  /api/city/{id}</li>
 *   <li>PATCH  /city/{id}/population  → A PATCH /api/city/{id}/population</li>
 *   <li>DELETE /city/{id}             → A DELETE /api/city/{id}</li>
 * </ul>
 *
 * <p>注意：HttpServlet 沒有 doPatch()，所以要 override {@link #service} 自行分派。
 */
@WebServlet("/city/*")
public class CityServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(CityServlet.class);

    /**
     * 自行分派：先處理 PATCH，其他交給父類別。
     */
    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if ("PATCH".equalsIgnoreCase(req.getMethod())) {
            doPatch(req, resp);
        } else {
            super.service(req, resp);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        log.info("[CityServlet] GET pathInfo={}, query={}", req.getPathInfo(), req.getQueryString());
        String pathInfo = req.getPathInfo();             // null 或 /{id}
        String country = req.getParameter("country");

        String apiPath;
        if (pathInfo == null || "/".equals(pathInfo)) {
            apiPath = "/api/city";
            if (country != null && !country.isEmpty()) {
                apiPath += "?country=" + country;
            }
        } else {
            apiPath = "/api/city" + pathInfo;
        }
        forwardAndWrite("GET", apiPath, null, req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        log.info("[CityServlet] POST 新增 city");
        forwardAndWrite("POST", "/api/city", readBody(req), req, resp);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo(); // /{id}
        log.info("[CityServlet] PUT pathInfo={}", pathInfo);
        if (pathInfo == null || "/".equals(pathInfo)) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少 id");
            return;
        }
        forwardAndWrite("PUT", "/api/city" + pathInfo, readBody(req), req, resp);
    }

    /** 手動實作 PATCH：URL 形如 /city/{id}/population */
    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo(); // /{id}/population
        log.info("[CityServlet] PATCH pathInfo={}", pathInfo);
        if (pathInfo == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少路徑");
            return;
        }
        forwardAndWrite("PATCH", "/api/city" + pathInfo, readBody(req), req, resp);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        log.info("[CityServlet] DELETE pathInfo={}", pathInfo);
        if (pathInfo == null || "/".equals(pathInfo)) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少 id");
            return;
        }
        forwardAndWrite("DELETE", "/api/city" + pathInfo, null, req, resp);
    }

    /** 共用：取 token、呼叫 A、回寫結果。 */
    private void forwardAndWrite(String method, String apiPath, String body,
                                 HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String token = currentToken(req);
        ApiClient.Result r = ApiClient.forward(method, apiPath, token, body);
        resp.setStatus(r.status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(r.body == null ? "" : r.body);
        log.info("[CityServlet] 回寫 status={}", r.status);
    }

    private String currentToken(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        return s == null ? null : (String) s.getAttribute("token");
    }

    private String readBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = req.getReader()) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }
}

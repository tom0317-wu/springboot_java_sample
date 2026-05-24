package com.example.worldweb.servlet;

import com.example.worldweb.client.ApiClient;
import com.example.worldweb.util.JsonUtil;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 登入 Servlet：
 * <ol>
 *   <li>讀前端送來的 JSON ({"username":..., "password":...})</li>
 *   <li>呼叫系統 A 的 /api/auth/login</li>
 *   <li>成功 → 把 token、username 放到 session，回 {ok:true, redirect:"city.jsp"}</li>
 *   <li>失敗 → 回 {ok:false, message:"..."}</li>
 * </ol>
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(LoginServlet.class);

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        log.info("[LoginServlet] 進入 doPost");

        // 1. 讀整個 request body（JSON 字串）
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = req.getReader()) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        String body = sb.toString();
        log.debug("[LoginServlet] 收到 body={}", body);

        // 2. 解析 username / password
        JsonNode node = JsonUtil.readTree(body);
        String username = node.path("username").asText("");
        String password = node.path("password").asText("");

        // 3. 呼叫系統 A
        ApiClient.LoginResult lr = ApiClient.login(username, password);
        resp.setContentType("application/json;charset=UTF-8");

        Map<String, Object> out = new HashMap<>();
        if (lr == null) {
            log.warn("[LoginServlet] 登入失敗 user={}", username);
            out.put("ok", false);
            out.put("message", "帳號或密碼錯誤");
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        } else {
            // 4. 寫入 session
            HttpSession session = req.getSession(true);
            session.setAttribute("token", lr.token);
            session.setAttribute("username", username);
            log.info("[LoginServlet] 登入成功 user={}, token 前 8 碼={}",
                    username, lr.token.length() > 8 ? lr.token.substring(0, 8) : lr.token);
            out.put("ok", true);
            out.put("redirect", "city.jsp");
        }
        resp.getWriter().write(JsonUtil.toJson(out));
        log.info("[LoginServlet] 離開 doPost");
    }
}

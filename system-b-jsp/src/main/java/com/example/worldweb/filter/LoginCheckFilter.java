package com.example.worldweb.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * 登入檢查 Filter：保護需要登入才能使用的資源。
 *
 * <p>為什麼只攔截 city.jsp 與 /city/*？
 * <ul>
 *   <li>login.jsp 是登入頁，本來就不該要求登入，否則使用者永遠進不來。</li>
 *   <li>/login servlet 是登入動作本身，當然也不能被攔截。</li>
 *   <li>因此我們用 urlPatterns 精準指定，而不是用 /* 再做白名單。</li>
 * </ul>
 */
@WebFilter(urlPatterns = {"/city.jsp", "/city/*"})
public class LoginCheckFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(LoginCheckFilter.class);

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        HttpServletResponse httpResp = (HttpServletResponse) resp;

        HttpSession session = httpReq.getSession(false);
        Object token = (session == null) ? null : session.getAttribute("token");

        if (token == null) {
            log.warn("[LoginCheckFilter] 未登入，導回登入頁 uri={}", httpReq.getRequestURI());
            httpResp.sendRedirect(httpReq.getContextPath() + "/login.jsp");
            return;
        }
        chain.doFilter(req, resp);
    }
}

package com.example.worldapi.controller;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.common.ResultCode;
import com.example.worldapi.dto.LoginDTO;
import com.example.worldapi.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * 簡易登入 API（教學示範）。
 * <p>
 * 提供給「系統 B」呼叫取得 token。<br>
 * <b>注意：</b>這是教學版本，不做真正的密碼雜湊、不發 JWT，僅示範流程；正式環境請改用 Spring Security + JWT。
 * </p>
 */
@Tag(name = "登入", description = "教學示範用的登入 API（非正式安全機制）")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** 教學寫死的帳號 */
    private static final String DEMO_USERNAME = "admin";
    /** 教學寫死的密碼 */
    private static final String DEMO_PASSWORD = "admin123";

    @Operation(summary = "登入並取得 demo token")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<Map<String, String>>> login(@Valid @RequestBody LoginDTO dto) {
        // 教學示範：直接比對寫死的帳密
        if (!DEMO_USERNAME.equals(dto.getUsername()) || !DEMO_PASSWORD.equals(dto.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "帳號或密碼錯誤");
        }
        // 產生一個假 token（正式環境請改用 JWT）
        String token = "demo-token-" + UUID.randomUUID();
        Map<String, String> body = Map.of(
                "token", token,
                "username", DEMO_USERNAME
        );
        return ResponseEntity.ok(ApiResponse.ok(body));
    }
}

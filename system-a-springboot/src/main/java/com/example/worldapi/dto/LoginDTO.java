package com.example.worldapi.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 登入請求 DTO。教學示範用。
 */
@Data
public class LoginDTO {

    /** 帳號 */
    @NotBlank
    private String username;

    /** 密碼 */
    @NotBlank
    private String password;
}

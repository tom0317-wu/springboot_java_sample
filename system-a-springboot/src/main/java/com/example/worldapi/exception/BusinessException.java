package com.example.worldapi.exception;

import com.example.worldapi.common.ResultCode;
import lombok.Getter;

/**
 * 商業邏輯例外。
 * <p>
 * 當 Service 發現「不是程式 bug，而是業務上不允許」的狀況時 throw 它。<br>
 * GlobalExceptionHandler 會接住，並轉成統一的 ApiResponse。
 * </p>
 */
@Getter
public class BusinessException extends RuntimeException {

    /** 錯誤代碼（對應 ResultCode 中的 code） */
    private final int code;

    public BusinessException(ResultCode resultCode) {
        // 預設用 ResultCode 的訊息
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String customMessage) {
        super(customMessage);
        this.code = resultCode.getCode();
    }
}

package com.example.worldapi.exception;

import com.example.worldapi.common.ApiResponse;
import com.example.worldapi.common.ResultCode;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全域例外處理器。
 * <p>
 * 把所有 Controller 拋出的例外集中處理，避免重複 try-catch。
 * </p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 處理 @Valid 驗證失敗（@RequestBody）。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<?>> handleValidation(MethodArgumentNotValidException ex) {
        // 把每個欄位錯誤組成「欄位: 訊息」用逗號連起來，方便前端顯示
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining(", "));
        log.warn("參數驗證失敗：{}", msg);
        return ResponseEntity.badRequest()
                .body(ApiResponse.fail(ResultCode.PARAM_ERROR.getCode(), msg));
    }

    /**
     * 處理 @Validated 在 @PathVariable / @RequestParam 上的驗證失敗。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<?>> handleConstraint(ConstraintViolationException ex) {
        log.warn("約束驗證失敗：{}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(ApiResponse.fail(ResultCode.PARAM_ERROR.getCode(), ex.getMessage()));
    }

    /**
     * 處理自定義的商業例外。
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<?>> handleBusiness(BusinessException ex) {
        log.warn("商業例外：code={}, msg={}", ex.getCode(), ex.getMessage());
        // 根據 code 對應 HTTP status；找不到就用 400
        HttpStatus status = switch (ex.getCode()) {
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 404 -> HttpStatus.NOT_FOUND;
            case 500 -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status)
                .body(ApiResponse.fail(ex.getCode(), ex.getMessage()));
    }

    /**
     * 其他未預期的例外，一律回 500。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<?>> handleOther(Exception ex) {
        // 用 error 等級紀錄完整 stack，方便除錯
        log.error("未預期的例外", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail(ResultCode.SERVER_ERROR.getCode(), "伺服器發生錯誤"));
    }

    private String formatFieldError(FieldError fe) {
        return fe.getField() + ": " + fe.getDefaultMessage();
    }
}

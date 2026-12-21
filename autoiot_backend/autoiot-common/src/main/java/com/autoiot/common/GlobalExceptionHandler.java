package com.autoiot.common;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Void>> handleBusiness(BusinessException e) {
        return ResponseEntity.status(statusFor(e.getCode()))
                .body(Result.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return ResponseEntity.badRequest().body(Result.fail(ResultCode.PARAM_ERROR, msg));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Void>> handleBind(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("；"));
        return ResponseEntity.badRequest().body(Result.fail(ResultCode.PARAM_ERROR, msg));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<Result<Void>> handleRequestFormat(Exception e) {
        log.debug("Invalid request format: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(Result.fail(ResultCode.PARAM_ERROR, "请求参数格式不正确"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Void>> handleDataIntegrity(DataIntegrityViolationException e) {
        log.warn("Data integrity violation", e);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Result.fail(ResultCode.CONFLICT, "数据冲突，请刷新后重试"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleOther(Exception e) {
        log.error("Unhandled server exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.fail(ResultCode.FAIL, "系统异常，请稍后重试"));
    }

    private HttpStatus statusFor(int code) {
        return switch (code) {
            case ResultCode.UNAUTHORIZED, ResultCode.LOGIN_FAIL -> HttpStatus.UNAUTHORIZED;
            case ResultCode.LOGIN_RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case ResultCode.FORBIDDEN, ResultCode.USER_DISABLED, ResultCode.DEVICE_OUT_OF_SCOPE -> HttpStatus.FORBIDDEN;
            case ResultCode.NOT_FOUND, ResultCode.PROJECT_NOT_FOUND, ResultCode.DICT_NOT_FOUND,
                    ResultCode.DEVICE_TYPE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ResultCode.USER_EXISTS, ResultCode.PROJECT_NAME_LOCKED, ResultCode.PROJECT_HAS_REFERENCES,
                    ResultCode.CONFLICT, ResultCode.DEVICE_TYPE_IN_USE,
                    ResultCode.DEVICE_MAC_EXISTS, ResultCode.DEVICE_HAS_BANDWIDTH -> HttpStatus.CONFLICT;
            case ResultCode.PARAM_ERROR, ResultCode.DEVICE_IMMUTABLE_FIELD -> HttpStatus.BAD_REQUEST;
            case ResultCode.TOO_MANY_REQUESTS -> HttpStatus.TOO_MANY_REQUESTS;
            case ResultCode.DEVICE_SN_GENERATE_FAILED, ResultCode.FAIL -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}

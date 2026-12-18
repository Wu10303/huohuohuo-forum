package com.huohuohuo.forum.exception;

import com.huohuohuo.forum.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 约定：业务校验统一抛 {@code new RuntimeException("提示")}，其精确类型就是 RuntimeException。
     * 其它子类（DataAccessException、NullPointerException 等）属于系统异常，
     * 不能把内部错误信息（可能含 SQL、文件路径）返回给前端。
     */
    @ExceptionHandler(RuntimeException.class)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        if (e.getClass() == RuntimeException.class) {
            log.warn("业务校验未通过: {}", e.getMessage());
            return Result.error(e.getMessage());
        }
        log.error("系统异常", e);
        return Result.error("系统异常，请稍后重试");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error("系统异常，请稍后重试");
    }
}

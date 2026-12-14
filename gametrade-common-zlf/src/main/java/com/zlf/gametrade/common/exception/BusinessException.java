package com.zlf.gametrade.common.exception;

import com.zlf.gametrade.common.result.ResultCode;
import lombok.Getter;

import java.io.Serial;

/**
 * 业务异常（zlf / WEFW-XYES）。
 *
 * <p>业务校验不通过时抛出，由 {@link GlobalExceptionHandler} 统一转换为标准响应。</p>
 *
 * @author zlf
 */
@Getter
public class BusinessException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 业务错误码 */
    private final int code;

    /** HTTP 状态码 */
    private final int httpStatus;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
        this.httpStatus = resultCode.getHttpStatus();
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
        this.httpStatus = resultCode.getHttpStatus();
    }

    public BusinessException(int code, int httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }
}

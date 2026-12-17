package com.family.heritage.exception;

import com.family.heritage.common.ResultCode;
import lombok.Getter;

/**
 * 业务异常：携带错误码，由 GlobalExceptionHandler 统一转为响应体
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(ResultCode rc) {
        super(rc.getMessage());
        this.code = rc.getCode();
    }

    public BizException(ResultCode rc, String message) {
        super(message);
        this.code = rc.getCode();
    }
}

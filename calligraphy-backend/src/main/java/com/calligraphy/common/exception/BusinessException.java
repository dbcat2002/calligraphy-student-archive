package com.calligraphy.common.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String message) {
        this(5000, message);
    }

    public static BusinessException param(String message) {
        return new BusinessException(1001, message);
    }

    public static BusinessException biz(int code, String message) {
        return new BusinessException(code, message);
    }

    public static BusinessException perm() {
        return new BusinessException(4030, "无操作权限");
    }

    public static BusinessException perm(String message) {
        return new BusinessException(4031, message);
    }

    public static BusinessException relation(String message) {
        return new BusinessException(4032, message);
    }

    public static BusinessException state(String message) {
        return new BusinessException(3001, message);
    }
}

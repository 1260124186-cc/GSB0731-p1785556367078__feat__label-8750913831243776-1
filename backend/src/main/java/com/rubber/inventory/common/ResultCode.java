package com.rubber.inventory.common;

import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // 认证相关 1xxx
    UNAUTHORIZED(1001, "未登录或登录已过期"),
    FORBIDDEN(1002, "无权限访问"),
    BAD_CREDENTIALS(1003, "用户名或密码错误"),
    ACCOUNT_DISABLED(1004, "账户已被禁用"),
    TOKEN_EXPIRED(1005, "Token已过期"),
    TOKEN_INVALID(1006, "Token无效"),

    // 参数校验 2xxx
    PARAM_ERROR(2001, "参数错误"),
    PARAM_MISS(2002, "参数缺失"),
    PARAM_TYPE_ERROR(2003, "参数类型错误"),

    // 业务错误 3xxx
    DATA_NOT_FOUND(3001, "数据不存在"),
    DATA_ALREADY_EXISTS(3002, "数据已存在"),
    DATA_CANNOT_DELETE(3003, "数据无法删除，存在关联引用"),
    STOCK_NOT_ENOUGH(3004, "库存不足"),
    STOCK_EXCEED_LIMIT(3005, "库存超过上限"),

    // 系统错误 5xxx
    SYSTEM_ERROR(5000, "系统错误"),
    SERVICE_UNAVAILABLE(5001, "服务不可用");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}

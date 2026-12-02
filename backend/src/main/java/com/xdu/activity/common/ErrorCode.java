package com.xdu.activity.common;

import org.springframework.http.HttpStatus;

/**
 * 全局业务错误码定义（对应项目报告表 4-1）。
 */
public enum ErrorCode {

    SUCCESS(0, HttpStatus.OK, "请求处理成功"),

    BAD_REQUEST(40001, HttpStatus.BAD_REQUEST, "请求参数缺失或字段格式不合法"),
    INVALID_TIME_RANGE(40002, HttpStatus.BAD_REQUEST, "时间逻辑冲突"),
    INVALID_ATTACHMENT(40003, HttpStatus.BAD_REQUEST, "附件格式不在白名单内或超过 10 MB 限制"),
    INVALID_COLLEGE(40004, HttpStatus.BAD_REQUEST, "学院字典项不存在或已被停用"),

    UNAUTHORIZED(40101, HttpStatus.UNAUTHORIZED, "管理员未登录、会话过期或账号已被禁用"),
    FORBIDDEN(40301, HttpStatus.FORBIDDEN, "无权操作目标活动或越权访问受控资源"),
    NOT_FOUND(40401, HttpStatus.NOT_FOUND, "目标资源不存在"),

    DUPLICATE_REGISTRATION(40901, HttpStatus.CONFLICT, "该手机号已报名本活动，请勿重复提交"),
    CAPACITY_FULL(40902, HttpStatus.CONFLICT, "活动报名名额已满"),
    DUPLICATE_CHECKIN(40903, HttpStatus.CONFLICT, "该报名记录已完成签到，请勿重复签到"),
    CONFLICT_VERSION_OR_CAPACITY(40904, HttpStatus.CONFLICT, "并发编辑冲突或人数上限低于当前已报名人数"),

    POSTER_OR_ACTIVITY_GONE(41001, HttpStatus.GONE, "宣传页已撤销、超出有效期或活动已删除"),

    INVALID_CHECKIN_TOKEN(42201, HttpStatus.UNPROCESSABLE_ENTITY, "动态签到令牌无效、跨活动不匹配、已撤销或超过 30 秒有效期"),
    INVALID_GEO_LOCATION(42202, HttpStatus.UNPROCESSABLE_ENTITY, "定位信息无效、精度不足或超出活动签到围栏"),

    TOO_MANY_REQUESTS(42901, HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁，请稍后重试"),
    INTERNAL_ERROR(50000, HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误，请稍后重试");

    private final int code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(int code, HttpStatus httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}

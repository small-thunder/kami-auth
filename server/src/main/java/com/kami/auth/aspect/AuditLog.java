package com.kami.auth.aspect;

import java.lang.annotation.*;

/**
 * 后台接口审计注解：自动写 admin_log
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {
    /** 操作名 */
    String value();
    /** 目标资源类型：card / device / product / admin / system */
    String targetType() default "";
    /** SpEL：目标 id，例如 "#id" 或 "#req.id" */
    String targetIdExpr() default "";
}

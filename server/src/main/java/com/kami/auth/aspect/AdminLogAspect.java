package com.kami.auth.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kami.auth.modules.admin.entity.AdminLog;
import com.kami.auth.modules.admin.service.AdminLogService;
import com.kami.auth.security.AdminPrincipal;
import com.kami.auth.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AdminLogAspect {

    private final AdminLogService adminLogService;
    private final ObjectMapper om = new ObjectMapper();
    private final ExpressionParser parser = new SpelExpressionParser();
    private final DefaultParameterNameDiscoverer disc = new DefaultParameterNameDiscoverer();

    @Around("@annotation(audit)")
    public Object around(ProceedingJoinPoint pjp, AuditLog audit) throws Throwable {
        long start = System.currentTimeMillis();
        Throwable err = null;
        Object ret = null;
        try {
            ret = pjp.proceed();
            return ret;
        } catch (Throwable t) {
            err = t;
            throw t;
        } finally {
            try {
                save(pjp, audit, err);
            } catch (Exception e) {
                log.warn("audit log save fail: {}", e.getMessage());
            }
            if (log.isDebugEnabled()) {
                log.debug("[audit] {} cost={}ms", audit.value(), System.currentTimeMillis() - start);
            }
        }
    }

    private void save(ProceedingJoinPoint pjp, AuditLog audit, Throwable err) {
        AdminLog row = new AdminLog();
        var ctx = SecurityContextHolder.getContext().getAuthentication();
        if (ctx != null && ctx.getPrincipal() instanceof AdminPrincipal p) {
            row.setAdminId(p.getId());
            row.setAdminName(p.getUsername());
        }
        row.setAction(audit.value());
        row.setTargetType(audit.targetType().isEmpty() ? null : audit.targetType());

        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            row.setIp(SecurityUtils.clientIp(req));
            row.setUserAgent(req.getHeader("User-Agent"));
        }

        // targetId via SpEL
        if (!audit.targetIdExpr().isEmpty()) {
            try {
                MethodSignature sig = (MethodSignature) pjp.getSignature();
                MethodBasedEvaluationContext ec = new MethodBasedEvaluationContext(
                        pjp.getTarget(), sig.getMethod(), pjp.getArgs(), disc);
                Object v = parser.parseExpression(audit.targetIdExpr()).getValue(ec);
                if (v != null) row.setTargetId(String.valueOf(v));
            } catch (Exception ignore) {}
        }

        try {
            Object[] args = pjp.getArgs();
            if (args != null && args.length > 0) {
                row.setRequestData(om.writeValueAsString(safeArgs(args)));
            }
        } catch (Exception ignore) {}

        row.setResult((byte) (err == null ? 1 : 0));
        if (err != null) {
            String msg = err.getMessage();
            row.setError(msg == null ? err.getClass().getSimpleName()
                    : msg.substring(0, Math.min(msg.length(), 500)));
        }
        adminLogService.saveAsync(row);
    }

    private Object[] safeArgs(Object[] args) {
        Object[] out = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            Object a = args[i];
            if (a instanceof HttpServletRequest || a instanceof jakarta.servlet.http.HttpServletResponse) {
                out[i] = a.getClass().getSimpleName();
            } else out[i] = a;
        }
        return out;
    }
}

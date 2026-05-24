package com.example.worldapi.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 方法耗時統計 AOP。
 * <p>
 * 對 {@code com.example.worldapi.controller} 下所有方法做環繞通知 (Around)，
 * 印出執行時間，方便觀察 API 效能。
 * </p>
 */
@Slf4j
@Aspect
@Component
public class TimingAspect {

    /** 攔截 controller 套件下所有方法 */
    @Around("execution(* com.example.worldapi.controller..*(..))")
    public Object timing(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            // proceed() = 真正呼叫原本的方法
            return pjp.proceed();
        } finally {
            long cost = System.currentTimeMillis() - start;
            String className = pjp.getSignature().getDeclaringType().getSimpleName();
            String methodName = pjp.getSignature().getName();
            log.info("[TimingAspect] {}.{} executed in {}ms", className, methodName, cost);
        }
    }
}

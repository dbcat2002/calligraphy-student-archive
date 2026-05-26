package com.calligraphy.common.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {
    String action();
    String target();
    boolean recordDiff() default false;
}

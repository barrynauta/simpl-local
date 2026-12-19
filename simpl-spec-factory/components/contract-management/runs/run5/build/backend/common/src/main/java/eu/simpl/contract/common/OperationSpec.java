package eu.simpl.contract.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Media type rules of one operation (D29), checked in the order of D28 before the body is read. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationSpec {

    enum Body {
        NONE,
        JSON_REQUIRED,
        JSON_OPTIONAL,
        MULTIPART
    }

    Body body() default Body.NONE;

    /** True when the operation may also answer text/plain (GET .../file, D54). */
    boolean textAllowed() default false;
}

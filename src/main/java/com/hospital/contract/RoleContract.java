package com.hospital.contract;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a fine-grained architectural role interface at a real domain seam (CO3 ISP + DIP).
 * Checked by reflection-based architectural fitness tests in {@code SolidAndPatternsTest}
 * so design rules become automated test failures rather than runtime reflection magic.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface RoleContract {
    String actor();
}

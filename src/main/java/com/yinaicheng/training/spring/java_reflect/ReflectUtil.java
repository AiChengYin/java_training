package com.yinaicheng.training.spring.java_reflect;
import java.lang.reflect.Field;

public class ReflectUtil {

    /**
     * 修改字段值（支持 private / static）
     *
     * @param target 实例对象，修改 static 字段时可以传 null
     * @param clazz  类对象
     * @param fieldName 字段名
     * @param newValue 新值
     */
    public static void setFieldValue(
            Object target,
            Class<?> clazz,
            String fieldName,
            Object newValue
    ) throws Exception {

        // 1. 拿到字段，修改私有字段只能用 getDeclaredField
        Field field = clazz.getDeclaredField(fieldName);

        // 2. 关闭 Java 访问检查（突破 private），“我知道这是 private，但我作为框架/底层代码，强行访问”
        field.setAccessible(true);

        // 3. 赋值
        field.set(target, newValue);
    }
}

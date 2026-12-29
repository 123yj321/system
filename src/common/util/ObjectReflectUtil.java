package common.util;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用反射对象工具（V4.3，纯 JDK 原生反射，无第三方依赖）。
 *
 * <p>静态工具类：私有构造禁止实例化，所有方法 public static。
 * 内部捕获反射相关异常（IllegalAccessException / InvocationTargetException / NoSuchMethodException 等），
 * 做安全降级，不中断业务流程；不对外暴露底层堆栈。
 *
 * <p>职责单一：只承担对象反射相关的通用能力（序列化、拷贝、判空），不包含任何业务逻辑。
 * 开闭原则：新增实体类无需修改工具代码即可直接复用。
 */
public class ObjectReflectUtil {

    private ObjectReflectUtil() {
        // 工具类禁止实例化
    }

    /**
     * 反射把对象转为可读字符串：遍历对象所有 getter 方法，读取字段值拼接。
     * <ul>
     *   <li>空对象直接返回 ""；</li>
     *   <li>字段值为 null 显示 "null"；</li>
     *   <li>简单类型（String / Number / 枚举等 JDK 类型）直接 toString，不反射展开；</li>
     *   <li>反射失败时回退到对象默认 toString()，不抛异常。</li>
     * </ul>
     * 用途：日志切面中把入参、返回数据转为字符串存入日志。
     */
    public static String objectToString(Object obj) {
        if (obj == null) {
            return "";
        }
        if (isSimpleType(obj.getClass())) {
            return String.valueOf(obj);
        }
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(obj.getClass().getSimpleName()).append("{");
            boolean first = true;
            for (Method getter : getAllGetters(obj.getClass())) {
                if (!first) {
                    sb.append(", ");
                }
                first = false;
                String propName = resolvePropertyName(getter.getName());
                Object value = getter.invoke(obj);
                sb.append(propName).append("=").append(value == null ? "null" : value);
            }
            sb.append("}");
            return sb.toString();
        } catch (IllegalAccessException | InvocationTargetException e) {
            // 反射失败安全降级
            return obj.toString();
        }
    }

    /**
     * 通用对象属性拷贝：同名、类型兼容字段自动复制到 target 新实例。
     * <ul>
     *   <li>遍历 source 的 getter、target 的 setter；字段名一致且类型兼容则赋值；</li>
     *   <li>忽略不存在的字段、类型不匹配字段，不抛异常，仅跳过；</li>
     *   <li>失败返回 null。</li>
     * </ul>
     */
    public static <T> T copyProperties(Object source, Class<T> targetCls) {
        if (source == null || targetCls == null) {
            return null;
        }
        try {
            T target = targetCls.getDeclaredConstructor().newInstance();
            for (Method getter : getAllGetters(source.getClass())) {
                String propName = resolvePropertyName(getter.getName());
                Method setter = findSetter(targetCls, propName, getter.getReturnType());
                if (setter == null) {
                    continue;
                }
                try {
                    Object value = getter.invoke(source);
                    setter.invoke(target, value);
                } catch (IllegalAccessException | InvocationTargetException | IllegalArgumentException ignore) {
                    // 类型不兼容等，跳过该字段
                }
            }
            return target;
        } catch (ReflectiveOperationException e) {
            // 目标无无参构造等，安全降级
            return null;
        }
    }

    /**
     * 反射判断对象所有成员字段是否全部为空（忽略静态字段）。
     * <ul>
     *   <li>空对象视为全空，返回 true；</li>
     *   <li>存在任意非 null 字段返回 false；</li>
     *   <li>反射失败保守返回 false。</li>
     * </ul>
     * 业务场景：校验传入对象是否为空，简化参数校验。
     */
    public static boolean isAllFieldNull(Object obj) {
        if (obj == null) {
            return true;
        }
        try {
            for (Field field : getAllInstanceFields(obj.getClass())) {
                field.setAccessible(true);
                if (field.get(obj) != null) {
                    return false;
                }
            }
            return true;
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    // ===================== 内部辅助 =====================

    /** 简单类型直接用 toString，避免对 String、枚举、包装类等做无意义的反射展开 */
    private static boolean isSimpleType(Class<?> clazz) {
        if (clazz.isPrimitive() || clazz.isEnum()) {
            return true;
        }
        String name = clazz.getName();
        return name.startsWith("java.") || name.startsWith("javax.");
    }

    /** 收集类的所有 getter（无参、get/is 前缀，排除 getClass），包含父类继承的公开 getter */
    private static List<Method> getAllGetters(Class<?> clazz) {
        List<Method> getters = new ArrayList<>();
        for (Method m : clazz.getMethods()) {
            if (m.getParameterCount() != 0) {
                continue;
            }
            String name = m.getName();
            if ("getClass".equals(name)) {
                continue;
            }
            if (name.startsWith("get") && name.length() > 3) {
                getters.add(m);
            } else if (name.startsWith("is") && name.length() > 2 && isBooleanLike(m.getReturnType())) {
                getters.add(m);
            }
        }
        return getters;
    }

    private static boolean isBooleanLike(Class<?> type) {
        return type == boolean.class || type == Boolean.class;
    }

    /** getter 方法名 → 属性名（getXxx/isXxx → xxx） */
    private static String resolvePropertyName(String getterName) {
        if (getterName.startsWith("is")) {
            return decapitalize(getterName.substring(2));
        }
        return decapitalize(getterName.substring(3));
    }

    /** 首字母小写；连续大写（如 URL）保持原样，符合 JavaBean 规范 */
    private static String decapitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        if (s.length() > 1 && Character.isUpperCase(s.charAt(1))) {
            return s;
        }
        return Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** 在 targetCls 中查找名为 setXxx、参数类型与 getter 返回类型兼容的 setter */
    private static Method findSetter(Class<?> targetCls, String propName, Class<?> getterReturnType) {
        String setterName = "set" + capitalize(propName);
        for (Method m : targetCls.getMethods()) {
            if (!m.getName().equals(setterName) || m.getParameterCount() != 1) {
                continue;
            }
            if (isTypeCompatible(m.getParameterTypes()[0], getterReturnType)) {
                return m;
            }
        }
        return null;
    }

    /** 类型兼容：setter 形参可赋 getter 返回值（含基本类型与对应包装类互转） */
    private static boolean isTypeCompatible(Class<?> paramType, Class<?> returnType) {
        if (paramType.isAssignableFrom(returnType)) {
            return true;
        }
        return unwrap(paramType) == unwrap(returnType);
    }

    private static Class<?> unwrap(Class<?> type) {
        if (type == Integer.class) return int.class;
        if (type == Long.class) return long.class;
        if (type == Boolean.class) return boolean.class;
        if (type == Double.class) return double.class;
        if (type == Float.class) return float.class;
        if (type == Short.class) return short.class;
        if (type == Byte.class) return byte.class;
        if (type == Character.class) return char.class;
        return type;
    }

    /** 收集类及其父类（到 Object 为止）的所有实例（非静态）字段 */
    private static List<Field> getAllInstanceFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Class<?> c = clazz;
        while (c != null && c != Object.class) {
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers())) {
                    fields.add(f);
                }
            }
            c = c.getSuperclass();
        }
        return fields;
    }
}

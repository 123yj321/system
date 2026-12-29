package common;

import common.annotation.OperationLog;
import common.util.ObjectReflectUtil;
import common.util.ThreadPoolUtil;
import dao.DaoFactory;
import entity.OperationLogRecord;
import entity.User;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 简易日志切面（V4.2，纯 JDK 反射实现，不依赖 Spring/AspectJ）。
 *
 * 职责（横切关注点，与业务解耦）：
 *   1. 接收目标对象、目标方法名、入参、当前登录用户；
 *   2. 通过反射读取目标方法上的 @OperationLog 注解，无注解则跳过日志、仅执行业务；
 *   3. 反射执行业务方法，捕获返回结果或异常；
 *   4. 组装 OperationLogRecord（操作人 / 入参 / 返回 / 异常），调用 OperationLogDao 持久化；
 *   5. 把业务方法的执行结果（Result）原样返回给上层 Controller，不干扰业务。
 *
 * 调用方式：Controller 不再直连 service 方法，统一 LogAspect.invoke(service, "方法名", 入参数组, currentUser)。
 */
public class LogAspect {

    private LogAspect() {
    }

    /**
     * 切面统一入口：执行业务方法并按需记录日志，返回值与业务方法完全一致。
     *
     * @param target      目标对象（通常是 Service 单例）
     * @param methodName  目标方法名
     * @param args        方法入参数组（无参传空数组）
     * @param currentUser 当前登录用户（登录/注册时尚未登录可传 null，切面会尝试从返回值解析操作人）
     * @param <T>         业务方法返回类型
     * @return 业务方法的原始返回值
     */
    @SuppressWarnings("unchecked")
    public static <T> T invoke(Object target, String methodName, Object[] args, User currentUser) {
        if (args == null) {
            args = new Object[0];
        }
        Method method = findMethod(target.getClass(), methodName, args.length);
        if (method == null) {
            // 找不到方法属于编程错误，直接抛出避免静默失败
            throw new RuntimeException("LogAspect 找不到目标方法：" + target.getClass().getName() + "." + methodName);
        }

        OperationLog annotation = readAnnotation(method, target.getClass());
        Object result = null;
        Throwable error = null;

        try {
            result = method.invoke(target, args);
        } catch (InvocationTargetException e) {
            // 反射会把业务异常包一层，取其 cause 还原真实异常
            error = e.getCause() != null ? e.getCause() : e;
        } catch (IllegalAccessException e) {
            error = e;
        }

        // 被 @OperationLog 标记才记录日志；日志失败绝不能影响业务
        if (annotation != null) {
            trySaveLog(method, annotation, args, currentUser, result, error);
        }

        // 原样还原异常，保证业务行为不受切面干扰
        if (error != null) {
            throwUnchecked(error);
        }
        return (T) result;
    }

    // ===== 反射辅助：按方法名 + 参数个数定位（本项目 Service 无重载，个数匹配即可，兼容基本类型参数）=====
    private static Method findMethod(Class<?> clazz, String name, int paramCount) {
        for (Method m : clazz.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == paramCount) {
                return m;
            }
        }
        return null;
    }

    /** 优先取实现类方法上的注解，取不到再查其实现的接口方法（兼容注解标注在接口上的写法） */
    private static OperationLog readAnnotation(Method method, Class<?> targetClass) {
        OperationLog ann = method.getAnnotation(OperationLog.class);
        if (ann != null) {
            return ann;
        }
        for (Class<?> iface : targetClass.getInterfaces()) {
            try {
                Method im = iface.getMethod(method.getName(), method.getParameterTypes());
                ann = im.getAnnotation(OperationLog.class);
                if (ann != null) {
                    return ann;
                }
            } catch (NoSuchMethodException ignore) {
                // 接口无该方法，跳过
            }
        }
        return null;
    }

    private static void trySaveLog(Method method, OperationLog annotation, Object[] args,
                                   User currentUser, Object result, Throwable error) {
        try {
            String logId = UUID.randomUUID().toString();
            String username = resolveOperator(currentUser, result, args);
            LocalDateTime operateTime = LocalDateTime.now();
            String methodFullName = method.getDeclaringClass().getSimpleName() + "." + method.getName();
            String params = serializeParams(method.getName(), args);
            String resultInfo = serializeResult(result);
            String exceptionMsg = error == null ? ""
                    : error.getClass().getSimpleName() + ": " + error.getMessage();

            final OperationLogRecord record = new OperationLogRecord(logId, username, operateTime,
                    methodFullName, annotation.value(), params, resultInfo, exceptionMsg);
            // V5.0 异步日志写入：组装好日志后提交线程池后台落盘，不阻塞业务主流程；
            // 日志失败（含异步线程内异常）必须静默，不得影响业务主流程
            ThreadPoolUtil.execute(() -> {
                try {
                    DaoFactory.getOperationLogDao().add(record);
                } catch (Exception ignore) {
                    // 异步日志失败静默
                }
            });
        } catch (Exception ignore) {
            // 日志组装失败必须静默，不得影响业务主流程
        }
    }

    /**
     * 解析操作人：
     *   1) 当前登录用户优先；
     *   2) 登录/注册时 currentUser 为 null，则从返回 Result 的 data（User）中取用户名；
     *   3) 仍取不到（如登录失败），回退到第一个字符串入参（通常是用户名）；
     *   4) 最后兜底“未知用户”。
     */
    private static String resolveOperator(User currentUser, Object result, Object[] args) {
        if (currentUser != null && currentUser.getUsername() != null) {
            return currentUser.getUsername();
        }
        if (result instanceof Result) {
            Object data = ((Result<?>) result).getData();
            if (data instanceof User && ((User) data).getUsername() != null) {
                return ((User) data).getUsername();
            }
        }
        if (args != null && args.length > 0 && args[0] instanceof String) {
            return (String) args[0];
        }
        return "未知用户";
    }

    /**
     * 入参序列化（安全脱敏）：
     *   - User 对象只打印用户名（避免泄露密码）；
     *   - login/register 的第 2 个参数（密码）打码。
     */
    private static String serializeParams(String methodName, Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        String[] parts = new String[args.length];
        for (int i = 0; i < args.length; i++) {
            if (("login".equals(methodName) || "register".equals(methodName)) && i == 1) {
                parts[i] = "***";
            } else if (args[i] instanceof User) {
                parts[i] = "User{username=" + ((User) args[i]).getUsername() + "}";
            } else {
                // 通用实体/对象入参：通过反射工具序列化，无需为每个实体单独写 toString 拼接
                parts[i] = ObjectReflectUtil.objectToString(args[i]);
            }
        }
        return "[" + String.join(", ", parts) + "]";
    }

    /** 返回值序列化：Result 只打印 success/msg/data 类型，不展开 data 内容（避免泄露密码等敏感字段） */
    private static String serializeResult(Object result) {
        if (result == null) {
            return "void";
        }
        if (result instanceof Result) {
            Result<?> r = (Result<?>) result;
            String dataType = r.getData() == null ? "null" : r.getData().getClass().getSimpleName();
            return "Result{success=" + r.isSuccess() + ", msg=" + r.getMsg() + ", data=" + dataType + "}";
        }
        // 非 Result 返回值：通过反射工具序列化
        return ObjectReflectUtil.objectToString(result);
    }

    /** 不修改方法签名地抛出受检/非受检异常（泛型擦除技巧） */
    private static void throwUnchecked(Throwable t) {
        LogAspect.<RuntimeException>throwAs(t);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void throwAs(Throwable t) throws T {
        throw (T) t;
    }
}

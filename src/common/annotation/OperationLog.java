package common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义操作日志注解（V4.2 无侵入自动日志）。
 *
 * 仅标注在业务方法上；运行时保留，供 LogAspect 通过反射读取：
 *   - value()：操作描述，例如 "新增校园资源"、"提交预约申请"。
 *
 * 被标注的方法执行时，LogAspect 自动采集操作人、入参、返回结果、异常信息并持久化，
 * 业务主体代码无需编写任何日志逻辑（AOP 横切关注点与业务解耦）。
 * 未标注的方法经切面调用时仅正常执行业务、不记录日志。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /** 操作描述 */
    String value();
}

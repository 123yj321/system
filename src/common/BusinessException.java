package common;

/**
 * 业务异常父类（V1.4 自定义异常 / V4.0 MVC 归入 Model-common 层）
 * 继承运行时异常，所有业务子异常统一继承此类，
 * 便于程序入口统一捕获，屏蔽底层堆栈，仅输出中文友好提示。
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

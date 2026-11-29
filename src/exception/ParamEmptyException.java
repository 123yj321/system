package exception;

/**
 * 参数为空 / 参数不合法异常（数据校验失败时抛出）
 */
public class ParamEmptyException extends BusinessException {
    public ParamEmptyException() {
        super("参数为空！");
    }

    public ParamEmptyException(String message) {
        super(message);
    }
}

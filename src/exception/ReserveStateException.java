package exception;

/**
 * 预约状态非法异常（对不允许的状态执行操作时抛出，如取消已驳回的预约）
 */
public class ReserveStateException extends BusinessException {
    public ReserveStateException() {
        super("预约状态非法！");
    }

    public ReserveStateException(String message) {
        super(message);
    }
}

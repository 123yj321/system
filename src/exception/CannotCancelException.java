package exception;

/**
 * 预约不可取消异常（当前预约状态不允许取消，如已驳回 / 已取消）
 */
public class CannotCancelException extends BusinessException {
    public CannotCancelException() {
        super("该预约当前状态不可取消！");
    }

    public CannotCancelException(String message) {
        super(message);
    }
}

package exception;

/**
 * 权限不足异常（学生尝试执行管理员操作时抛出）
 */
public class NoPermissionException extends BusinessException {
    public NoPermissionException() {
        super("权限不足，禁止执行该操作！");
    }

    public NoPermissionException(String message) {
        super(message);
    }
}

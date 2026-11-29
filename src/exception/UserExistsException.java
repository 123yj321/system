package exception;

/**
 * 用户已存在异常（注册查重失败时抛出）
 */
public class UserExistsException extends BusinessException {
    public UserExistsException() {
        super("用户已存在！");
    }

    public UserExistsException(String message) {
        super(message);
    }
}

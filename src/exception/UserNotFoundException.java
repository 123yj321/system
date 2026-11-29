package exception;

/**
 * 用户不存在异常（登录时查无此用户抛出）
 */
public class UserNotFoundException extends BusinessException {
    public UserNotFoundException() {
        super("用户不存在！");
    }

    public UserNotFoundException(String message) {
        super(message);
    }
}

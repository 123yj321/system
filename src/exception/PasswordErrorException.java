package exception;

/**
 * 密码错误异常（登录时密码不匹配抛出）
 */
public class PasswordErrorException extends BusinessException {
    public PasswordErrorException() {
        super("密码错误！");
    }

    public PasswordErrorException(String message) {
        super(message);
    }
}

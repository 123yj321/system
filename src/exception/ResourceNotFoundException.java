package exception;

/**
 * 资源不存在异常（按 ID 查找资源失败时抛出）
 */
public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException() {
        super("资源不存在！");
    }

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

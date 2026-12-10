package exception;

/**
 * 资源被占用异常（预约提交时资源处于 OCCUPIED 状态，禁止预约）
 */
public class ResourceOccupiedException extends BusinessException {
    public ResourceOccupiedException() {
        super("资源已被占用，不可预约！");
    }

    public ResourceOccupiedException(String message) {
        super(message);
    }
}

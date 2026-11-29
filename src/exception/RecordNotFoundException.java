package exception;

/**
 * 预约记录不存在异常（按 recordId 查找失败时抛出）
 */
public class RecordNotFoundException extends BusinessException {
    public RecordNotFoundException() {
        super("预约记录不存在！");
    }

    public RecordNotFoundException(String message) {
        super(message);
    }
}

package exception;

/**
 * 预约时间冲突异常（同一资源已通过预约时间段重叠时抛出）
 */
public class ReserveConflictException extends BusinessException {
    public ReserveConflictException() {
        super("预约时间冲突！");
    }

    public ReserveConflictException(String message) {
        super(message);
    }
}

package entity;

/**
 * 资源预约统计数据传输对象（V4.1 高阶 Stream 统计）。
 * 仅用于承载统计结果、在各层之间传输，不持久化、不包含业务逻辑（单一职责原则）。
 * 统计口径：
 *   totalApplyCount = 该资源全部预约申请次数（含待审核/通过/驳回/取消）
 *   passCount       = 审核通过次数
 *   rejectCount     = 驳回次数
 *   cancelCount     = 取消次数
 *   passRate        = 通过率 = passCount / totalApplyCount（总申请为 0 时为 0，避免除零）
 */
public class ResourceStatDTO {

    private String resourceId;       // 资源编号
    private String resourceName;     // 资源名称（资源已删除时为“资源已删除”）
    private long totalApplyCount;    // 总预约申请次数
    private long passCount;          // 审核通过次数
    private long rejectCount;        // 驳回次数
    private long cancelCount;        // 取消次数
    private double passRate;         // 通过率

    public ResourceStatDTO() {
    }

    public ResourceStatDTO(String resourceId, String resourceName, long totalApplyCount,
                           long passCount, long rejectCount, long cancelCount, double passRate) {
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.totalApplyCount = totalApplyCount;
        this.passCount = passCount;
        this.rejectCount = rejectCount;
        this.cancelCount = cancelCount;
        this.passRate = passRate;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public long getTotalApplyCount() {
        return totalApplyCount;
    }

    public void setTotalApplyCount(long totalApplyCount) {
        this.totalApplyCount = totalApplyCount;
    }

    public long getPassCount() {
        return passCount;
    }

    public void setPassCount(long passCount) {
        this.passCount = passCount;
    }

    public long getRejectCount() {
        return rejectCount;
    }

    public void setRejectCount(long rejectCount) {
        this.rejectCount = rejectCount;
    }

    public long getCancelCount() {
        return cancelCount;
    }

    public void setCancelCount(long cancelCount) {
        this.cancelCount = cancelCount;
    }

    public double getPassRate() {
        return passRate;
    }

    public void setPassRate(double passRate) {
        this.passRate = passRate;
    }

    @Override
    public String toString() {
        return String.format("资源ID=%s | 名称=%s | 总申请=%d | 通过=%d | 驳回=%d | 取消=%d | 通过率=%.2f%%",
                resourceId, resourceName, totalApplyCount, passCount, rejectCount, cancelCount, passRate * 100);
    }
}

package entity;

import enums.ReserveStatus;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 预约记录实体类（V3.0 预约核心业务）
 * 仅用于承载预约数据，不包含任何业务逻辑（单一职责原则）。
 */
public class ReserveRecord {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private String recordId;             // 预约记录唯一编号（全局唯一）
    private String resourceId;           // 关联的校园资源 ID（外键）
    private String applicantUsername;    // 申请人用户名（关联 User）
    private LocalDateTime applyTime;     // 申请时间
    private LocalDateTime reserveStartTime; // 预约使用开始时间
    private LocalDateTime reserveEndTime;   // 预约使用结束时间
    private ReserveStatus status;        // 预约状态
    private String remark;               // 预约备注（可选）
    private String rejectReason;         // 驳回原因（仅 REJECT 状态有值）
    private LocalDateTime auditTime;     // 审核时间（审核通过/驳回时回填）

    public ReserveRecord() {
    }

    public ReserveRecord(String recordId, String resourceId, String applicantUsername,
                         LocalDateTime applyTime, LocalDateTime reserveStartTime,
                         LocalDateTime reserveEndTime, ReserveStatus status, String remark) {
        this.recordId = recordId;
        this.resourceId = resourceId;
        this.applicantUsername = applicantUsername;
        this.applyTime = applyTime;
        this.reserveStartTime = reserveStartTime;
        this.reserveEndTime = reserveEndTime;
        this.status = status;
        this.remark = remark;
    }

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getApplicantUsername() {
        return applicantUsername;
    }

    public void setApplicantUsername(String applicantUsername) {
        this.applicantUsername = applicantUsername;
    }

    public LocalDateTime getApplyTime() {
        return applyTime;
    }

    public void setApplyTime(LocalDateTime applyTime) {
        this.applyTime = applyTime;
    }

    public LocalDateTime getReserveStartTime() {
        return reserveStartTime;
    }

    public void setReserveStartTime(LocalDateTime reserveStartTime) {
        this.reserveStartTime = reserveStartTime;
    }

    public LocalDateTime getReserveEndTime() {
        return reserveEndTime;
    }

    public void setReserveEndTime(LocalDateTime reserveEndTime) {
        this.reserveEndTime = reserveEndTime;
    }

    public ReserveStatus getStatus() {
        return status;
    }

    public void setStatus(ReserveStatus status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getRejectReason() {
        return rejectReason;
    }

    public void setRejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public LocalDateTime getAuditTime() {
        return auditTime;
    }

    public void setAuditTime(LocalDateTime auditTime) {
        this.auditTime = auditTime;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("预约记录{recordId='").append(recordId)
                .append("', 资源ID='").append(resourceId)
                .append("', 申请人='").append(applicantUsername)
                .append("', 申请时间=").append(applyTime == null ? "null" : applyTime.format(FMT))
                .append(", 开始=").append(reserveStartTime == null ? "null" : reserveStartTime.format(FMT))
                .append(", 结束=").append(reserveEndTime == null ? "null" : reserveEndTime.format(FMT))
                .append(", 状态=").append(status.getText()).append("(").append(status).append(")")
                .append(", 备注='").append(remark == null ? "" : remark).append("'");
        if (auditTime != null) {
            sb.append(", 审核时间=").append(auditTime.format(FMT));
        }
        if (rejectReason != null && !rejectReason.isEmpty()) {
            sb.append(", 驳回原因='").append(rejectReason).append("'");
        }
        sb.append("}");
        return sb.toString();
    }
}

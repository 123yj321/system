package service;

import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 预约业务接口（业务逻辑层：只做业务校验与流程，返回 Result）
 */
public interface ReserveService {

    Result<List<ReserveRecord>> listAll(User currentUser);

    Result<List<ReserveRecord>> listMy(User currentUser);

    Result<ReserveRecord> apply(User currentUser, String resourceId, LocalDateTime start, LocalDateTime end, String remark);

    Result<Void> cancel(User currentUser, String recordId);

    /**
     * 审核预约：pass=true 为通过，pass=false 为驳回。
     * 驳回时 rejectReason 必填，会写入记录并回填审核时间。
     */
    Result<Void> audit(User currentUser, String recordId, boolean pass, String rejectReason);

    /** 查询全部待审核（PENDING）预约，仅管理员可用 */
    Result<List<ReserveRecord>> listPending(User currentUser);

    Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr);

    // ===== V4.1 高阶 Stream 统计报表（仅管理员可用，实时内存计算，不持久化）=====

    /** 1. 按资源分组统计预约数据，按通过数(passCount)降序返回全部资源 */
    Result<List<ResourceStatDTO>> statByResource(User currentUser);

    /** 2. 资源热度排行：按通过数降序，截取 TopN（limit 截断） */
    Result<List<ResourceStatDTO>> topHotResources(User currentUser, int n);

    /** 3. 按用户分组统计个人预约：value = [总提交数, 通过数, 驳回数]，按总提交数降序保序 */
    Result<Map<String, long[]>> statByUser(User currentUser);

    /** 4. 全局预约状态汇总：4 种状态各自的总数量（无数据的状态补 0） */
    Result<Map<ReserveStatus, Long>> statGlobalOverview(User currentUser);
}

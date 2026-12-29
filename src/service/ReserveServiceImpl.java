package service;

import common.annotation.OperationLog;
import dao.DaoFactory;
import dao.ReserveDao;
import dao.ResourceDao;
import common.BusinessException;
import common.CannotCancelException;
import common.NoPermissionException;
import common.ParamEmptyException;
import common.RecordNotFoundException;
import common.ReserveConflictException;
import common.ReserveStateException;
import common.ResourceOccupiedException;
import common.Result;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * 预约业务实现：依赖 ReserveDao / ResourceDao 接口（依赖倒置）。
 * 预约与资源状态联动（审核通过占用资源、取消恢复可预约），故跨域访问 ResourceDao。
 */
public class ReserveServiceImpl implements ReserveService {

    // 饿汉式单例：全局唯一实例，避免重复创建
    private static final ReserveService INSTANCE = new ReserveServiceImpl();

    private final ReserveDao reserveDao;
    private final ResourceDao resourceDao;
    /** V5.0 并发安全：预约写操作（申请/审核/取消）共享同一把锁，保证状态机流转与资源联动的原子性 */
    private final Lock reserveLock = new ReentrantLock();

    /** 私有构造，内部经 DaoFactory 装配 DAO 单例（简单工厂 + 依赖倒置） */
    private ReserveServiceImpl() {
        this.reserveDao = DaoFactory.getReserveDao();
        this.resourceDao = DaoFactory.getResourceDao();
    }

    public static ReserveService getInstance() {
        return INSTANCE;
    }

    private void checkAdminPermission(User currentUser) {
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅管理员可执行该操作！");
        }
    }

    private void checkStudentPermission(User currentUser) {
        if (currentUser == null || !"student".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅学生可执行该操作！");
        }
    }

    /**
     * 预约状态机：唯一合法流转入口（开闭原则——新增状态只需在此扩展）。
     * 合法流转：
     *   PENDING → PASS    （审核通过）
     *   PENDING → REJECT  （审核驳回）
     *   PENDING → CANCEL  （未审核前取消）
     *   PASS    → CANCEL  （已通过预约撤销）
     * 其余跨状态变更全部非法，抛出 ReserveStateException 拦截。
     */
    private void checkTransition(ReserveStatus from, ReserveStatus to) {
        boolean legal = (from == ReserveStatus.PENDING
                && (to == ReserveStatus.PASS || to == ReserveStatus.REJECT || to == ReserveStatus.CANCEL))
                || (from == ReserveStatus.PASS && to == ReserveStatus.CANCEL);
        if (!legal) {
            throw new ReserveStateException("非法状态变更：不允许从【" + from.getText()
                    + "】变更为【" + to.getText() + "】，请按流程操作！");
        }
    }

    @Override
    public Result<List<ReserveRecord>> listAll(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<ReserveRecord> list = reserveDao.findAll().stream()
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + list.size() + " 条预约", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<ReserveRecord>> listPending(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<ReserveRecord> pending = reserveDao.findAll().stream()
                    .filter(r -> ReserveStatus.PENDING.equals(r.getStatus()))
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + pending.size() + " 条待审核预约", pending);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<ReserveRecord>> listMy(User currentUser) {
        try {
            checkStudentPermission(currentUser);
            List<ReserveRecord> mine = reserveDao.findAll().stream()
                    .filter(r -> currentUser.getUsername().equals(r.getApplicantUsername()))
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + mine.size() + " 条预约", mine);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("提交预约申请")
    public Result<ReserveRecord> apply(User currentUser, String resourceId, LocalDateTime start, LocalDateTime end, String remark) {
        try {
            checkStudentPermission(currentUser);
            // V5.0 并发安全：预约写加锁，保证 冲突检测→生成ID→写入 的 check-then-act 原子性，
            // 避免多用户并发预约时重复生成记录ID、漏检冲突导致数据错乱
            reserveLock.lock();
            try {
                CampusResource resource = resourceDao.findById(resourceId);
            if (resource == null) {
                throw new RecordNotFoundException("预约失败：资源 " + resourceId + " 不存在！");
            }
            if (ResourceService.STATUS_OCCUPIED.equals(resource.getStatus())) {
                throw new ResourceOccupiedException("预约失败：资源【" + resource.getName()
                        + "】当前已被占用（OCCUPIED），不可预约！");
            }
            if (!ResourceService.STATUS_AVAILABLE.equals(resource.getStatus())) {
                throw new ReserveStateException("预约失败：该资源当前状态为 " + resource.getStatus() + "，不可预约！");
            }

            // 校验①：起止时间不能颠倒；结束时间不能早于当前时间
            if (!end.isAfter(start)) {
                throw new ParamEmptyException("预约失败：结束时间必须晚于开始时间！");
            }
            if (end.isBefore(LocalDateTime.now())) {
                throw new ParamEmptyException("预约失败：结束时间不能早于当前时间！");
            }

            // 校验②：时间冲突——同一资源已有【已通过 PASS】的预约且时间段重叠
            boolean conflict = reserveDao.findAll().stream()
                    .anyMatch(r -> resourceId.equals(r.getResourceId())
                            && ReserveStatus.PASS.equals(r.getStatus())
                            && start.isBefore(r.getReserveEndTime())
                            && r.getReserveStartTime().isBefore(end));
            if (conflict) {
                throw new ReserveConflictException("预约失败：该资源在此时间段已有已通过的预约，时间冲突！");
            }

            ReserveRecord record = new ReserveRecord(reserveDao.generateId(), resourceId, currentUser.getUsername(),
                    LocalDateTime.now(), start, end, ReserveStatus.PENDING, remark);
                reserveDao.add(record);
                return Result.success("预约申请提交成功，等待管理员审核！", record);
            } finally {
                reserveLock.unlock();
            }
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("取消预约")
    public Result<Void> cancel(User currentUser, String recordId) {
        try {
            checkStudentPermission(currentUser);
            // V5.0 并发安全：取消写操作加锁，与 apply/audit 互斥
            reserveLock.lock();
            try {
                ReserveRecord record = reserveDao.findById(recordId);
                if (record == null) {
                    throw new RecordNotFoundException("操作失败：预约记录 " + recordId + " 不存在！");
                }
                // 权限：只能取消自己的预约
            if (!currentUser.getUsername().equals(record.getApplicantUsername())) {
                throw new NoPermissionException("取消失败：只能取消自己的预约记录！");
            }
            ReserveStatus st = record.getStatus();
            // 状态机校验：仅 PENDING / PASS 允许流转到 CANCEL
            try {
                checkTransition(st, ReserveStatus.CANCEL);
            } catch (ReserveStateException e) {
                throw new CannotCancelException("取消失败：仅【待审核】或【已通过】的预约可取消，当前状态：" + st.getText());
            }
            boolean wasPass = (st == ReserveStatus.PASS);
            record.setStatus(ReserveStatus.CANCEL);
            // 业务联动：已通过的预约被取消 → 资源状态恢复为 AVAILABLE
            if (wasPass) {
                CampusResource res = resourceDao.findById(record.getResourceId());
                if (res != null) {
                    res.setStatus(ResourceService.STATUS_AVAILABLE);
                    resourceDao.save();
                }
            }
                reserveDao.save();
                return Result.success("取消预约成功！");
            } finally {
                reserveLock.unlock();
            }
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("审核预约")
    public Result<Void> audit(User currentUser, String recordId, boolean pass, String rejectReason) {
        try {
            checkAdminPermission(currentUser);
            // V5.0 并发安全：审核写操作加锁，与 apply/cancel 互斥，保证预约状态机与资源状态联动一致
            reserveLock.lock();
            try {
                ReserveRecord record = reserveDao.findById(recordId);
                if (record == null) {
                    throw new RecordNotFoundException("操作失败：预约记录 " + recordId + " 不存在！");
                }
                // 状态机校验：仅 PENDING 可审核（通过→PASS / 驳回→REJECT），其余状态拦截
            ReserveStatus target = pass ? ReserveStatus.PASS : ReserveStatus.REJECT;
            checkTransition(record.getStatus(), target);

            if (pass) {
                record.setStatus(ReserveStatus.PASS);
                record.setAuditTime(LocalDateTime.now());
                // 业务联动：审核通过 → 资源状态置为 OCCUPIED
                CampusResource res = resourceDao.findById(record.getResourceId());
                if (res != null) {
                    res.setStatus(ResourceService.STATUS_OCCUPIED);
                    resourceDao.save();
                }
                reserveDao.save();
                return Result.success("审核通过！该资源已置为占用状态。");
            } else {
                // 驳回必须填写原因
                if (rejectReason == null || rejectReason.trim().isEmpty()) {
                    throw new ParamEmptyException("驳回失败：请填写驳回原因！");
                }
                record.setStatus(ReserveStatus.REJECT);
                record.setRejectReason(rejectReason.trim());
                record.setAuditTime(LocalDateTime.now());
                // 资源状态不变，保持可预约
                reserveDao.save();
                return Result.success("已驳回该预约申请，原因已记录，资源状态不变。");
            }
            } finally {
                reserveLock.unlock();
            }
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr) {
        try {
            checkAdminPermission(currentUser);

            final String fRid = Optional.ofNullable(resourceId).filter(s -> !s.trim().isEmpty()).map(String::trim).orElse(null);
            final String fApplicant = Optional.ofNullable(applicant).filter(s -> !s.trim().isEmpty()).map(String::trim).orElse(null);
            final ReserveStatus fStatus;
            if (statusStr == null || statusStr.trim().isEmpty()) {
                fStatus = null;
            } else {
                try {
                    fStatus = ReserveStatus.valueOf(statusStr.trim().toUpperCase());
                } catch (Exception e) {
                    throw new ParamEmptyException("状态筛选值非法，请使用 PENDING/PASS/REJECT/CANCEL！");
                }
            }

            List<ReserveRecord> result = reserveDao.findAll().stream()
                    .filter(r -> fRid == null || fRid.equals(r.getResourceId()))
                    .filter(r -> fApplicant == null || fApplicant.equals(r.getApplicantUsername()))
                    .filter(r -> fStatus == null || fStatus.equals(r.getStatus()))
                    .sorted(Comparator.comparing(ReserveRecord::getRecordId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共找到 " + result.size() + " 条预约", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    // ===================== V4.1 高阶 Stream 统计报表 =====================
    // 全部聚合逻辑使用 Stream 收集器完成，禁止 for 循环 + 手动 HashMap 计数。
    // 统计为实时内存计算，每次调用重新读取 DAO 数据并聚合，不缓存静态报表。

    /**
     * 公共构建：按 resourceId 分组 → 聚合各状态计数 → 组装 ResourceStatDTO → 按 passCount 降序。
     * 资源被删除（资源列表中查不到）时名称显示“资源已删除”；总申请为 0 时通过率为 0（避免除零）。
     */
    private List<ResourceStatDTO> buildResourceStatList(List<ReserveRecord> records, List<CampusResource> resources) {
        // 分组：按资源 ID 归集预约记录（Collectors.groupingBy）
        Map<String, List<ReserveRecord>> groupByResource = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId));

        // 聚合 + 映射 + 排序（Stream 管道，无手动计数器）
        return groupByResource.entrySet().stream()
                .map(entry -> {
                    String rid = entry.getKey();
                    List<ReserveRecord> rs = entry.getValue();
                    long total = rs.size();
                    long pass = rs.stream().filter(r -> ReserveStatus.PASS.equals(r.getStatus())).count();
                    long reject = rs.stream().filter(r -> ReserveStatus.REJECT.equals(r.getStatus())).count();
                    long cancel = rs.stream().filter(r -> ReserveStatus.CANCEL.equals(r.getStatus())).count();
                    double rate = total == 0 ? 0 : (double) pass / total;
                    String resName = resources.stream()
                            .filter(r -> rid.equals(r.getId()))
                            .findFirst()
                            .map(CampusResource::getName)
                            .orElse("资源已删除");
                    return new ResourceStatDTO(rid, resName, total, pass, reject, cancel, rate);
                })
                .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public Result<List<ResourceStatDTO>> statByResource(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<ResourceStatDTO> statList = buildResourceStatList(
                    reserveDao.findAll(), resourceDao.findAll());
            return Result.success("统计成功，共覆盖 " + statList.size() + " 个资源", statList);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<ResourceStatDTO>> topHotResources(User currentUser, int n) {
        try {
            checkAdminPermission(currentUser);
            if (n <= 0) {
                throw new ParamEmptyException("热门排行条数必须大于 0！");
            }
            // 按通过数降序后，用 limit(n) 截断 TopN
            List<ResourceStatDTO> top = buildResourceStatList(
                    reserveDao.findAll(), resourceDao.findAll()).stream()
                    .limit(n)
                    .collect(Collectors.toList());
            return Result.success("热门资源 TOP " + n + " 统计成功", top);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<Map<String, long[]>> statByUser(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<ReserveRecord> records = reserveDao.findAll();
            // 分组：按申请人归集（Collectors.groupingBy）
            Map<String, List<ReserveRecord>> byUser = records.stream()
                    .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername));

            // 聚合：value 为 [总提交数, 通过数, 驳回数]，按总提交数降序，收集到 LinkedHashMap 保序
            Map<String, long[]> result = byUser.entrySet().stream()
                    .sorted(Comparator.comparingLong(
                            (Map.Entry<String, List<ReserveRecord>> e) -> e.getValue().size()).reversed())
                    .collect(Collectors.toMap(
                            Map.Entry::getKey,
                            e -> {
                                List<ReserveRecord> rs = e.getValue();
                                long total = rs.size();
                                long pass = rs.stream()
                                        .filter(r -> ReserveStatus.PASS.equals(r.getStatus())).count();
                                long reject = rs.stream()
                                        .filter(r -> ReserveStatus.REJECT.equals(r.getStatus())).count();
                                return new long[]{total, pass, reject};
                            },
                            (a, b) -> a,
                            LinkedHashMap::new));
            return Result.success("统计成功，共覆盖 " + result.size() + " 个用户", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<Map<ReserveStatus, Long>> statGlobalOverview(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<ReserveRecord> records = reserveDao.findAll();
            // 分组计数：按状态聚合数量（groupingBy + counting 下游收集器）
            Map<ReserveStatus, Long> counts = records.stream()
                    .collect(Collectors.groupingBy(ReserveRecord::getStatus, Collectors.counting()));
            // 补全全部 4 种状态（无数据的状态补 0），全程 Stream 收集器
            Map<ReserveStatus, Long> full = Arrays.stream(ReserveStatus.values())
                    .collect(Collectors.toMap(s -> s, s -> counts.getOrDefault(s, 0L)));
            return Result.success("全局预约状态汇总成功，预约总数 " + records.size(), full);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}

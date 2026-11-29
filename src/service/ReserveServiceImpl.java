package service;

import dao.ReserveDao;
import dao.ResourceDao;
import entity.CampusResource;
import entity.ReserveRecord;
import entity.ReserveStatus;
import entity.User;
import exception.BusinessException;
import exception.NoPermissionException;
import exception.ParamEmptyException;
import exception.RecordNotFoundException;
import exception.ReserveConflictException;
import exception.ReserveStateException;
import utils.Result;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 预约业务实现：依赖 ReserveDao / ResourceDao 接口（依赖倒置）。
 * 预约与资源状态联动（审核通过占用资源、取消恢复可预约），故跨域访问 ResourceDao。
 */
public class ReserveServiceImpl implements ReserveService {

    private final ReserveDao reserveDao;
    private final ResourceDao resourceDao;

    public ReserveServiceImpl(ReserveDao reserveDao, ResourceDao resourceDao) {
        this.reserveDao = reserveDao;
        this.resourceDao = resourceDao;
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
    public Result<ReserveRecord> apply(User currentUser, String resourceId, LocalDateTime start, LocalDateTime end, String remark) {
        try {
            checkStudentPermission(currentUser);

            CampusResource resource = resourceDao.findById(resourceId);
            if (resource == null) {
                throw new RecordNotFoundException("预约失败：资源 " + resourceId + " 不存在！");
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
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<Void> cancel(User currentUser, String recordId) {
        try {
            checkStudentPermission(currentUser);
            ReserveRecord record = reserveDao.findById(recordId);
            if (record == null) {
                throw new RecordNotFoundException("操作失败：预约记录 " + recordId + " 不存在！");
            }
            // 权限：只能取消自己的预约
            if (!currentUser.getUsername().equals(record.getApplicantUsername())) {
                throw new NoPermissionException("取消失败：只能取消自己的预约记录！");
            }
            ReserveStatus st = record.getStatus();
            if (st != ReserveStatus.PENDING && st != ReserveStatus.PASS) {
                throw new ReserveStateException("取消失败：仅待审核或已通过的预约可以取消，当前状态：" + st.getText());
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
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<Void> audit(User currentUser, String recordId, boolean pass) {
        try {
            checkAdminPermission(currentUser);
            ReserveRecord record = reserveDao.findById(recordId);
            if (record == null) {
                throw new RecordNotFoundException("操作失败：预约记录 " + recordId + " 不存在！");
            }
            if (record.getStatus() != ReserveStatus.PENDING) {
                throw new ReserveStateException("审核失败：仅待审核(PENDING)的预约可以审核，当前状态：" + record.getStatus().getText());
            }
            if (pass) {
                record.setStatus(ReserveStatus.PASS);
                // 业务联动：审核通过 → 资源状态置为 OCCUPIED
                CampusResource res = resourceDao.findById(record.getResourceId());
                if (res != null) {
                    res.setStatus(ResourceService.STATUS_OCCUPIED);
                    resourceDao.save();
                }
                reserveDao.save();
                return Result.success("审核通过！该资源已置为占用状态。");
            } else {
                record.setStatus(ReserveStatus.REJECT);
                reserveDao.save();
                return Result.success("已驳回该预约申请，资源状态不变。");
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
}

package service;

import common.BusinessException;
import common.NoPermissionException;
import common.Result;
import dao.DaoFactory;
import dao.OperationLogDao;
import entity.OperationLogRecord;
import entity.User;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 操作日志查询业务实现：依赖 OperationLogDao 接口（依赖倒置）。
 * 仅做查询与权限校验，不含写操作；日志写入由 LogAspect 切面直接调用 DAO 完成。
 */
public class OperationLogServiceImpl implements OperationLogService {

    private static final OperationLogService INSTANCE = new OperationLogServiceImpl();

    private final OperationLogDao logDao;

    private OperationLogServiceImpl() {
        this.logDao = DaoFactory.getOperationLogDao();
    }

    public static OperationLogService getInstance() {
        return INSTANCE;
    }

    private void checkAdminPermission(User currentUser) {
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅管理员可查看操作日志！");
        }
    }

    @Override
    public Result<List<OperationLogRecord>> listAll(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            // Stream：按操作时间倒序（空时间排末尾），实时计算不缓存
            List<OperationLogRecord> list = logDao.findAll().stream()
                    .sorted(Comparator.comparing(OperationLogRecord::getOperateTime,
                            Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                    .collect(Collectors.toList());
            return Result.success("查询成功，共 " + list.size() + " 条操作日志", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<OperationLogRecord>> listByUsername(User currentUser, String username) {
        try {
            checkAdminPermission(currentUser);
            String kw = Optional.ofNullable(username).map(String::trim).orElse("");
            if (kw.isEmpty()) {
                return Result.fail("查询失败：请输入要筛选的用户名！");
            }
            List<OperationLogRecord> list = logDao.findAll().stream()
                    .filter(r -> kw.equals(r.getUsername()))
                    .sorted(Comparator.comparing(OperationLogRecord::getOperateTime,
                            Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                    .collect(Collectors.toList());
            return Result.success("查询成功，用户【" + kw + "】共 " + list.size() + " 条操作日志", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}

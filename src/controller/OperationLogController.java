package controller;

import common.LogAspect;
import common.Result;
import entity.OperationLogRecord;
import entity.User;
import service.OperationLogService;
import service.OperationLogServiceImpl;

import java.util.List;

/**
 * 操作日志控制器（MVC-Controller 层）。
 * 统一经 LogAspect.invoke 转发到 Service（查询方法未加 @OperationLog，仅执行不记日志）。
 */
public class OperationLogController {

    private final OperationLogService logService = OperationLogServiceImpl.getInstance();

    public Result<List<OperationLogRecord>> listAll(User currentUser) {
        return LogAspect.invoke(logService, "listAll", new Object[]{currentUser}, currentUser);
    }

    public Result<List<OperationLogRecord>> listByUsername(User currentUser, String username) {
        return LogAspect.invoke(logService, "listByUsername", new Object[]{currentUser, username}, currentUser);
    }
}

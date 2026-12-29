package service;

import common.Result;
import entity.OperationLogRecord;
import entity.User;

import java.util.List;

/**
 * 操作日志查询业务接口（V4.2）。
 * 仅管理员可查询；查询结果按操作时间倒序返回（Stream 实现）。
 */
public interface OperationLogService {

    /** 查询全部操作日志，按操作时间倒序 */
    Result<List<OperationLogRecord>> listAll(User currentUser);

    /** 按用户名筛选该用户的全部操作日志，按操作时间倒序 */
    Result<List<OperationLogRecord>> listByUsername(User currentUser, String username);
}

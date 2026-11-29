package service;

import entity.ReserveRecord;
import entity.ReserveStatus;
import entity.User;
import utils.Result;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约业务接口（业务逻辑层：只做业务校验与流程，返回 Result）
 */
public interface ReserveService {

    Result<List<ReserveRecord>> listAll(User currentUser);

    Result<List<ReserveRecord>> listMy(User currentUser);

    Result<ReserveRecord> apply(User currentUser, String resourceId, LocalDateTime start, LocalDateTime end, String remark);

    Result<Void> cancel(User currentUser, String recordId);

    Result<Void> audit(User currentUser, String recordId, boolean pass);

    Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr);
}

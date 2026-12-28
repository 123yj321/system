package controller;

import common.Result;
import entity.ReserveRecord;
import entity.User;
import service.ReserveService;
import service.ReserveServiceImpl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 预约控制器（MVC-Controller 层）
 * 接收 View 传入的参数，做简单参数校验（如时间字符串解析），
 * 调用 Service 单例，将 Result 回传给 View。
 */
public class ReserveController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReserveService reserveService = ReserveServiceImpl.getInstance();

    public Result<List<ReserveRecord>> listAll(User currentUser) {
        return reserveService.listAll(currentUser);
    }

    public Result<List<ReserveRecord>> listMy(User currentUser) {
        return reserveService.listMy(currentUser);
    }

    public Result<List<ReserveRecord>> listPending(User currentUser) {
        return reserveService.listPending(currentUser);
    }

    public Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr) {
        return reserveService.search(currentUser, resourceId, applicant, statusStr);
    }

    /**
     * 提交预约：Controller 负责把视图层读入的时间字符串解析为 LocalDateTime（参数校验），
     * 解析失败包装为 Result.fail 回传 View，不抛异常打断流程。
     */
    public Result<ReserveRecord> apply(User currentUser, String resourceId, String startStr, String endStr, String remark) {
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(startStr.trim(), TIME_FMT);
            end = LocalDateTime.parse(endStr.trim(), TIME_FMT);
        } catch (Exception e) {
            return Result.fail("时间格式错误，请使用 yyyy-MM-dd HH:mm 格式（如 2026-12-01 09:00）！");
        }
        return reserveService.apply(currentUser, resourceId, start, end, remark);
    }

    public Result<Void> cancel(User currentUser, String recordId) {
        return reserveService.cancel(currentUser, recordId);
    }

    public Result<Void> audit(User currentUser, String recordId, boolean pass, String rejectReason) {
        return reserveService.audit(currentUser, recordId, pass, rejectReason);
    }
}

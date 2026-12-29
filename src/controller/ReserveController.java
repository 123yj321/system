package controller;

import common.LogAspect;
import common.Result;
import entity.ReserveRecord;
import entity.ResourceStatDTO;
import entity.User;
import enums.ReserveStatus;
import service.ReserveService;
import service.ReserveServiceImpl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 预约控制器（MVC-Controller 层）
 * 接收 View 传入的参数，做简单参数校验（如时间字符串解析），
 * 统一经 LogAspect.invoke 调用 Service 单例，将 Result 回传给 View。
 */
public class ReserveController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ReserveService reserveService = ReserveServiceImpl.getInstance();

    public Result<List<ReserveRecord>> listAll(User currentUser) {
        return LogAspect.invoke(reserveService, "listAll", new Object[]{currentUser}, currentUser);
    }

    public Result<List<ReserveRecord>> listMy(User currentUser) {
        return LogAspect.invoke(reserveService, "listMy", new Object[]{currentUser}, currentUser);
    }

    public Result<List<ReserveRecord>> listPending(User currentUser) {
        return LogAspect.invoke(reserveService, "listPending", new Object[]{currentUser}, currentUser);
    }

    public Result<List<ReserveRecord>> search(User currentUser, String resourceId, String applicant, String statusStr) {
        return LogAspect.invoke(reserveService, "search",
                new Object[]{currentUser, resourceId, applicant, statusStr}, currentUser);
    }

    /**
     * 提交预约：Controller 负责把视图层读入的时间字符串解析为 LocalDateTime（参数校验），
     * 解析失败包装为 Result.fail 回传 View，不抛异常打断流程；解析成功后经切面调用业务方法。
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
        return LogAspect.invoke(reserveService, "apply",
                new Object[]{currentUser, resourceId, start, end, remark}, currentUser);
    }

    public Result<Void> cancel(User currentUser, String recordId) {
        return LogAspect.invoke(reserveService, "cancel", new Object[]{currentUser, recordId}, currentUser);
    }

    public Result<Void> audit(User currentUser, String recordId, boolean pass, String rejectReason) {
        return LogAspect.invoke(reserveService, "audit",
                new Object[]{currentUser, recordId, pass, rejectReason}, currentUser);
    }

    // ===== V4.1 统计报表转发（Controller 仅做参数校验与转发，不写聚合逻辑）=====

    public Result<List<ResourceStatDTO>> statByResource(User currentUser) {
        return LogAspect.invoke(reserveService, "statByResource", new Object[]{currentUser}, currentUser);
    }

    /** 热门排行：Controller 负责把视图读入的条数字符串解析为 int（参数校验），解析失败包装为 Result.fail */
    public Result<List<ResourceStatDTO>> topHotResources(User currentUser, String nStr) {
        int n;
        try {
            n = Integer.parseInt(nStr.trim());
        } catch (Exception e) {
            return Result.fail("条数格式错误，请输入正整数！");
        }
        if (n <= 0) {
            return Result.fail("热门排行条数必须大于 0！");
        }
        return LogAspect.invoke(reserveService, "topHotResources", new Object[]{currentUser, n}, currentUser);
    }

    public Result<Map<String, long[]>> statByUser(User currentUser) {
        return LogAspect.invoke(reserveService, "statByUser", new Object[]{currentUser}, currentUser);
    }

    public Result<Map<ReserveStatus, Long>> statGlobalOverview(User currentUser) {
        return LogAspect.invoke(reserveService, "statGlobalOverview", new Object[]{currentUser}, currentUser);
    }
}

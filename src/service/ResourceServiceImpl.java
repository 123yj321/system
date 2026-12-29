package service;

import common.annotation.OperationLog;
import dao.DaoFactory;
import dao.ReserveDao;
import dao.ResourceDao;
import common.BusinessException;
import common.NoPermissionException;
import common.ParamEmptyException;
import common.ResourceNotFoundException;
import common.Result;
import entity.CampusResource;
import entity.User;
import enums.ReserveStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 校园资源业务实现：依赖 ResourceDao / ReserveDao 接口（依赖倒置）。
 * 删除资源时需校验是否存在已通过(PASS)的预约，故跨域访问 ReserveDao。
 */
public class ResourceServiceImpl implements ResourceService {

    // 饿汉式单例：全局唯一实例，避免重复创建
    private static final ResourceService INSTANCE = new ResourceServiceImpl();

    private final ResourceDao resourceDao;
    private final ReserveDao reserveDao;

    /** 私有构造，内部经 DaoFactory 装配 DAO 单例（简单工厂 + 依赖倒置） */
    private ResourceServiceImpl() {
        this.resourceDao = DaoFactory.getResourceDao();
        this.reserveDao = DaoFactory.getReserveDao();
    }

    public static ResourceService getInstance() {
        return INSTANCE;
    }

    @Override
    public void initDefaultData() {
        if (resourceDao.findAll().isEmpty()) {
            resourceDao.add(new CampusResource("1", "一号会议室", "教室", STATUS_AVAILABLE, "教学楼A栋101", "可容纳20人"));
            resourceDao.add(new CampusResource("2", "302实验室", "实验室", STATUS_OCCUPIED, "实验楼302", "配有计算机"));
            resourceDao.add(new CampusResource("3", "投影仪A", "设备", STATUS_DISABLED, "器材室", "故障维修中"));
        }
    }

    private void checkAdminPermission(User currentUser) {
        if (currentUser == null || !"admin".equals(currentUser.getRole())) {
            throw new NoPermissionException("权限不足：仅管理员可执行该操作！");
        }
    }

    private void validateStatus(String status) {
        if (!STATUS_AVAILABLE.equals(status) && !STATUS_OCCUPIED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new ParamEmptyException("状态非法：仅支持 AVAILABLE / OCCUPIED / DISABLED！");
        }
    }

    private boolean hasReservation(String resourceId) {
        return reserveDao.findAll().stream()
                .anyMatch(r -> resourceId.equals(r.getResourceId())
                        && ReserveStatus.PASS.equals(r.getStatus()));
    }

    @Override
    public Result<CampusResource> findById(String id) {
        try {
            Optional<CampusResource> opt = resourceDao.findAll().stream()
                    .filter(r -> r.getId().equals(id))
                    .findFirst();
            if (opt.isPresent()) {
                return Result.success("查询成功", opt.get());
            }
            opt.orElseThrow(() -> new ResourceNotFoundException("操作失败：ID 为 " + id + " 的资源不存在！"));
            return Result.fail("操作失败：资源不存在！");
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<CampusResource>> listAll(User currentUser) {
        try {
            checkAdminPermission(currentUser);
            List<CampusResource> list = resourceDao.findAll().stream()
                    .sorted(Comparator.comparing(CampusResource::getId))
                    .collect(Collectors.toList());
            return Result.success("查询全部资源成功", list);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    public Result<List<CampusResource>> listAvailable() {
        List<CampusResource> available = resourceDao.findAll().stream()
                .filter(r -> STATUS_AVAILABLE.equals(r.getStatus()))
                .sorted(Comparator.comparing(CampusResource::getId))
                .collect(Collectors.toList());
        return Result.success("查询可预约资源成功", available);
    }

    @Override
    public Result<List<CampusResource>> searchByName(User currentUser, String keyword) {
        try {
            checkAdminPermission(currentUser);
            String kw = Optional.ofNullable(keyword).orElse("");
            List<CampusResource> result = resourceDao.findAll().stream()
                    .filter(r -> r.getName() != null
                            && r.getName().toLowerCase().contains(kw.toLowerCase()))
                    .sorted(Comparator.comparing(CampusResource::getId))
                    .collect(Collectors.toList());
            return Result.success("查询成功，共找到 " + result.size() + " 条资源", result);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("新增校园资源")
    public Result<CampusResource> add(User currentUser, String name, String type, String location, String description) {
        try {
            checkAdminPermission(currentUser);
            if (name == null || name.trim().isEmpty()) {
                throw new ParamEmptyException("新增失败：资源名称不能为空！");
            }
            CampusResource r = new CampusResource(resourceDao.generateId(), name.trim(), type, STATUS_AVAILABLE, location, description);
            resourceDao.add(r);
            return Result.success("新增成功！资源信息：", r);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("修改校园资源")
    public Result<CampusResource> update(User currentUser, String id, String name, String type, String location, String status) {
        try {
            checkAdminPermission(currentUser);
            Result<CampusResource> fr = findById(id);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            CampusResource r = fr.getData();
            if (name != null && !name.isEmpty()) {
                r.setName(name);
            }
            if (type != null && !type.isEmpty()) {
                r.setType(type);
            }
            if (location != null && !location.isEmpty()) {
                r.setLocation(location);
            }
            if (status != null && !status.isEmpty()) {
                validateStatus(status);
                r.setStatus(status);
            }
            resourceDao.save();
            return Result.success("修改成功！", r);
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }

    @Override
    @OperationLog("删除校园资源")
    public Result<Void> delete(User currentUser, String id) {
        try {
            checkAdminPermission(currentUser);
            Result<CampusResource> fr = findById(id);
            if (!fr.isSuccess()) {
                return Result.fail(fr.getMsg());
            }
            CampusResource r = fr.getData();
            if (hasReservation(id)) {
                throw new BusinessException("删除失败：该资源存在预约记录，禁止删除！");
            }
            resourceDao.remove(r);
            return Result.success("删除成功！已删除资源：" + r.getName());
        } catch (BusinessException e) {
            return Result.fail(e.getMessage());
        }
    }
}

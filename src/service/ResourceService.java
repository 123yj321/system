package service;

import entity.CampusResource;
import entity.User;
import common.Result;

import java.util.List;

/**
 * 校园资源业务接口（业务逻辑层：只做业务校验与流程，返回 Result）
 */
public interface ResourceService {

    String STATUS_AVAILABLE = "AVAILABLE";
    String STATUS_OCCUPIED = "OCCUPIED";
    String STATUS_DISABLED = "DISABLED";

    /** 首次运行初始化示例资源 */
    void initDefaultData();

    Result<CampusResource> findById(String id);

    Result<List<CampusResource>> listAll(User currentUser);

    Result<List<CampusResource>> listAvailable();

    Result<List<CampusResource>> searchByName(User currentUser, String keyword);

    Result<CampusResource> add(User currentUser, String name, String type, String location, String description);

    Result<CampusResource> update(User currentUser, String id, String name, String type, String location, String status);

    Result<Void> delete(User currentUser, String id);
}

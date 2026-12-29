package controller;

import common.LogAspect;
import common.Result;
import entity.CampusResource;
import entity.User;
import service.ResourceService;
import service.ResourceServiceImpl;

import java.util.List;

/**
 * 校园资源控制器（MVC-Controller 层）
 * 接收 View 传入的参数，统一经 LogAspect.invoke 调用 Service 单例，将 Result 回传给 View。
 */
public class ResourceController {

    private final ResourceService resourceService = ResourceServiceImpl.getInstance();

    public void initDefaultData() {
        LogAspect.invoke(resourceService, "initDefaultData", new Object[]{}, null);
    }

    public Result<List<CampusResource>> listAll(User currentUser) {
        return LogAspect.invoke(resourceService, "listAll", new Object[]{currentUser}, currentUser);
    }

    public Result<List<CampusResource>> listAvailable() {
        return LogAspect.invoke(resourceService, "listAvailable", new Object[]{}, null);
    }

    public Result<List<CampusResource>> searchByName(User currentUser, String keyword) {
        return LogAspect.invoke(resourceService, "searchByName", new Object[]{currentUser, keyword}, currentUser);
    }

    public Result<CampusResource> add(User currentUser, String name, String type, String location, String description) {
        return LogAspect.invoke(resourceService, "add",
                new Object[]{currentUser, name, type, location, description}, currentUser);
    }

    public Result<CampusResource> update(User currentUser, String id, String name, String type, String location, String status) {
        return LogAspect.invoke(resourceService, "update",
                new Object[]{currentUser, id, name, type, location, status}, currentUser);
    }

    public Result<Void> delete(User currentUser, String id) {
        return LogAspect.invoke(resourceService, "delete", new Object[]{currentUser, id}, currentUser);
    }
}

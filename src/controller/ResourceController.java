package controller;

import common.Result;
import entity.CampusResource;
import entity.User;
import service.ResourceService;
import service.ResourceServiceImpl;

import java.util.List;

/**
 * 校园资源控制器（MVC-Controller 层）
 * 接收 View 传入的参数，调用 Service 单例，将 Result 回传给 View。
 */
public class ResourceController {

    private final ResourceService resourceService = ResourceServiceImpl.getInstance();

    public void initDefaultData() {
        resourceService.initDefaultData();
    }

    public Result<List<CampusResource>> listAll(User currentUser) {
        return resourceService.listAll(currentUser);
    }

    public Result<List<CampusResource>> listAvailable() {
        return resourceService.listAvailable();
    }

    public Result<List<CampusResource>> searchByName(User currentUser, String keyword) {
        return resourceService.searchByName(currentUser, keyword);
    }

    public Result<CampusResource> add(User currentUser, String name, String type, String location, String description) {
        return resourceService.add(currentUser, name, type, location, description);
    }

    public Result<CampusResource> update(User currentUser, String id, String name, String type, String location, String status) {
        return resourceService.update(currentUser, id, name, type, location, status);
    }

    public Result<Void> delete(User currentUser, String id) {
        return resourceService.delete(currentUser, id);
    }
}

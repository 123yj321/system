package dao;

import entity.CampusResource;

import java.util.List;

/**
 * 校园资源数据访问接口（数据访问层，只做文件读写 CRUD）
 */
public interface ResourceDao {

    List<CampusResource> findAll();

    CampusResource findById(String id);

    void add(CampusResource resource);

    void remove(CampusResource resource);

    void save();

    String generateId();
}

package dao;

import entity.User;

import java.util.List;

/**
 * 用户数据访问接口（数据访问层，只做文件读写 CRUD）
 */
public interface UserDao {

    List<User> findAll();

    User findByUsername(String username);

    void add(User user);

    void save();
}

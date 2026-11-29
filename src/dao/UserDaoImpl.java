package dao;

import entity.User;
import utils.FileUtil;

import java.util.List;

/**
 * 用户数据访问实现：持有内存集合并负责文件持久化。
 */
public class UserDaoImpl implements UserDao {

    private final List<User> userList;

    public UserDaoImpl() {
        this.userList = FileUtil.loadUsers();
    }

    @Override
    public List<User> findAll() {
        return userList;
    }

    @Override
    public User findByUsername(String username) {
        return userList.stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void add(User user) {
        userList.add(user);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveUsers(userList);
    }
}

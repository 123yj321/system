package dao;

import entity.User;
import utils.FileUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 用户数据访问实现：持有内存集合并负责文件持久化。
 */
public class UserDaoImpl implements UserDao {

    // 饿汉式单例：类加载时即创建唯一实例，全局唯一且线程安全
    private static final UserDao INSTANCE = new UserDaoImpl();

    private final List<User> userList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘数据 */
    private UserDaoImpl() {
        // V5.0 并发安全：内存集合改用 CopyOnWriteArrayList（读多写少）
        this.userList = new CopyOnWriteArrayList<>(FileUtil.loadUsers());
    }

    public static UserDao getInstance() {
        return INSTANCE;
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

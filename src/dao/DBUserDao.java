package dao;

import entity.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户数据访问实现【数据库版】（V5.2 持久层多存储方案，JDBC MySQL）。
 * 仅依赖 java.sql，编译不引入第三方驱动；运行时 SQL 异常被包装为 BusinessException 上抛，
 * 由 Service / View 统一捕获输出友好提示，不导致程序崩溃。
 */
public class DBUserDao implements UserDao {

    private static final UserDao INSTANCE = new DBUserDao();

    private DBUserDao() {
    }

    public static UserDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<User> findAll() {
        List<User> list = new ArrayList<>();
        String sql = "SELECT username, password, role, register_time FROM user";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询用户", e);
        }
        return list;
    }

    @Override
    public User findByUsername(String username) {
        String sql = "SELECT username, password, role, register_time FROM user WHERE username = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询用户", e);
        }
        return null;
    }

    @Override
    public void add(User user) {
        String sql = "INSERT INTO user(username, password, role, register_time) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPassword());
            ps.setString(3, user.getRole());
            ps.setTimestamp(4, user.getRegisterTime() == null ? null : Timestamp.valueOf(user.getRegisterTime()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DBUtil.wrap("新增用户", e);
        }
    }

    @Override
    public void save() {
        // DB 模式：add 已即时持久化，save 为无操作（保持接口契约一致）
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRole(rs.getString("role"));
        Timestamp t = rs.getTimestamp("register_time");
        u.setRegisterTime(t == null ? null : t.toLocalDateTime());
        return u;
    }
}

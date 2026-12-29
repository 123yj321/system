package dao;

import entity.CampusResource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 校园资源数据访问实现【数据库版】（V5.2 持久层多存储方案，JDBC MySQL）。
 */
public class DBResourceDao implements ResourceDao {

    private static final ResourceDao INSTANCE = new DBResourceDao();

    private DBResourceDao() {
    }

    public static ResourceDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<CampusResource> findAll() {
        List<CampusResource> list = new ArrayList<>();
        String sql = "SELECT id, name, type, status, location, description FROM campus_resource";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询资源", e);
        }
        return list;
    }

    @Override
    public CampusResource findById(String id) {
        String sql = "SELECT id, name, type, status, location, description FROM campus_resource WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询资源", e);
        }
        return null;
    }

    @Override
    public void add(CampusResource resource) {
        String sql = "INSERT INTO campus_resource(id, name, type, status, location, description) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resource.getId());
            ps.setString(2, resource.getName());
            ps.setString(3, resource.getType());
            ps.setString(4, resource.getStatus());
            ps.setString(5, resource.getLocation());
            ps.setString(6, resource.getDescription());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DBUtil.wrap("新增资源", e);
        }
    }

    @Override
    public void remove(CampusResource resource) {
        String sql = "DELETE FROM campus_resource WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resource.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DBUtil.wrap("删除资源", e);
        }
    }

    @Override
    public void save() {
        // DB 模式：增删已即时持久化，save 为无操作
    }

    @Override
    public String generateId() {
        // 复用查询结果在内存中计算最大数字 ID，与文件版行为一致
        int max = 0;
        for (CampusResource r : findAll()) {
            try {
                int n = Integer.parseInt(r.getId());
                if (n > max) {
                    max = n;
                }
            } catch (Exception ignored) {
            }
        }
        return String.valueOf(max + 1);
    }

    private CampusResource mapRow(ResultSet rs) throws SQLException {
        CampusResource r = new CampusResource();
        r.setId(rs.getString("id"));
        r.setName(rs.getString("name"));
        r.setType(rs.getString("type"));
        r.setStatus(rs.getString("status"));
        r.setLocation(rs.getString("location"));
        r.setDescription(rs.getString("description"));
        return r;
    }
}

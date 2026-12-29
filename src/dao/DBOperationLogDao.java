package dao;

import entity.OperationLogRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志数据访问实现【数据库版】（V5.2 持久层多存储方案，JDBC MySQL）。
 */
public class DBOperationLogDao implements OperationLogDao {

    private static final OperationLogDao INSTANCE = new DBOperationLogDao();

    private DBOperationLogDao() {
    }

    public static OperationLogDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<OperationLogRecord> findAll() {
        List<OperationLogRecord> list = new ArrayList<>();
        String sql = "SELECT log_id, username, operate_time, method_full_name, operation_desc, "
                + "params, result_info, exception_msg FROM operation_log ORDER BY operate_time DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询操作日志", e);
        }
        return list;
    }

    @Override
    public void add(OperationLogRecord record) {
        String sql = "INSERT INTO operation_log(log_id, username, operate_time, method_full_name, "
                + "operation_desc, params, result_info, exception_msg) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, record.getLogId());
            ps.setString(2, record.getUsername());
            ps.setTimestamp(3, record.getOperateTime() == null ? null : Timestamp.valueOf(record.getOperateTime()));
            ps.setString(4, record.getMethodFullName());
            ps.setString(5, record.getOperationDesc());
            ps.setString(6, record.getParams());
            ps.setString(7, record.getResultInfo());
            ps.setString(8, record.getExceptionMsg());
            ps.executeUpdate();
        } catch (SQLException e) {
            // 日志写入失败必须静默：不得影响业务主流程（与文件版 LogAspect 容错策略一致）
        }
    }

    @Override
    public void save() {
        // DB 模式：add 已即时持久化，save 为无操作
    }

    private OperationLogRecord mapRow(ResultSet rs) throws SQLException {
        OperationLogRecord r = new OperationLogRecord();
        r.setLogId(rs.getString("log_id"));
        r.setUsername(rs.getString("username"));
        Timestamp t = rs.getTimestamp("operate_time");
        r.setOperateTime(t == null ? null : t.toLocalDateTime());
        r.setMethodFullName(rs.getString("method_full_name"));
        r.setOperationDesc(rs.getString("operation_desc"));
        r.setParams(rs.getString("params"));
        r.setResultInfo(rs.getString("result_info"));
        r.setExceptionMsg(rs.getString("exception_msg"));
        return r;
    }
}

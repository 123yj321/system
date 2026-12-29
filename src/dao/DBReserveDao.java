package dao;

import entity.ReserveRecord;
import enums.ReserveStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 预约记录数据访问实现【数据库版】（V5.2 持久层多存储方案，JDBC MySQL）。
 */
public class DBReserveDao implements ReserveDao {

    private static final ReserveDao INSTANCE = new DBReserveDao();

    private DBReserveDao() {
    }

    public static ReserveDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<ReserveRecord> findAll() {
        List<ReserveRecord> list = new ArrayList<>();
        String sql = "SELECT record_id, resource_id, applicant_username, apply_time, reserve_start_time, "
                + "reserve_end_time, status, remark, reject_reason, audit_time FROM reserve_record";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询预约记录", e);
        }
        return list;
    }

    @Override
    public ReserveRecord findById(String recordId) {
        String sql = "SELECT record_id, resource_id, applicant_username, apply_time, reserve_start_time, "
                + "reserve_end_time, status, remark, reject_reason, audit_time FROM reserve_record WHERE record_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw DBUtil.wrap("查询预约记录", e);
        }
        return null;
    }

    @Override
    public void add(ReserveRecord record) {
        String sql = "INSERT INTO reserve_record(record_id, resource_id, applicant_username, apply_time, "
                + "reserve_start_time, reserve_end_time, status, remark, reject_reason, audit_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, record.getRecordId());
            ps.setString(2, record.getResourceId());
            ps.setString(3, record.getApplicantUsername());
            ps.setTimestamp(4, toTimestamp(record.getApplyTime()));
            ps.setTimestamp(5, toTimestamp(record.getReserveStartTime()));
            ps.setTimestamp(6, toTimestamp(record.getReserveEndTime()));
            ps.setString(7, record.getStatus() == null ? null : record.getStatus().name());
            ps.setString(8, record.getRemark());
            ps.setString(9, record.getRejectReason());
            ps.setTimestamp(10, toTimestamp(record.getAuditTime()));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw DBUtil.wrap("新增预约记录", e);
        }
    }

    @Override
    public void save() {
        // DB 模式：add 已即时持久化，save 为无操作
    }

    @Override
    public String generateId() {
        int max = 0;
        for (ReserveRecord r : findAll()) {
            try {
                int n = Integer.parseInt(r.getRecordId());
                if (n > max) {
                    max = n;
                }
            } catch (Exception ignored) {
            }
        }
        return String.valueOf(max + 1);
    }

    private ReserveRecord mapRow(ResultSet rs) throws SQLException {
        ReserveRecord r = new ReserveRecord();
        r.setRecordId(rs.getString("record_id"));
        r.setResourceId(rs.getString("resource_id"));
        r.setApplicantUsername(rs.getString("applicant_username"));
        r.setApplyTime(toLocalDateTime(rs.getTimestamp("apply_time")));
        r.setReserveStartTime(toLocalDateTime(rs.getTimestamp("reserve_start_time")));
        r.setReserveEndTime(toLocalDateTime(rs.getTimestamp("reserve_end_time")));
        String status = rs.getString("status");
        if (status != null && !status.isEmpty()) {
            try {
                r.setStatus(ReserveStatus.valueOf(status));
            } catch (Exception ignore) {
                r.setStatus(null);
            }
        }
        r.setRemark(rs.getString("remark"));
        r.setRejectReason(rs.getString("reject_reason"));
        r.setAuditTime(toLocalDateTime(rs.getTimestamp("audit_time")));
        return r;
    }

    private static Timestamp toTimestamp(LocalDateTime t) {
        return t == null ? null : Timestamp.valueOf(t);
    }

    private static LocalDateTime toLocalDateTime(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}

package dao;

import entity.ReserveRecord;
import utils.FileUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 预约记录数据访问实现【文件版】（V5.2 持久层多存储方案）：
 * 持有内存集合并负责 reserve.txt 持久化，行为与原 ReserveDaoImpl 完全一致。
 */
public class FileReserveDao implements ReserveDao {

    // 饿汉式单例：类加载时即创建唯一实例，全局唯一且线程安全
    private static final ReserveDao INSTANCE = new FileReserveDao();

    private final List<ReserveRecord> reserveList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘数据 */
    private FileReserveDao() {
        // V5.0 并发安全：内存集合改用 CopyOnWriteArrayList（读多写少），并发读流不抛 ConcurrentModificationException
        this.reserveList = new CopyOnWriteArrayList<>(FileUtil.loadReserveRecords());
    }

    public static ReserveDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<ReserveRecord> findAll() {
        return reserveList;
    }

    @Override
    public ReserveRecord findById(String recordId) {
        return reserveList.stream()
                .filter(r -> r.getRecordId().equals(recordId))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void add(ReserveRecord record) {
        reserveList.add(record);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveReserveRecords(reserveList);
    }

    @Override
    public String generateId() {
        int max = reserveList.stream()
                .mapToInt(r -> {
                    try {
                        return Integer.parseInt(r.getRecordId());
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return String.valueOf(max + 1);
    }
}

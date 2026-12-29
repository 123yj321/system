package dao;

import entity.CampusResource;
import utils.FileUtil;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 校园资源数据访问实现【文件版】（V5.2 持久层多存储方案）：
 * 持有内存集合并负责 resource.txt 持久化，行为与原 ResourceDaoImpl 完全一致。
 */
public class FileResourceDao implements ResourceDao {

    // 饿汉式单例：类加载时即创建唯一实例，全局唯一且线程安全
    private static final ResourceDao INSTANCE = new FileResourceDao();

    private final List<CampusResource> resourceList;

    /** 私有构造，禁止外部 new；实例化时加载一次磁盘数据 */
    private FileResourceDao() {
        // V5.0 并发安全：内存集合改用 CopyOnWriteArrayList（读多写少），并发读流不抛 ConcurrentModificationException
        this.resourceList = new CopyOnWriteArrayList<>(FileUtil.loadResources());
    }

    public static ResourceDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<CampusResource> findAll() {
        return resourceList;
    }

    @Override
    public CampusResource findById(String id) {
        return resourceList.stream()
                .filter(r -> r.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void add(CampusResource resource) {
        resourceList.add(resource);
        save();
    }

    @Override
    public void remove(CampusResource resource) {
        resourceList.remove(resource);
        save();
    }

    @Override
    public void save() {
        FileUtil.saveResources(resourceList);
    }

    @Override
    public String generateId() {
        int max = 0;
        for (CampusResource r : resourceList) {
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
}

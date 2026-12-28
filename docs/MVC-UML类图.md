# 任务13 V4.0 MVC 架构 — UML 类图

> 本图在任务10「三层架构（Controller-Service-Dao）」UML 基础上，升级为严格 **MVC** 划分：
> 将原散落在 Service / Dao / 控制台入口中的 `System.out` / `Scanner` 全部迁入 **View** 层，
> 新增 **Controller** 层作为 View 与 Service 之间的唯一中转，**Model** 层仅承载数据与状态定义。
> 业务逻辑（Service）、持久化（Dao）、单例与 DaoFactory 代码均不改动，仅做职责与包结构调整。

---

## 一、MVC 类图（Mermaid，可渲染）

```mermaid
classDiagram
    direction LR

    %% ==================== View 层（视图：仅做输入采集与结果展示） ====================
    class MainView <<View>> {
        -Scanner scanner
        -UserController userController
        -ResourceController resourceController
        -ReserveController reserveController
        -User currentUser
        +start() void
        +printResourceList(List, boolean) void$
        +printReserveList(List) void$
    }
    class AdminView <<View>> {
        -Scanner scanner
        -User currentUser
        -ResourceController resourceController
        -ReserveController reserveController
        +show() void
    }
    class StudentView <<View>> {
        -Scanner scanner
        -User currentUser
        -ResourceController resourceController
        -ReserveController reserveController
        +show() void
    }

    %% ==================== Controller 层（控制：参数校验 + 转发 Service） ====================
    class UserController <<Controller>> {
        -UserService userService
        +initDefaultData() void
        +login(String, String) Result~User~
        +register(String, String, String) Result~User~
    }
    class ResourceController <<Controller>> {
        -ResourceService resourceService
        +initDefaultData() void
        +listAll(User) Result~List~CampusResource~~
        +listAvailable() Result~List~CampusResource~~
        +searchByName(User, String) Result~List~CampusResource~~
        +add(User, String, String, String, String) Result~CampusResource~
        +update(User, String, String, String, String, String) Result~CampusResource~
        +delete(User, String) Result~Void~
    }
    class ReserveController <<Controller>> {
        -ReserveService reserveService
        +apply(User, String, String, String, String) Result~ReserveRecord~
        +cancel(User, String) Result~Void~
        +audit(User, String, boolean, String) Result~Void~
        +listAll(User) Result~List~ReserveRecord~~
        +listMy(User) Result~List~ReserveRecord~~
        +listPending(User) Result~List~ReserveRecord~~
        +search(User, String, String, String) Result~List~ReserveRecord~~
    }

    %% ==================== Service 层（业务规则，接口 + 单例实现） ====================
    class UserService <<interface>> {
        +initDefaultData() void
        +login(String, String) Result~User~
        +register(String, String, String) Result~User~
    }
    class ResourceService <<interface>> {
        +STATUS_AVAILABLE : String$
        +STATUS_OCCUPIED : String$
        +STATUS_DISABLED : String$
        +initDefaultData() void
        +findById(String) Result~CampusResource~
        +listAll(User) Result~List~CampusResource~~
        +listAvailable() Result~List~CampusResource~~
        +searchByName(User, String) Result~List~CampusResource~~
        +add(User, ...) Result~CampusResource~
        +update(User, ...) Result~CampusResource~
        +delete(User, String) Result~Void~
    }
    class ReserveService <<interface>> {
        +apply(User, String, LocalDateTime, LocalDateTime, String) Result~ReserveRecord~
        +cancel(User, String) Result~Void~
        +audit(User, String, boolean, String) Result~Void~
        +listAll(User) Result~List~ReserveRecord~~
        +listMy(User) Result~List~ReserveRecord~~
        +listPending(User) Result~List~ReserveRecord~~
        +search(User, String, String, String) Result~List~ReserveRecord~~
    }
    class UserServiceImpl <<singleton>> {
        -UserService INSTANCE$
        -UserDao userDao
        +getInstance() UserService$
    }
    class ResourceServiceImpl <<singleton>> {
        -ResourceService INSTANCE$
        -ResourceDao resourceDao
        -ReserveDao reserveDao
        +getInstance() ResourceService$
    }
    class ReserveServiceImpl <<singleton>> {
        -ReserveService INSTANCE$
        -ReserveDao reserveDao
        -ResourceDao resourceDao
        +getInstance() ReserveService$
    }

    %% ==================== Dao 层（接口 + 单例实现 + 简单工厂） ====================
    class UserDao <<interface>> {
        +findAll() List~User~
        +findByUsername(String) User
        +add(User) void
        +save() void
    }
    class ResourceDao <<interface>> {
        +findAll() List~CampusResource~
        +findById(String) CampusResource
        +add(CampusResource) void
        +remove(CampusResource) void
        +save() void
        +generateId() String
    }
    class ReserveDao <<interface>> {
        +findAll() List~ReserveRecord~
        +findById(String) ReserveRecord
        +add(ReserveRecord) void
        +save() void
        +generateId() String
    }
    class UserDaoImpl <<singleton>> {
        +getInstance() UserDao$
    }
    class ResourceDaoImpl <<singleton>> {
        +getInstance() ResourceDao$
    }
    class ReserveDaoImpl <<singleton>> {
        +getInstance() ReserveDao$
    }
    class DaoFactory <<factory>> {
        +getUserDao() UserDao$
        +getResourceDao() ResourceDao$
        +getReserveDao() ReserveDao$
    }

    %% ==================== Model 层（仅承载数据 / 定义状态，无业务无 IO） ====================
    class User <<Model>> {
        -String username
        -String password
        -String role
        -LocalDateTime registerTime
        +get/set Xxx()
    }
    class CampusResource <<Model>> {
        -String id
        -String name
        -String type
        -String status
        -String location
        -String description
        +get/set Xxx()
    }
    class ReserveRecord <<Model>> {
        -String recordId
        -String resourceId
        -String applicantUsername
        -LocalDateTime applyTime
        -LocalDateTime reserveStartTime
        -LocalDateTime reserveEndTime
        -ReserveStatus status
        -String remark
        -String rejectReason
        -LocalDateTime auditTime
        +get/set Xxx()
    }
    class ReserveStatus <<enumeration>> {
        PENDING 待审核
        PASS 已通过
        REJECT 已驳回
        CANCEL 已取消
        +getText() String
    }
    class Result <<Model>> {
        -boolean success
        -String msg
        -T data
        +isSuccess() boolean
        +getMsg() String
        +getData() T
        +success(T) Result~T~$
        +fail(String) Result~T~$
    }
    class BusinessException <<Model>> {
        <<自定义业务异常基类>>
    }

    %% ==================== 入口 ====================
    class SystemMain {
        +main(String[]) void$
    }

    %% ==================== 关系与依赖 ====================
    %% 入口装配
    SystemMain ..> MainView : 启动视图
    SystemMain ..> UserController : 触发DAO加载/初始化
    SystemMain ..> ResourceController : 触发DAO加载/初始化

    %% View -> Controller （迪米特法则：View 不直连 Service/Dao）
    MainView ..> UserController : 调用
    MainView ..> ResourceController : 调用
    MainView ..> ReserveController : 调用
    AdminView ..> ResourceController : 调用
    AdminView ..> ReserveController : 调用
    StudentView ..> ResourceController : 调用
    StudentView ..> ReserveController : 调用
    MainView *-- AdminView : 按角色创建
    MainView *-- StudentView : 按角色创建

    %% Controller -> Service （经 getInstance 获取单例）
    UserController ..> UserService : getInstance()
    ResourceController ..> ResourceService : getInstance()
    ReserveController ..> ReserveService : getInstance()

    %% Service 实现 -> 接口
    UserService <|.. UserServiceImpl
    ResourceService <|.. ResourceServiceImpl
    ReserveService <|.. ReserveServiceImpl

    %% ServiceImpl -> DaoFactory / Dao （依赖倒置：面向接口，工厂装配）
    UserServiceImpl ..> DaoFactory : 索取DAO
    ResourceServiceImpl ..> DaoFactory : 索取DAO
    ReserveServiceImpl ..> DaoFactory : 索取DAO
    UserServiceImpl --> UserDao : 持有
    ResourceServiceImpl --> ResourceDao : 持有
    ResourceServiceImpl --> ReserveDao : 持有(联动校验)
    ReserveServiceImpl --> ReserveDao : 持有
    ReserveServiceImpl --> ResourceDao : 持有(状态联动)

    %% Dao 实现 -> 接口
    UserDao <|.. UserDaoImpl
    ResourceDao <|.. ResourceDaoImpl
    ReserveDao <|.. ReserveDaoImpl

    %% DaoFactory 生产单例 DaoImpl
    DaoFactory ..> UserDaoImpl : 创建
    DaoFactory ..> ResourceDaoImpl : 创建
    DaoFactory ..> ReserveDaoImpl : 创建

    %% Model 层被各层依赖（数据载体）
    MainView ..> Result : 展示
    UserController ..> Result
    UserController ..> User
    ResourceController ..> CampusResource
    ReserveController ..> ReserveRecord
    UserService ..> Result
    UserService ..> User
    ResourceService ..> CampusResource
    ReserveService ..> ReserveRecord
    ReserveService ..> ReserveStatus
    ReserveRecord --> ReserveStatus : 状态字段
    UserDao ..> User
    ResourceDao ..> CampusResource
    ReserveDao ..> ReserveRecord
    UserServiceImpl ..> BusinessException : 抛出
    ResourceServiceImpl ..> BusinessException : 抛出
    ReserveServiceImpl ..> BusinessException : 抛出
```

> 图例：`-` 私有 / `+` 公有；`$` 静态（类成员）；`<|..` 实现；`-->` 关联（持有）；`..>` 依赖；`*--` 组合（创建）。
> `BusinessException` 为异常基类，派生出 10 个子类：`CannotCancelException`、`NoPermissionException`、`ParamEmptyException`、`PasswordErrorException`、`RecordNotFoundException`、`ReserveConflictException`、`ReserveStateException`、`ResourceNotFoundException`、`ResourceOccupiedException`、`UserExistsException`、`UserNotFoundException`（均位于 `common` 包，图中以基类统一表示）。

---

## 二、分层职责与边界

| 层 | 包 | 核心类 | 职责 | 禁止事项 |
|---|---|---|---|---|
| **View** | `view` | MainView / AdminView / StudentView | 读取控制台输入、打印菜单与结果、接收 `Result` 并展示 | 不写业务判断、不操作文件 IO、不写状态机、不直连 Service/Dao |
| **Controller** | `controller` | UserController / ResourceController / ReserveController | 接收 View 参数 → 简单校验 → 调 Service 单例 → 返回 `Result` | 不写复杂业务、不直连 Dao |
| **Service** | `service` | *Service 接口 + *ServiceImpl（单例） | 业务规则、状态机、时间冲突校验、资源状态联动 | 不做控制台打印、不直接操作 IO 流 |
| **Dao** | `dao` | *Dao 接口 + *DaoImpl（单例）+ DaoFactory（工厂） | 文件读写、数据持久化 | 不做业务判断、不打印 |
| **Model** | `entity` / `enums` / `common` | User / CampusResource / ReserveRecord / ReserveStatus / Result / BusinessException 体系 | 承载数据、定义状态、标准化返回、业务异常 | 不含业务、IO、打印代码 |

调用链路（严格单向，无跨层）：

```
View  ──>  Controller  ──>  Service(接口)  ──>  Dao(接口)
  │            │                │                   │
  └────────────┴────────────────┴── 共同依赖 Model（entity/enums/common）
```

示例（登录）：`MainView` 读取用户名密码 → `UserController.login()` → `UserServiceImpl.login()`（单例）→ `DaoFactory.getUserDao()` → `UserDaoImpl` → 返回 `Result<User>` → `MainView` 打印。

---

## 三、设计模式与原则落地

1. **单一职责**：View 只做 IO 展示；Controller 只转发请求；Service 处理业务；Dao 处理存储；Model 只承载数据。
2. **开闭原则**：后续更换视图（Swing / 网页，为任务20铺垫），Service / Dao 代码几乎不动，仅替换 View 层。
3. **迪米特法则**：View 不直连 Service，统一经 Controller 中转，降低耦合。
4. **依赖倒置**：Controller 面向 `*Service` 接口；ServiceImpl 面向 `*Dao` 接口，经 `DaoFactory` 索取实例，不感知底层存储介质。
5. **接口隔离**：Service / Dao 均按业务域拆分独立接口，互不依赖。
6. **单例 + 简单工厂**（任务12保留）：`*ServiceImpl` / `*DaoImpl` 私有构造 + 静态 `getInstance()`；`DaoFactory` 统一封装 DAO 创建。

---

## 四、架构演进说明（任务10 三层 → 任务13 MVC）

| 维度 | 任务10 三层架构（旧） | 任务13 MVC（新） |
|---|---|---|
| 视图位置 | 控制台 I/O 散落在 `ui.console.ConsoleUI` 及部分 Service 中，View 与 Controller 未分离 | 独立 `view` 包：MainView / AdminView / StudentView，**所有** `System.out` / `Scanner` 收敛于此 |
| 控制层 | 无独立 Controller，视图直接调用 Service | 新增 `controller` 包，作为 View 与 Service 的唯一中转，承担参数校验与异常包装 |
| 模型层 | 实体 / 枚举 / Result / 异常分散在 `entity`、`utils`、`exception` | 统一归并为 Model：`entity` + `enums` + `common`（Result 与异常体系），纯数据无业务 |
| 调用链路 | View → Service → Dao（视图直连 Service，耦合高） | View → Controller → Service → Dao（严格单向，View 不直连 Service/Dao） |
| Service / Dao | 已分层、含单例与 DaoFactory | **完全不改动**，仅 import 指向新包 |
| 可扩展性 | 换视图需改视图与 Service 的对接处 | 换视图仅替换 `view` 包，Controller/Service/Dao 零改动 |

**验收对照**：
- 包结构严格按 MVC 划分 ✔
- Service / Dao / utils / entity / common / enums 中无任何 `System.out` / `Scanner`（已 Grep 校验为零）✔
- `view` 不 `import service` / `dao`；`controller` 不 `import dao`（已校验）✔
- 调用链路 `View → Controller → Service → Dao` 正确 ✔
- 原有业务功能（登录 / 资源 CRUD / 预约提交 / 审核 / 状态机 / 资源状态联动）行为不变 ✔

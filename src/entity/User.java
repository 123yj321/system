package entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 用户实体类（V1.2 面向对象封装）
 * 仅用于承载数据，不包含任何业务逻辑（封装原则、单一职责原则）。
 */
public class User {

    private String username;            // 账号
    private String password;            // 密码
    private String role;                // 角色（admin/student）
    private LocalDateTime registerTime; // 注册时间

    // 无参构造
    public User() {
    }

    // 有参构造
    public User(String username, String password, String role, LocalDateTime registerTime) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.registerTime = registerTime;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public LocalDateTime getRegisterTime() {
        return registerTime;
    }

    public void setRegisterTime(LocalDateTime registerTime) {
        this.registerTime = registerTime;
    }

    @Override
    public String toString() {
        String time = registerTime == null ? "null"
                : registerTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return "User{username='" + username + "', password='" + password
                + "', role='" + role + "', registerTime='" + time + "'}";
    }
}

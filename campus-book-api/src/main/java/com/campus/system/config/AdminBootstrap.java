package com.campus.system.config;

import com.campus.common.utils.Passwords;
import com.campus.system.entity.User;
import com.campus.system.service.IUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final IUserService users;
    private final String name;
    private final String password;

    public AdminBootstrap(IUserService users, @Value("${campus.admin-name}") String name,
                          @Value("${campus.admin-password}") String password) {
        this.users = users;
        this.name = name;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (name.isBlank() && password.isBlank()) return;
        if (!name.matches("[a-zA-Z][a-zA-Z0-9-]{3,31}") || password.length() < 12) {
            throw new IllegalStateException("初始管理员需提供有效账号和至少 12 位的密码");
        }
        // 只初始化空库中的首位管理员，重启不能重置已有账号的密码。
        if (users.lambdaQuery().eq(User::getUserType,2).exists()) return;
        User admin = new User();
        admin.setUsername(name);
        admin.setPassword(Passwords.hash(password));
        admin.setNickname("平台管理员");
        admin.setUserType((byte) 2);
        users.save(admin);
    }
}

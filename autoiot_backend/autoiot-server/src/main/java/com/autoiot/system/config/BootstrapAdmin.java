package com.autoiot.system.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.autoiot.system.entity.AuUser;
import com.autoiot.system.mapper.AuUserMapper;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "autoiot.bootstrap-admin.enabled", havingValue = "true")
public class BootstrapAdmin implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdmin.class);

    private final AuUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${autoiot.bootstrap-admin.username:}")
    private String username;

    @Value("${autoiot.bootstrap-admin.password:}")
    private String password;

    @Value("${autoiot.bootstrap-admin.nick-name:系统管理员}")
    private String nickName;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) {
        if (userMapper.selectCount(null) > 0) {
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "AUTOIOT_BOOTSTRAP_ADMIN_USERNAME and AUTOIOT_BOOTSTRAP_ADMIN_PASSWORD are required"
            );
        }

        AuUser user = new AuUser();
        user.setUserName(username.trim());
        user.setPassword(passwordEncoder.encode(password));
        user.setNickName(nickName);
        user.setIsAdmin(1);
        user.setStatus(1);
        userMapper.insert(user);
        log.warn("Created initial administrator '{}'; change the bootstrap password after first login", user.getUserName());
    }
}

package com.xdu.activity.config;

import com.xdu.activity.common.IdGenerator;
import com.xdu.activity.entity.Admin;
import com.xdu.activity.mapper.AdminMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 首次启动时确保默认管理员账号存在且拥有合法 BCrypt 口令哈希，便于本地快速联调。
 */
@Component
public class DefaultDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultDataInitializer.class);

    private final AppProperties appProperties;
    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    private final IdGenerator idGenerator;

    public DefaultDataInitializer(AppProperties appProperties,
                                  AdminMapper adminMapper,
                                  PasswordEncoder passwordEncoder,
                                  IdGenerator idGenerator) {
        this.appProperties = appProperties;
        this.adminMapper = adminMapper;
        this.passwordEncoder = passwordEncoder;
        this.idGenerator = idGenerator;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!appProperties.getSeed().isDefaultAdminEnabled()) {
            return;
        }
        String username = appProperties.getSeed().getDefaultAdminUsername();
        String rawPassword = appProperties.getSeed().getDefaultAdminPassword();
        Admin existing = adminMapper.findByUsername(username);
        if (existing == null) {
            Admin admin = new Admin();
            admin.setId(idGenerator.nextId());
            admin.setUsername(username);
            admin.setPasswordHash(passwordEncoder.encode(rawPassword));
            admin.setDisplayName("系统管理员");
            admin.setEnabled((short) 1);
            admin.setCreatedAt(LocalDateTime.now());
            adminMapper.insert(admin);
            log.info("Initialized default admin account '{}'", username);
        } else if (!passwordEncoder.matches(rawPassword, existing.getPasswordHash())
                && existing.getPasswordHash().endsWith("5rQ1nK9e.")) {
            // Upgrade placeholder hash from SQL script on first boot
            adminMapper.updatePasswordHash(existing.getId(), passwordEncoder.encode(rawPassword));
            log.info("Upgraded default admin '{}' password hash to BCrypt", username);
        }
    }
}

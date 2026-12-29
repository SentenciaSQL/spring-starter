package com.example.boilerplate.config;

import com.example.boilerplate.authentication.service.AdminBootstrapService;
import com.example.boilerplate.config.properties.BootstrapProperties;
import com.example.boilerplate.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BootstrapRunner implements ApplicationRunner {

    private final RoleService roleService;
    private final AdminBootstrapService adminBootstrapService;
    private final BootstrapProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        roleService.applyDefaultPermissions(properties);
        adminBootstrapService.initialize();
    }
}

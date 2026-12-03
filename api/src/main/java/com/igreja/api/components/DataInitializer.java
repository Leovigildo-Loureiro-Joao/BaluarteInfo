package com.igreja.api.components;

import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.igreja.api.enums.UserStatus;
import com.igreja.api.models.UserModel;
import com.igreja.api.repositories.UserRepository;
import com.igreja.api.services.ConfigService;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner{
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConfigService configService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RlsSystemContext rlsSystemContext;

    @Value("${app.password.value:123456789}") 
    private String appPassword;
    @Value("${app.email.value:baluartecomunidade1@gmail.com}") 
    private String appEmail;

    @Override 
    public void run(String... args) throws Exception {
        rlsSystemContext.run(() -> {
            if (userRepository.count() == 0) {
                UserModel admin = new UserModel("admin", passwordEncoder.encode(appPassword), appEmail, "ADMIN,USER");
                admin.setStatus(UserStatus.ATIVO);
                admin.setAprovadoPor("system");
                admin.setDataCadastro(LocalDateTime.now());
                admin.setDataAprovacao(LocalDateTime.now());
                userRepository.save(admin);
            }
            configService.ensureDefaults();
        });
    }


}

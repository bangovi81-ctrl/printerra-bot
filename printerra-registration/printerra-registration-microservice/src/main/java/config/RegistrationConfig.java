package config;

import adapter.EnvAccessSettingsAdapter;
import adapter.UserRepositoryAdapter;
import api.AccessAdministrationApi;
import api.RegistrationApi;
import controller.AccessAdministrationController;
import controller.RegistrationController;
import entity.UserEntity;
import exception.RegistrationExceptionHandler;
import mapper.UserMapper;
import model.AccessSettings;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import policy.RegistrationAccessPolicy;
import repository.JpaUserRepository;
import repository.UserRepositoryPort;
import service.AccessAdministrationService;
import service.RegistrationService;
import validation.UserValidator;

import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RegistrationProperties.class)
@EntityScan(basePackageClasses = UserEntity.class)
@EnableJpaRepositories(basePackageClasses = JpaUserRepository.class)
@Import({
        RegistrationController.class,
        AccessAdministrationController.class,
        RegistrationExceptionHandler.class,
        UserRepositoryAdapter.class,
        SecurityConfig.class
})
public class RegistrationConfig {

    @Bean
    public UserMapper userMapper() {
        return new UserMapper();
    }

    @Bean
    public UserValidator userValidator() {
        return new UserValidator();
    }

    @Bean
    public RegistrationAccessPolicy registrationAccessPolicy(RegistrationProperties properties) {
        return new RegistrationAccessPolicy(new EnvAccessSettingsAdapter(Path.of(properties.accessFile())),
                ()->AccessSettings.bootstrap(properties.allowedUserIds(),properties.executorUserId(),
                        properties.adminUserIds(),properties.executorUserIds()));
    }

    @Bean
    public AccessAdministrationApi accessAdministrationApi(RegistrationAccessPolicy policy,UserRepositoryPort repository){
        return new AccessAdministrationService(policy,repository);
    }

    @Bean
    public RegistrationApi registrationApi(UserRepositoryPort repository,
                                           UserValidator validator,
                                           RegistrationAccessPolicy policy) {
        return new RegistrationService(repository, validator, policy);
    }
}

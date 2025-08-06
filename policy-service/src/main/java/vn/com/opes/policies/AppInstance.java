package vn.com.opes.policies;

import lombok.extern.log4j.Log4j2;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.retry.annotation.EnableRetry;
import vn.com.opes.configs.Constants;
import vn.com.opes.instance.OpesInstanceService;
import lombok.extern.log4j.Log4j2;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.Arrays;
import java.util.Collection;

@Log4j2
@SpringBootApplication
@EnableAutoConfiguration
@EnableJpaRepositories(basePackages = {"vn.com.opes.policies.dao.repos"})
@EntityScan("vn.com.opes.policies.dao.domain")
@ComponentScan(basePackages = {"vn.com.opes"})
@EnableRetry
public class AppInstance extends OpesInstanceService {

    private final Environment env;

    public AppInstance(Environment env) {
        this.env = env;
    }

    @PostConstruct
    public void initApplication() {
        log.info("Application initApplication()");
        Collection<String> activeProfiles = Arrays.asList(env.getActiveProfiles());
        if (activeProfiles.contains(Constants.SPRING_PROFILE_DEVELOPMENT) && activeProfiles.contains(Constants.SPRING_PROFILE_PRODUCTION_A)) {
            log.error("You have misconfigured your application! It should not run " +
                    "with both the 'dev' and 'prod' profiles at the same time.");
        }
    }

    @PreDestroy
    public void destroyApplication() {
        log.info("Application destroyApplication()");
    }


    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AppInstance.class);
        instanceStartup(app, args);
    }


}

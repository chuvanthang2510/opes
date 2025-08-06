package vn.com.opes.invoices;

import lombok.extern.log4j.Log4j2;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import vn.com.opes.instance.OpesInstanceService;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;

@Log4j2
@SpringBootApplication
@EnableAsync
@EnableAutoConfiguration
@EnableJpaRepositories(basePackages = { "vn.com.opes.invoices.dao.repos" })
@EntityScan("vn.com.opes.invoices.dao.domain")
@ComponentScan(basePackages = { "vn.com.opes" })
public class AppInstance extends OpesInstanceService {


//    private final Environment env;
//    public AppInstance(Environment env) {
//        this.env = env;
//    }
//
//    @PostConstruct
//    public void initApplication() {
//        log.info("Application initApplication()");
//    }
//
//    @PreDestroy
//    public void destroyApppication(){
//        log.info("Application destroyApppication()");
//    }


    /*
    * {
  "invoiceAddress": "Hà đông Hà Nội Việt nam",
  "invoiceBuyerName": "Nguyễn Bảo Hiểm",
  "invoiceCompanyName": "VNPT ha noi viet nam 12345",
  "invoiceEmail": "linh.dinh@opes.com.vn",
  "invoiceIsCompany": true,
  "invoicePhone": "0987654321",
  "invoiceTaxCode": "0104914135"
}
    *
    * */

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AppInstance.class);
        instanceStartup(app, args);
    }

}

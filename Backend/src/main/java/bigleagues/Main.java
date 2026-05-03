package bigleagues;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
//Added config properties for AI integration
@SpringBootApplication
@ConfigurationPropertiesScan
class Main {

  public static void main(String[] args) {
    SpringApplication.run(Main.class, args);
  }
}
package bigleagues;

import bigleagues.users.Password;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DatabaseSeeder {

  @Bean
  public CommandLineRunner initDatabase(UserRepository userRepository) {
    return args -> {
      if (userRepository.findByUsername("testuser").isEmpty()) {

        User testUser = new User();
        testUser.setUsername("test");
        testUser.setEmail("testuser@bigleagues.com");

        Password testPassword = new Password();
        testPassword.setPassword("test");

        testPassword.setUser(testUser);
        testUser.setPassword(testPassword);

        userRepository.save(testUser);

        System.out.println("Test user 'test' created with password 'test'");
      }
    };
  }
}

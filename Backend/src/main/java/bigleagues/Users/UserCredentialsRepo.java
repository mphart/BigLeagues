package bigleagues.Users;
/**
 * This is the UserCredentials Repo to allow me to split up auth data (user/pass)
 * from actual user data like email, location, etc
 * @author Dylan Kramer
 */

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCredentialsRepo extends JpaRepository<UserCredentials, Integer> {
    UserCredentials findByUsername(String username);
    boolean existsByUsername(String username);
}

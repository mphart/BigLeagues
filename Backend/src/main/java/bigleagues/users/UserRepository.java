package bigleagues.users;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
  User findById(Long id);

  User findByEmail(String email);

  boolean existsByEmail(String email);

  boolean existsByUsername(String username);

  User findByName(String name);

  User findByUsername(String name);

  User findByZipcode(int location);

  void deleteById(Long id);

  void deleteByUsername(String username);

}

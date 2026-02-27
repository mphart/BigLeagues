package bigleagues.Users;

/** Repo for user database operations. Extends JPARepo for basic CRUD operations
 *@Author Dylan Kramer
 */

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepo extends JpaRepository<User, Integer> {
    //Allows you to find a user by their ID
    User findById(int id);

    //Find a user by their email address
    User findByEmail(String email);
    boolean existsByEmail(String email);

    //Find a user by their first and last name
    User findByName(String name);

    //Find a user by their location
    User findByZipcode(int location);

    //Delete a user by their ID.
    void deleteById(int id);

    void deleteByuserName(String username);

}

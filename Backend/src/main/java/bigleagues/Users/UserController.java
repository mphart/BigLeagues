package bigleagues.Users;

/**
 * Controller for User class endpoints
 * Handles HTTP requests and returns responses for user operations
 * @author Dylan Kramer
 */
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


import bigleagues.Users.User;
import bigleagues.Users.UserRepo;

import java.util.List;

@RestController
public class UserController {
    //Needed to hash the password
    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    //Lets us talk to DB
    @Autowired
    UserRepo userRepo;

    //Success/failure messages (took from Person controller)
    private String success = "{\"message\":\"success\"}";
    private String failure = "{\"message\":\"failure\"}";

    /* Dont need till roundtrip 2
    //GET all usernames
    //Format: GET /users
    @GetMapping(path = "/users")
    List<User> getAllUsers(){
        return userRepo.findAll();
    }

    //Get a single user by UserID
    //Format: GET /users/{ID}
    @GetMapping(path = "/users/{id}")
    User getUserById(@PathVariable int id){
        return userRepo.findById(id);
    }

    //Get all users in a location
    //Format: GET /users/{location}, so /users/amesia
    @GetMapping(path="/users/location/{zipcode}")
    User getUserByLocation(@PathVariable int zipcode){
        return userRepo.findByZipcode(zipcode);
    }

     */

    //Create a new user
    //Format: POST /users
    //JSON body for POST: { "username": "jsmith", "email": "j@example.com", "password": "pass123", "zipcode": "50014", "State: "Ames" }
    @PostMapping(path = "/users")
    String createUser(@RequestBody User user){
        if(user == null)
            return failure;

        //Hash the password before saving to repo
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userRepo.save(user);
        return success;
    }
    /* Don't need till roundtrip 2
    //Update a users details
    //Finds the user by their ID. If not found, throws a runtime error
    //Format: PUT /users/{ID}
    @PutMapping(path = "/users/{id}")
    User updateUser(@PathVariable int id, @RequestBody User request){
        User user = userRepo.findById(id);

        if(user == null){
            throw new RuntimeException("User with id " + id + " does not exist!");
        }
        //If it passes the check, save the new fields
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        //MAKE sure we hash the new password!
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        //Return the ID
        return userRepo.save(user);
    }
     */

    //Delete a user using their ID
    //Format: DELETE /users/{ID}
    @DeleteMapping(path = "/users/{id}")
    String deleteUser(@PathVariable int id){
        userRepo.deleteById(id);
        return success;
    }

}

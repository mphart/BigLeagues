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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;


import bigleagues.Users.User;
import bigleagues.Users.UserRepo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class UserController {
    //Lets us talk to userRepo
    @Autowired
    UserRepo userRepo;
    //Lets us talk to userCredentialsRepo
    @Autowired
    UserCredentialsRepo userCredentialsRepo;
    //Needed to hash the password
    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();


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

    //Create a new user. Has duplicate email and username checking.
    //Format: POST /users
    //JSON body for POST: { "username": "jsmith", "name": "Dylan K", "email": "j@example.com", "password": "pass123", "zipcode": "50014", "State: "Ames" }
    @Transactional
    @PostMapping(path = "/users")
    String createUser(@RequestBody RegisterUserRequest req){
        if(req == null)
            return failure;
        if(req.getUsername() == null || req.getPassword() == null || req.getEmail() == null)
            return failure;

        //Duplicate username checking
        if(userCredentialsRepo.existsByUsername(req.getUsername()))
            return "This username is already in use by a different account!";

        //Duplicate email checking. account won't be created
        if(userRepo.existsByEmail(req.getEmail()))
            return "This email is already in use by a different account!";
        //Creates a user in userRepo and saves it
        User user = new User(req.getName(), req.getEmail(), req.getState(), req.getZipcode());
        User savedUser = userRepo.save(user); // Gets the user ID
        //Creates an entry in UserCredentialsrepo, sets username and pass, and saves it
        UserCredentials credentials = new UserCredentials();
        credentials.setUsername(req.getUsername());
        credentials.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        credentials.setUser(savedUser);
        savedUser.setCredentials(credentials);

        userCredentialsRepo.save(credentials);
        return "Your account has been created! Welcome to BigLeagues!";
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

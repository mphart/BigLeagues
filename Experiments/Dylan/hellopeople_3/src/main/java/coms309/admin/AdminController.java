package coms309.admin;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AdminController that works with the Admin class to create an admin user
 * For Tutorial 3, added more functionality (see Demo 1 Google doc)
 *
 * @author Dylan Kramer
 */


@RestController
@RequestMapping("/admin")
public class AdminController{
    //List of all admin users similar to people
    private Map<String, Admin> adminList = new HashMap<>();

    //List of failed /login attempts per user
    private Map<String, Integer> passwordAttemptList = new HashMap<>();


    //List all admin users via GET /admin
    @GetMapping
    public Map<String, Admin> getAllAdmins(){

        return adminList;
    }
    //POST request to create an admin user
    //Will end with a custom message saying new admin user (USERNAME) saved.
    //Format:
    //"username": "dylank2268",
    //  "password": "123467",
    //  "role": "Department Manager"
    @PostMapping
    public String createAdminUser(@RequestBody Admin admin){
        //print out the user
        System.out.println(admin);
        //Feb 3rd- added a check to make sure no duplicate accounts are made
        if(adminList.containsKey(admin.getUsername())){
            throw new RuntimeException("This person already exists! Username is the same!");
        }
        //Add username to list
        adminList.put(admin.getUsername(), admin);
        return "New admin user: " + admin.getUsername() + " saved";
    }
    //Update function for the username of the admin
    //After creating a user, you can go to /admin/USERNAME, then can change whichever field you want
    //and it will update it
    @PutMapping("/{username}")
    public Admin updatePerson(@PathVariable String username, @RequestBody Admin updated) {
        //Grabs the admin acount via input username
        Admin account = adminList.get(username);
        //Account will go null if username doesn't exist. Will throw a custom exception
        if(account == null){
            throw new RuntimeException("Account with username: " + username + " Does not exist");
        }
        //If account is not null, grab new username
        String newUserName = updated.getUsername();

        adminList.replace(username, updated);
        return adminList.get(username);
    }

    //Deletes admin user after making sure that account exists
    @DeleteMapping("/{username}")
    public Map<String, Admin> deleteAdmin(@PathVariable String username){
        //If the username doesn't exist, throw an error
        if(adminList.containsKey(username) == false){
            throw new RuntimeException("Admin acc with user: " + username + " Does not exist");
        }
        //If it passes the check, we can actually delete it
        adminList.remove(username);
        return adminList;
    }

    //Login page w/ password attempt tracking
    //Made a LoginFields class so I could do POST with a JSON body instead of having to type
    //a password into the URL like /login/username?password
    //This was easier
    @PostMapping("/login")
    public String login(@RequestBody LoginFields request){
        String username = request.getUsername();
        String password = request.getPassword();

        Admin admin = adminList.get(username);
        //Check if the account exists
        if(admin == null){
            return "Failed to login, account does not exist";
        }

        //Get current login attempts for this user. Tried to use .get but it threw a null error
        //So found .getOrDefault which allows me to set default value to 0
        int attempts = passwordAttemptList.getOrDefault(username, 0);
        if(attempts >= 5){
            throw new RuntimeException("You are now locked out because of 5 failed logins");
        }

        if(admin.getPassword().equals(password) == false){
            //Increment password attempts
            attempts++;
            //Put the username and attempt number in the passwordattempt list to track
            passwordAttemptList.put(username, attempts);
            //Print a failed login, wrong password msg
            return "Failed to login, password is WRONG!";
        }
            //If they login before 5 attempts and the acc exists, remove their user from the passwordattempt list
            //To clear it
            passwordAttemptList.remove(username);
            //print a successful login message and show their username
            return "Logged in successfully. Welcome " + admin.getUsername();

    }

    //Patch function to update password
    //Format: /admin/password/{USERNAME}
    @PatchMapping("password/{username}")
    public Admin updatePassword(@PathVariable String username, @RequestBody Admin updated){
        //Admin acc object
        Admin acc = adminList.get(username);
        //Set password to new password
        acc.setPassword(updated.getPassword());
        //If this user was on the password ban list, remove them
        passwordAttemptList.remove(username);
        //Just returns username
        System.out.println("Password updated for:");
        return adminList.get(username);
    }




    //Query param to get list users with a certain role
    //Format: /admin/contains?role=ROLE
    @GetMapping("/contains")
    public List<Admin> getPeopleByRole(@RequestParam("role") String role) {
        List<Admin> res = new ArrayList<>();
        for(Admin p: adminList.values()){
            if(p.getRole().contains(role)){
                res.add(p);
            }
        }
        return res;
    }




}

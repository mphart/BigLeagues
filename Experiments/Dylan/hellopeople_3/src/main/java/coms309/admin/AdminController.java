package coms309.admin;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * AdminController that works with the Admin class to create an admin user
 * For Tutorial 3, added more functionality like a login page, updated the update function to check if the acc exists,
 *
 * @author Dylan Kramer
 */


@RestController
@RequestMapping("/admin")
public class AdminController{
    //List of all admin users similar to people
    private Map<String, Admin> adminList = new HashMap<>();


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
            throw new RuntimeException("This account already exists!");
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

    //Super simple login page to see if I can figure it out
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
        }else if(admin.getPassword().equals(password) == false){
            return "Failed to login, password is WRONG!";
        }else{
            //If the admin account exists and the password is correct, logs in and displays users name.
            return "Logged in successfully. Welcome " + admin.getUsername();
        }
    }

}

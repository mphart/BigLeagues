package coms309.admin;

import coms309.people.Person;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AdminController that works with the Admin class to create an admin user
 *
 * @author Dylan Kramer
 */


@RestController
@RequestMapping("/admin")
public class AdminController {
    //List of all admin users similar to people
    private Map<String, Admin> adminList = new HashMap<>();


    //List all admin users via GET /admin
    @GetMapping
    public Map<String, Admin> getAllAdmins() {

        return adminList;
    }

    //POST request to create an admin user
    //Will end with a custom message saying new admin user (USERNAME) saved.
    //Format:
    //"username": "dylank2268",
    //  "password": "123467",
    //  "role": "Department Manager"
    @PostMapping
    public String createAdminUser(@RequestBody Admin admin) {
        //print out the user
        System.out.println(admin);
        //Add username to list
        adminList.put(admin.getUsername(), admin);
        return "New admin user: " + admin.getUsername() + " saved";
    }

    //Update function for the username of the admin
    //After creating a user, you can go to /admin/USERNAME, then can change whichever field you want
    //and it will update it
    @PutMapping("/{username}")
    public Admin updatePerson(@PathVariable String username, @RequestBody Admin updated) {
        adminList.replace(username, updated);
        return adminList.get(username);
    }

    //Patch function to update password
    //Format: /admin/password/{USERNAME}
    @PatchMapping("password/{username}")
    public Admin updatePassword(@PathVariable String username, @RequestBody Admin updated){
        //Admin acc object
        Admin acc = adminList.get(username);
        //Set password to new password
        acc.setPassword(updated.getPassword());
        //Just returns username
        System.out.println("Password updated for:");
        return adminList.get(username);
    }


    //Delete
    //Allows you to delete an Admin user
    //Format: DELETE /admin/brady
    @DeleteMapping("/{username}")
    public Map<String, Admin> deletePerson(@PathVariable String username) {
        adminList.remove(username);
        return adminList;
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



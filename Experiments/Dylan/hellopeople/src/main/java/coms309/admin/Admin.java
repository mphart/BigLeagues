package coms309.admin;


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Provides the Definition/Structure for the ADMIN class
 *
 * @author Dylan Kramer
 */

@Getter // Lombok Shortcut for generating getter methods (Matches variable names set ie firstName -> getFirstName)
@Setter // Similarly for setters as well
@NoArgsConstructor // Default constructor
public class Admin {
    //holds the user of the admin
    private String username;
    //Holds the password for the admin
    private String password;
    //Holds the actual job title for the admin
    private String role;



    public Admin(String username, String password, String role){
        this.username = username;
        this.password = password;
        this.role = role;
    }

    //Intentionally not printing password
    @Override
    public String toString() {
        return "Admin User: " +
                "username =" + username + " "
                + "role = " + role;
    }
}

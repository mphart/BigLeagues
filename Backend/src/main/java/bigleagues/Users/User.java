package bigleagues.Users;
/** Basic user class for creating a User in BigLeagues app.
 * Maps to the "users" table in the database. Some of the code
 * Comes from the "Person" class as I needed similar functionality.
 * @author Dylan Kramer
 */

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "users")
public class User {
    /*
     * The annotation @ID marks the field below as the primary key for the table created by springboot
     * The @GeneratedValue generates a value if not already present, The strategy in this case is to start from 1 and increment for each table
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    //@Column(name = "id");

    private int id;
    //Pulling username and password credentials
    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private UserCredentials credentials;
    //Holds first and last name
    private String name;
    /*
     * Email annotation is part of the hibernate validator package that helps with validation of email
     * input. In which case, it currently is matching to the regexp that expresses any characters are allowed followed by an '@' except for '|' and '
     * as they are potential SQL injection risk. Flag here is used to discern that input is not case-sensitive.
     */
    //This is email validation from the Person class that I am using
    @Email(regexp = "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$",
            flags = Pattern.Flag.CASE_INSENSITIVE)
    @Column(unique = true, nullable = false)
    private String email;

    //Holds zipcode
    private int zipcode;
    //Holds users state
    private String state;
    //Whether the user account is active or not
    private boolean ifActive = true;

    //Constructors for creating a user
    //Automatically sets the account to active on creation
    public User( String name, String email, String state, int zipcode){
        this.name = name;
        this.email = email;
        this.zipcode = zipcode;
        this.state = state;
        this.ifActive = true;
    }

    //No arg constructor
    public User(){
    }
    //I used lombok for the getters/setters!

}

package bigleagues.Users;
/**
 * Request that can take ALL info needed for both sides of
 * OneToOne relation between UserRepo and UserCredentials repo
 * @author Dylan Kramer
 */

import com.fasterxml.jackson.annotation.JsonProperty;

public class RegisterUserRequest {
    //Holds username
    private String username;
    //Holds password
    private String password;
    //holds name (first/last)
    private String name;
    //Holds email
    private String email;
    //Holds zipcode
    private int zipcode;
    //Holds state
    private String state;

    /*
    * Was having issues with the lomboks, so explicity made getters/setters
     */
    public RegisterUserRequest() {
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getZipcode() {
        return zipcode;
    }

    public void setZipcode(int zipcode) {
        this.zipcode = zipcode;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }
}

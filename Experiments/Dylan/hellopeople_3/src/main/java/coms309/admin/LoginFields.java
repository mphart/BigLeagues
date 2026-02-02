package coms309.admin;
/**
 * Custom loginFields class that is necessary for my simple login page to work
 * main login function is in AdminController
 * @author Dylan Kramer
 */


import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LoginFields {
    private String username;
    private String password;
}

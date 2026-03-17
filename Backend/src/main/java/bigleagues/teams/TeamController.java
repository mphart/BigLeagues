package bigleagues.teams;
/**
 * Class for team CRUD operations
 * @author Dylan Kramer
 */

import bigleagues.users.UserRepository;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeamController {

    private final TeamRepository teamRepository;

    public TeamController(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
    }

}

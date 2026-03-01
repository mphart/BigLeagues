package bigleagues.Games;


import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/games")
public class GameController {

    private final GameRepository GameRepository;

    public GameController(GameRepository gameRepository) {
        this.GameRepository = gameRepository;
        //CONTINUE!
    }
}

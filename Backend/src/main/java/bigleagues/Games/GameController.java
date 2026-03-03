package bigleagues.Games;

import bigleagues.auth.AccessToken;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * GameController for CRUD operations for Games
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/games")
public class GameController {

    private final GameRepository gameRepository;

    public GameController(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    // GET /games
    @GetMapping
    public ResponseEntity<?> listGames(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
       //Required= false means request can reach method even w/ missing header
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            //Throws 401 if no Bearer token
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
        }
        //Token parsing and database read; catches auth issues
        try {
            //Grabs raw token string
            String tokenString = authHeader.substring(7);
            //Parses token into AccessToken
            AccessToken token = AccessToken.parse(tokenString);
            //Validates token; throws error if invalid
            token.getRequiredContent();
            //Fetches games from gameRepo
            List<Game> games = gameRepository.findAll();
            //Creates response list
            List<GameDTO> response = new ArrayList<>();
            //Loops through all games in DB
            for (Game game : games) {
                //Converts the games into gameDTOs with the specified fields
                response.add(new GameDTO(
                        game.getGameID(),
                        game.getLeagueID(),
                        game.getTeam1ID(),
                        game.getTeam2ID(),
                        game.getStatus(),
                        game.getTime(),
                        game.getLocation()));
            }
            //Returns a 200 OK on success
            return ResponseEntity.ok(response);
        //Catches error and throws status codes if anything goes wrong
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Failed to list games: " + e.getMessage());
        }
    }

    // GET /games/{leagueID}
    //Should you be able to LIST all games by date? LeagueID? IE: Basketball
    //Send gameID as well



    //POST /games
    //Format:
    /*
      *{
      *  "leagueID": 0,
      *  "team1ID": 5,
      *  "team2ID": 22,
      *  "time": "2026-03-10 15:00",
      * "location": "Lied Rec"
      *  }
      */
    @Transactional
    @PostMapping
    public ResponseEntity<Map<String, String>> createGame(@RequestBody GameDTO req) {
        //Check for null request
        if(req == null){
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Bad request", "message", "Format issues; fill in all fields."));
        }
        //ONCE TEAMS/LEAGUES are made we need to validate team1ID and team2ID
        //Will eventually be teamRepository.existsByID(team1ID) and then leagueRepo.existsByID(leagueID)
       //For now this makes sure there is a leagueID and team1 and 2 aren't the same team
        if(req.leagueID() == null ||  req.team2ID() == req.team1ID()){
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Bad request", "message", "Either leagueID is invalid or team1 is the same as team2!"));
        }
        //Create a game (Auto set to "Scheduled")
        Game game = new Game(req.leagueID(), req.team1ID(), req.team2ID(), req.time(), req.location());
        //Save the game in the game repo
        gameRepository.save(game);

        return ResponseEntity.ok(Map.of("message", "game scheduled successfully!"));
    }




    //PATCH /games
    //What do we want to allow them to update?
    //PASS GAMEID to know referenced game
    //Status, Time, Location


    //DELETE /games/{gameID}
    //Delete by gameID?


}

package bigleagues.ai;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Debug endpoint that returns the exact text snapshot the AI model receives
 * as its system message.
 * GET /api/ai/context – global snapshot
 * GET /api/ai/context?userId=42 – global snapshot + that user's section
 *
 * @author Dylan Kramer
 */
@RestController
@RequestMapping("/api/ai/context")
public class ContextController {

  private final AppContextService appContext;
  private final KeyService keyService;
  private final UserRepository userRepo;

  public ContextController(AppContextService appContext, KeyService keyService, UserRepository userRepository) {
    this.appContext = appContext;
    this.keyService = keyService;
    this.userRepo = userRepository;
  }

  @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
  public String snapshot(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
      @RequestParam(required = false) Long userId) {
    requireValidToken(authHeader);
    return appContext.buildSnapshot(userId);
  }

  private void requireValidToken(String authHeader) {
    try {
      User user = AccessToken.getUser(userRepo, authHeader, keyService);
      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.AI_CHAT)))
        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "You are not allowed");
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
          "Invalid or malformed Bearer token");
    } catch (SecurityException e) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
          "Invalid or expired token: " + e.getMessage());
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
          "Token validation failed");
    }
  }
}

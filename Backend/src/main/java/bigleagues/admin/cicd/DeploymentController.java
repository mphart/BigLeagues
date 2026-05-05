package bigleagues.admin.cicd;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.nio.file.*;
import java.io.IOException;

/**
 * REST controller for triggering CI/CD deployment tasks.
 * Handles branch switching and service restarts.
 * * @author Brady Bangasser
 */
@RestController
@Tag(name = "Deployment", description = "Administrative endpoints for CI/CD and system management")
public class DeploymentController {

  private static final Logger logger = LoggerFactory.getLogger(DeploymentController.class);

  @Value("${deploy.env.path:/opt/bigleague/config.env}")
  private String envFilePath;
  
  private static final String SERVICE_NAME = "bigleague.service";

  private final UserRepository userRepository;
  private final KeyService keyService;

  public DeploymentController(UserRepository userRepository, KeyService keyService) {
    this.userRepository = userRepository;
    this.keyService = keyService;
  }

  @Operation(summary = "Trigger deployment and restart", description = "Updates the environment configuration with a new target branch and initiates a systemctl restart. Requires Global MANAGE_DEPLOYMENT permission.")
  @ApiResponses(value = {
      @ApiResponse(responseCode = "200", description = "Deployment configuration updated and restart initiated"),
      @ApiResponse(responseCode = "400", description = "Invalid branch name format"),
      @ApiResponse(responseCode = "401", description = "Unauthorized - Missing or invalid Bearer token"),
      @ApiResponse(responseCode = "403", description = "Forbidden - Lacks MANAGE_DEPLOYMENT permission"),
      @ApiResponse(responseCode = "500", description = "Internal server error writing configuration")
  })
  @PostMapping("/admin/deploy")
  public ResponseEntity<String> updateBranchAndRestart(
      @Parameter(description = "Bearer token for authorization") @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = true) String authHeader,
      @Parameter(description = "The git branch to pull for deployment", example = "main") @RequestParam(defaultValue = "main") String branch) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Missing or invalid Bearer token");
      }

      if (!Permissions.check_or(user.getPermissions(), Permissions.requires(Permissions.Role.MANAGE_DEPLOYMENT))) {
        logger.warn("POST /admin/deploy - forbidden: User '{}' lacks MANAGE_DEPLOYMENT permission", user.getUsername());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have permission to trigger deployments");
      }

      if (branch == null || !branch.matches("^[a-zA-Z0-9_.-]+$")) {
        return ResponseEntity.badRequest().body("Invalid branch name format.");
      }

      String envContent = "GIT_BRANCH=" + branch + "\n";
      
      Files.writeString(Paths.get(envFilePath), envContent,
          StandardOpenOption.CREATE,
          StandardOpenOption.TRUNCATE_EXISTING);

      logger.info("Deployment triggered by {}. New target branch: {}", user.getUsername(), branch);

      new Thread(() -> {
        try {
          logger.info("Initiating systemctl restart in 2 seconds...");
          Thread.sleep(2000);
          Runtime.getRuntime().exec(new String[] { "systemctl", "restart", SERVICE_NAME });
        } catch (Exception e) {
          logger.error("Failed to execute restart command", e);
        }
      }).start();

      return ResponseEntity.ok("Deployment triggered. Pulling branch '" + branch + "' and restarting server.");

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
    } catch (IOException e) {
      logger.error("Failed to write to environment file", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to update deployment configuration.");
    } catch (Exception e) {
      logger.error("POST /admin/deploy - unexpected error", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error occurred.");
    }
  }
}

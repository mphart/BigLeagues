package bigleagues.admin.cicd;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.*;
import java.io.IOException;

@RestController
public class DeploymentController {

  private static final Logger logger = LoggerFactory.getLogger(DeploymentController.class);

  private static final String ENV_FILE_PATH = "/opt/bigleague/config.env";

  private static final String SERVICE_NAME = "bigleague.service";

  @PostMapping("/admin/deploy")
  public ResponseEntity<String> updateBranchAndRestart(@RequestParam(defaultValue = "main") String branch) {

    if (branch == null || !branch.matches("^[a-zA-Z0-9_.-]+$")) {
      return ResponseEntity.badRequest().body("Invalid branch name format.");
    }

    try {
      String envContent = "GIT_BRANCH=" + branch + "\n";
      Files.writeString(Paths.get(ENV_FILE_PATH), envContent,
          StandardOpenOption.CREATE,
          StandardOpenOption.TRUNCATE_EXISTING);

      logger.info("Environment file updated. New target branch: {}", branch);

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

    } catch (IOException e) {
      logger.error("Failed to write to environment file", e);
      return ResponseEntity.internalServerError().body("Failed to update deployment configuration.");
    }
  }
}

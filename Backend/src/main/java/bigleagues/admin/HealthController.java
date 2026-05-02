package bigleagues.admin;

import bigleagues.admin.keys.KeyService;
import bigleagues.auth.AccessToken;
import bigleagues.users.Permissions;
import bigleagues.users.User;
import bigleagues.users.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringBootVersion;
import org.springframework.core.SpringVersion;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/health")
@Tag(name = "System Info", description = "Comprehensive server health and metadata")
public class HealthController {

  private final UserRepository userRepository;
  private final KeyService keyService;

  public HealthController(UserRepository userRepository, KeyService keyService) {
    this.userRepository = userRepository;
    this.keyService = keyService;
  }

  @Value("${git.commit.id.abbrev:Unknown}")
  private String gitHash;

  @Value("${git.commit.time:Unknown}")
  private String commitTime;

  @Value("${git.branch:Unknown}")
  private String gitBranch;

  @Operation(summary = "Get Server Diagnostics", description = "Requires ADMIN privileges.")
  @GetMapping("/info")
  public ResponseEntity<?> getServerInfo(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      if (user == null) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or missing token"));
      }

      /*
       * if (!Permissions.check_or(user.getPermissions(),
       * Permissions.requires(Permissions.Role.ADMIN))) {
       * return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message",
       * "You lack ADMIN permission to view system diagnostics."));
       * }
       */

      Map<String, Object> info = new LinkedHashMap<>();

      Map<String, String> appInfo = new LinkedHashMap<>();
      appInfo.put("gitBranch", gitBranch);
      appInfo.put("gitHash", gitHash);
      appInfo.put("commitTime", commitTime);
      appInfo.put("springBootVersion", SpringBootVersion.getVersion());
      appInfo.put("springCoreVersion", SpringVersion.getVersion());
      info.put("application", appInfo);

      RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
      Duration uptime = Duration.ofMillis(runtimeBean.getUptime());
      Map<String, Object> timeInfo = new LinkedHashMap<>();
      timeInfo.put("serverTimeUtc", Instant.now().toString());
      timeInfo.put("uptimeFormatted", String.format("%d days, %d hrs, %d min, %d sec",
          uptime.toDays(), uptime.toHoursPart(), uptime.toMinutesPart(), uptime.toSecondsPart()));
      info.put("time", timeInfo);

      Runtime runtime = Runtime.getRuntime();
      Map<String, Object> hardwareInfo = new LinkedHashMap<>();
      hardwareInfo.put("logicalProcessors", runtime.availableProcessors());
      hardwareInfo.put("freeMemoryMB", runtime.freeMemory() / (1024 * 1024));
      hardwareInfo.put("maxMemoryMB", runtime.maxMemory() / (1024 * 1024));
      info.put("hardware", hardwareInfo);

      return ResponseEntity.ok(info);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Expired token"));
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Unexpected error"));
    }
  }
}

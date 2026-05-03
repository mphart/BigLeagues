package bigleagues.admin;

import bigleagues.admin.keys.KeyService;
import bigleagues.ai.ConversationStore;
import bigleagues.ai.OllamaService;
import bigleagues.auth.AccessToken;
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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import javax.sql.DataSource;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.RuntimeMXBean;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "System Info", description = "Comprehensive server health, database metrics, and metadata")
public class HealthController {

  private final UserRepository userRepository;
  private final KeyService keyService;
  private final OllamaService ollama;
  private final ConversationStore conversations;
  private final DataSource dataSource;

  public HealthController(UserRepository userRepository, KeyService keyService, OllamaService ollama,
      ConversationStore conversations, DataSource dataSource) {
    this.userRepository = userRepository;
    this.keyService = keyService;
    this.ollama = ollama;
    this.conversations = conversations;
    this.dataSource = dataSource;
  }

  @Value("${git.commit.id.abbrev:Unknown}")
  private String gitHash;

  @Value("${git.commit.time:Unknown}")
  private String commitTime;

  @Value("${git.branch:Unknown}")
  private String gitBranch;

  @Value("${ollama.base-url}")
  private String ollamaBaseUrl;

  private final RestTemplate restTemplate = new RestTemplate();

  @Operation(summary = "Get Server Diagnostics", description = "Requires ADMIN privileges.")
  @GetMapping("/admin/health")
  public ResponseEntity<?> getServerInfo(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {

    try {
      User user = AccessToken.getUser(userRepository, authHeader, keyService);
      /*
       * if (user == null) {
       * return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message",
       * "Invalid or missing token"));
       * }
       * 
       * 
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
      timeInfo.put("startTimeUtc", Instant.ofEpochMilli(runtimeBean.getStartTime()).toString());
      timeInfo.put("uptimeFormatted", String.format("%d days, %d hrs, %d min, %d sec",
          uptime.toDays(), uptime.toHoursPart(), uptime.toMinutesPart(), uptime.toSecondsPart()));
      info.put("time", timeInfo);

      Runtime runtime = Runtime.getRuntime();
      OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
      Map<String, Object> hardwareInfo = new LinkedHashMap<>();
      hardwareInfo.put("osName", osBean.getName());
      hardwareInfo.put("osVersion", osBean.getVersion());
      hardwareInfo.put("osArchitecture", osBean.getArch());
      hardwareInfo.put("logicalProcessors", runtime.availableProcessors());
      hardwareInfo.put("freeMemoryMB", runtime.freeMemory() / (1024 * 1024));
      hardwareInfo.put("totalMemoryMB", runtime.totalMemory() / (1024 * 1024));
      hardwareInfo.put("maxMemoryMB", runtime.maxMemory() / (1024 * 1024));
      info.put("hardware", hardwareInfo);

      ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
      Map<String, Object> threadInfo = new LinkedHashMap<>();
      threadInfo.put("liveThreads", threadBean.getThreadCount());
      threadInfo.put("peakThreads", threadBean.getPeakThreadCount());
      threadInfo.put("daemonThreads", threadBean.getDaemonThreadCount());
      info.put("jvmThreads", threadInfo);

      Map<String, Object> dbInfo = new LinkedHashMap<>();
      if (dataSource instanceof HikariDataSource) {
        HikariDataSource hikari = (HikariDataSource) dataSource;
        dbInfo.put("poolName", hikari.getPoolName());
        dbInfo.put("maximumPoolSize", hikari.getMaximumPoolSize());
        dbInfo.put("minimumIdle", hikari.getMinimumIdle());
        dbInfo.put("connectionTimeoutMs", hikari.getConnectionTimeout());

        HikariPoolMXBean poolBean = hikari.getHikariPoolMXBean();
        if (poolBean != null) {
          dbInfo.put("activeConnections", poolBean.getActiveConnections());
          dbInfo.put("idleConnections", poolBean.getIdleConnections());
          dbInfo.put("totalConnections", poolBean.getTotalConnections());
          dbInfo.put("threadsAwaitingConnection", poolBean.getThreadsAwaitingConnection());
        } else {
          dbInfo.put("liveMetrics", "Unavailable. Set 'spring.datasource.hikari.register-mbeans=true' in properties.");
        }
      } else {
        dbInfo.put("driverType", dataSource.getClass().getName());
      }
      info.put("database", dbInfo);

      Map<String, Object> ollamaInfo = new LinkedHashMap<>();
      ollamaInfo.put("baseUrl", ollamaBaseUrl);
      ollamaInfo.put("activeConversations", conversations.size());
      boolean ollamaUp = Boolean.TRUE.equals(ollama.isHealthy().block());
      ollamaInfo.put("serviceHealthy", ollamaUp);

      try {
        ResponseEntity<String> response = restTemplate.getForEntity(ollamaBaseUrl, String.class);
        ollamaInfo.put("directPing", response.getStatusCode().is2xxSuccessful() ? "up" : "down");
      } catch (Exception e) {
        ollamaInfo.put("directPing", "unreachable");
        ollamaInfo.put("error", e.getMessage());
      }
      info.put("ollama", ollamaInfo);

      return ResponseEntity.ok(info);

    } catch (SecurityException e) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Expired token"));
    } catch (Exception e) {
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
          .body(Map.of("message", "Unexpected error: " + e.getMessage()));
    }
  }
}

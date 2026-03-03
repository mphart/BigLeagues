package bigleagues.admin.requests;

import java.time.LocalDateTime;
import java.util.*;

import org.springframework.http.*;

public class Request {
  private static HashMap<String, Request> _requests = new HashMap<>();
  private String id;
  private String endpoint;
  private String method;
  private LocalDateTime startTime;
  private LocalDateTime endTime = null;
  private int status = 0;

  private Exception exception = null;

  public static Set<Map.Entry<String, Request>> getRequests() {
    return _requests.entrySet();
  }

  public static Request getRequest(String id) {
    return _requests.get(id);
  }

  public String getId() {
    return id;
  }

  public String getEndpoint() {
    return endpoint;
  }

  public String getMethod() {
    return method;
  }

  public int getStatus() {
    return status;
  }

  public void setStatus(int status) {
    this.status = status;
  }

  public LocalDateTime getStartTime() {
    return this.startTime;
  }

  public LocalDateTime getEndTime() {
    return this.endTime;
  }

  public void setEndTime(LocalDateTime time) {
    this.endTime = time;
  }

  public Exception getException() {
    return exception;
  }

  public void setException(Exception exception) {
    this.exception = exception;
  }

  public Request(String method, String endpoint) {
    this.id = UUID.randomUUID().toString();
    this.method = method;
    this.endpoint = endpoint;
    this.startTime = LocalDateTime.now();

    Request._requests.put(id, this);
  }
}

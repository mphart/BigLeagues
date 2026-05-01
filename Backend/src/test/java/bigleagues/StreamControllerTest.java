package bigleagues.leagues.stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import bigleagues.leagues.League;
import bigleagues.leagues.LeagueRepository;
import bigleagues.users.UserRepository;

@RunWith(SpringRunner.class)
@WebMvcTest(StreamController.class)
public class StreamControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private UserRepository userRepository;

  @MockitoBean
  private LeagueRepository leagueRepository;

  @MockitoBean
  private StreamRepository streamRepository;

  @Test
  public void testPostLeagueStream_Success() throws Exception {
    Long leagueId = 1L;
    League mockLeague = new League();

    when(leagueRepository.getReferenceById(leagueId)).thenReturn(mockLeague);

    when(streamRepository.save(any(Stream.class))).thenAnswer(invocation -> {
      return invocation.getArgument(0);
    });

    mockMvc.perform(post("/league/{id}/stream", leagueId)
        .header(HttpHeaders.AUTHORIZATION, "Bearer mock-valid-token"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.webrtcToken").exists())
        .andExpect(jsonPath("$.stream").exists());
  }

  @Test
  public void testPostLeagueStream_MissingHeader_ThrowsBadRequest() throws Exception {
    Long leagueId = 1L;

    mockMvc.perform(post("/league/{id}/stream", leagueId))
        .andExpect(status().isBadRequest());
  }

  @Test
  public void testPostLeagueStream_InvalidTokenFormat_ReturnsUnauthorized() throws Exception {
    Long leagueId = 1L;

    mockMvc.perform(post("/league/{id}/stream", leagueId)
        .header(HttpHeaders.AUTHORIZATION, "Basic invalid-format-token"))
        .andExpect(status().isUnauthorized());
  }
}

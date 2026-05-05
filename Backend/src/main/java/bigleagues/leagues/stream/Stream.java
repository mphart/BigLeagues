package bigleagues.leagues.stream;

import com.github.f4b6a3.ulid.Ulid;

import bigleagues.games.Game;
import bigleagues.leagues.League;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "stream")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Stream {
  public enum GameStatus {
    SCHEDULED, WARMUP, IN_PROGRESS, HALFTIME, DELAYED, FINAL, CANCELLED
  }

  @Converter(autoApply = true)
  public static class UlidConverter implements AttributeConverter<Ulid, String> {
    @Override
    public String convertToDatabaseColumn(Ulid attribute) {
      return (attribute == null) ? null : attribute.toString();
    }

    @Override
    public Ulid convertToEntityAttribute(String dbData) {
      return (dbData == null || dbData.trim().isEmpty()) ? null : Ulid.from(dbData);
    }
  }

  @Id
  @Column(name = "id", updatable = false, nullable = false)
  @Convert(converter = UlidConverter.class)
  private Ulid id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "league_id", nullable = false)
  private League league;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private GameStatus status;

  @ManyToOne(fetch = FetchType.LAZY)
  @Nullable
  private Game game;

  @Column(nullable = true)
  private Long owner;

  @Column(name = "clock_time", length = 10)
  private Long clockTime;

  @Column(name = "actual_start_time")
  private Instant actualStartTime;

  @Column(name = "end_time")
  private Instant endTime;

  public StreamDTO toDto() {
    String safeId = this.id != null ? this.id.toString() : null;

    String safeLeagueId = (this.league != null && this.league.getId() != null)
    ? this.league.getId().toString()
    : null;

    String safeGameId = (this.game != null && this.game.getGameID() != null)
    ? this.game.getGameID().toString()
    : null;

    return new StreamDTO(
      safeId,
      safeLeagueId,
      safeGameId,
      this.owner,
      this.status,
      this.clockTime,
      this.actualStartTime,
      this.endTime);
  }
}

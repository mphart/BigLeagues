package bigleagues.leagues.rules;

import bigleagues.leagues.League;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "league_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LeagueRule {

  public LeagueRule(League league, String rule) {
    this.rule = rule;
    this.league = league;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne
  @JoinColumn(name = "league_id")
  private League league;

  private String rule;

  public record LeagueRuleDTO(Long id, Long leagueId, String rule) {
  }

  public LeagueRuleDTO toDTO() {
    return new LeagueRuleDTO(id, this.league.getId(), rule);
  }
}

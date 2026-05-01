package bigleagues.ai;

import bigleagues.Games.Game;
import bigleagues.Games.GameRepository;
import bigleagues.Games.GameStatus;
import bigleagues.leagues.League;
import bigleagues.leagues.LeagueMember;
import bigleagues.leagues.LeagueMemberRepository;
import bigleagues.leagues.LeagueRepository;
import bigleagues.leagues.rules.LeagueRule;
import bigleagues.leagues.rules.LeagueRuleRepository;
import bigleagues.teams.Team;
import bigleagues.teams.TeamMember;
import bigleagues.teams.TeamMemberRepository;
import bigleagues.teams.TeamRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Builds a compact text snapshot of the BigLeagues database for use as context
 * by the AI chat model. The snapshot is injected as a system message on every
 * chat turn so the LLM can answer questions like "when is team 1's next game",
 * "who's on the Cyclones", "who runs league 2", and "what are the rules for
 * league 1" using live data instead of guessing.
 *
 * Caps are tuned for llama3.2:1b which has a 4096 token context window.
 * A hard 8000-character truncation guard ensures the snapshot never overflows
 * the context window regardless of database size.
 *
 * @author Dylan Kramer
 */
@Service
public class AppContextService {

    private static final Logger log = LoggerFactory.getLogger(AppContextService.class);

    /** How long the base snapshot stays cached. Keeps chat fast under load. */
    private static final long CACHE_TTL_MS = 30_000L;

    /**
     * Caps tuned for llama3.2:1b (4096 token context window).
     * llama3.2 (3b) users can safely raise these.
     */
    private static final int MAX_UPCOMING_GAMES    = 5;
    private static final int MAX_RECENT_GAMES      = 5;
    private static final int MAX_ROSTER_PER_TEAM   = 5;
    private static final int MAX_MEMBERS_PER_LEAGUE = 5;
    private static final int MAX_RULES_PER_LEAGUE  = 5;

    /**
     * Hard character cap on the snapshot. Rough rule: 1 token ≈ 4 chars.
     * Reserve ~2000 tokens for conversation + reply → 2000 tokens for context = 8000 chars.
     */
    private static final int MAX_SNAPSHOT_CHARS = 8000;

    /** Human-readable, unambiguous time format for the LLM to reason about. */
    private static final DateTimeFormatter HUMAN_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private final TeamRepository teamRepo;
    private final LeagueRepository leagueRepo;
    private final GameRepository gameRepo;
    private final UserRepository userRepo;
    private final TeamMemberRepository teamMemberRepo;
    private final LeagueMemberRepository leagueMemberRepo;
    private final LeagueRuleRepository leagueRuleRepo;

    private volatile String cachedBase;
    private volatile long cachedAt;

    public AppContextService(TeamRepository teamRepo,
                             LeagueRepository leagueRepo,
                             GameRepository gameRepo,
                             UserRepository userRepo,
                             TeamMemberRepository teamMemberRepo,
                             LeagueMemberRepository leagueMemberRepo,
                             LeagueRuleRepository leagueRuleRepo) {
        this.teamRepo = teamRepo;
        this.leagueRepo = leagueRepo;
        this.gameRepo = gameRepo;
        this.userRepo = userRepo;
        this.teamMemberRepo = teamMemberRepo;
        this.leagueMemberRepo = leagueMemberRepo;
        this.leagueRuleRepo = leagueRuleRepo;
    }

    /**
     * Build a snapshot string suitable for use as a system message.
     *
     * @param userId optional - when non-null, also includes a "current user" section.
     * @return formatted text block, never longer than MAX_SNAPSHOT_CHARS.
     *         Never throws; falls back to a stub on database errors.
     */
    @Transactional(readOnly = true)
    public String buildSnapshot(Long userId) {
        String base = baseSnapshot();
        if (userId == null) return base;
        String userPart = userSection(userId);
        return userPart.isEmpty() ? base : base + userPart;
    }

    private String baseSnapshot() {
        long now = System.currentTimeMillis();
        String snap = cachedBase;
        if (snap != null && (now - cachedAt) < CACHE_TTL_MS) {
            return snap;
        }
        try {
            snap = computeBase();
            cachedBase = snap;
            cachedAt = now;
        } catch (Exception e) {
            log.error("Failed to build app context snapshot: {}", e.getMessage());
            snap = (cachedBase != null) ? cachedBase
                    : "=== BIGLEAGUES LIVE DATA ===\n(data unavailable)\n=== END DATA ===\n";
        }
        return snap;
    }

    private String computeBase() {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("=== BIGLEAGUES LIVE DATA ===\n");
        sb.append("Time: ").append(HUMAN_TIME.format(Instant.now())).append('\n');
        sb.append('\n');

        List<League> leagues = leagueRepo.findAll();
        List<Team> teams = teamRepo.findAll();
        List<Game> allGames = gameRepo.findAll();
        List<LeagueRule> allRules = leagueRuleRepo.findAll();
        List<LeagueMember> allLeagueMembers = leagueMemberRepo.findAll();
        List<TeamMember> allTeamMembers = teamMemberRepo.findAll();

        Map<Long, List<LeagueRule>> rulesByLeague = allRules.stream()
                .filter(r -> r.getLeague() != null)
                .collect(Collectors.groupingBy(r -> r.getLeague().getId()));

        Map<Long, List<LeagueMember>> membersByLeague = allLeagueMembers.stream()
                .filter(m -> m.getLeague() != null)
                .collect(Collectors.groupingBy(m -> m.getLeague().getId()));

        Map<Long, List<TeamMember>> rosterByTeam = allTeamMembers.stream()
                .filter(m -> m.getTeam() != null)
                .collect(Collectors.groupingBy(m -> m.getTeam().getId()));

        Map<Long, String> teamName = new HashMap<>();
        for (Team t : teams) teamName.put(t.getId(), t.getName());

        // ---- Leagues ----
        sb.append("LEAGUES:\n");
        for (League l : leagues) {
            sb.append("  id=").append(l.getId())
                    .append(" \"").append(safe(l.getName())).append("\"")
                    .append(" sport=").append(safe(l.getSport()))
                    .append(" active=").append(l.isIfActive());
            User c = l.getCommissioner();
            if (c != null) sb.append(" commissioner=").append(safe(c.getUsername()));
            sb.append('\n');

            rulesByLeague.getOrDefault(l.getId(), Collections.emptyList())
                    .stream().limit(MAX_RULES_PER_LEAGUE)
                    .forEach(r -> sb.append("    rule: ").append(safe(r.getRule())).append('\n'));

            membersByLeague.getOrDefault(l.getId(), Collections.emptyList())
                    .stream().limit(MAX_MEMBERS_PER_LEAGUE)
                    .forEach(m -> {
                        User u = m.getUser();
                        if (u != null) sb.append("    member: ").append(safe(u.getUsername()))
                                .append(" role=").append(m.getPermissionLevel()).append('\n');
                    });
        }
        sb.append('\n');

        // ---- Teams ----
        sb.append("TEAMS:\n");
        for (Team t : teams) {
            sb.append("  id=").append(t.getId())
                    .append(" \"").append(safe(t.getName())).append("\"")
                    .append(" sport=").append(safe(t.getSport()));
            League l = t.getLeague();
            if (l != null) sb.append(" league=\"").append(safe(l.getName())).append("\"");
            sb.append('\n');

            rosterByTeam.getOrDefault(t.getId(), Collections.emptyList())
                    .stream().limit(MAX_ROSTER_PER_TEAM)
                    .forEach(m -> {
                        User u = m.getUser();
                        if (u != null) sb.append("    player: ").append(safe(u.getUsername()))
                                .append(" role=").append(m.getPermissionLevel()).append('\n');
                    });
        }
        sb.append('\n');

        // ---- Upcoming games ----
        Instant now = Instant.now();
        List<Game> upcoming = allGames.stream()
                .filter(g -> g.getStatus() == GameStatus.SCHEDULED || g.getStatus() == GameStatus.IN_PROGRESS)
                .filter(g -> g.getTime() != null)
                .filter(g -> !g.getTime().isBefore(now.minusSeconds(2L * 60 * 60)))
                .sorted(Comparator.comparing(Game::getTime))
                .limit(MAX_UPCOMING_GAMES)
                .toList();

        sb.append("UPCOMING GAMES:\n");
        if (upcoming.isEmpty()) sb.append("  none\n");
        for (Game g : upcoming) {
            sb.append("  id=").append(g.getGameID())
                    .append(" ").append(formatTeam(g.getTeam1ID(), teamName))
                    .append(" vs ").append(formatTeam(g.getTeam2ID(), teamName))
                    .append(" time=").append(HUMAN_TIME.format(g.getTime()))
                    .append(" at \"").append(safe(g.getLocation())).append("\"")
                    .append(" status=").append(g.getStatus())
                    .append('\n');
        }
        sb.append('\n');

        // ---- Recent results ----
        List<Game> recent = allGames.stream()
                .filter(g -> g.getStatus() == GameStatus.COMPLETED)
                .filter(g -> g.getTime() != null)
                .sorted(Comparator.comparing(Game::getTime).reversed())
                .limit(MAX_RECENT_GAMES)
                .toList();

        sb.append("RECENT RESULTS:\n");
        if (recent.isEmpty()) sb.append("  none\n");
        for (Game g : recent) {
            String winner = g.getWinningTeamID() != null
                    ? teamName.getOrDefault(g.getWinningTeamID(), "id=" + g.getWinningTeamID())
                    : "unknown";
            sb.append("  ").append(formatTeam(g.getTeam1ID(), teamName))
                    .append(" vs ").append(formatTeam(g.getTeam2ID(), teamName))
                    .append(" winner=").append(safe(winner))
                    .append('\n');
        }
        sb.append('\n');

        sb.append("=== END DATA ===\n");
        sb.append("Use ONLY the data above for league/team/game questions. ");
        sb.append("Keep answers short and conversational. Do not use bullet points or markdown.\n");

        String result = sb.toString();

        // Hard truncation guard — prevents 400 Bad Request from Ollama when the
        // snapshot overflows the model's context window.
        if (result.length() > MAX_SNAPSHOT_CHARS) {
            log.warn("Snapshot truncated from {} to {} chars", result.length(), MAX_SNAPSHOT_CHARS);
            result = result.substring(0, MAX_SNAPSHOT_CHARS) + "\n(truncated)\n=== END DATA ===\n";
        }

        log.debug("Snapshot built: {} chars", result.length());
        return result;
    }

    private String userSection(Long userId) {
        try {
            User u = userRepo.findById(userId).orElse(null);
            if (u == null) return "";
            StringBuilder sb = new StringBuilder(256);
            sb.append("\nCURRENT USER: ").append(safe(u.getUsername()))
                    .append(" id=").append(u.getId()).append('\n');

            List<TeamMember> memberships = teamMemberRepo.findAllByUser_Id(userId);
            if (memberships.isEmpty()) {
                sb.append("Not on any teams.\n");
            } else {
                sb.append("On these teams:\n");
                for (TeamMember m : memberships) {
                    Team t = m.getTeam();
                    if (t == null) continue;
                    sb.append("  teamId=").append(t.getId())
                            .append(" \"").append(safe(t.getName())).append("\"")
                            .append(" role=").append(m.getPermissionLevel()).append('\n');
                }
            }
            sb.append("Interpret \"my team\", \"my next game\", \"we\" relative to the teams above.\n");
            return sb.toString();
        } catch (Exception e) {
            log.warn("Failed to build per-user section for userId={}: {}", userId, e.getMessage());
            return "";
        }
    }

    private static String formatTeam(Long id, Map<Long, String> names) {
        if (id == null) return "(none)";
        String n = names.get(id);
        return n != null ? "\"" + safe(n) + "\"" : "(id=" + id + ")";
    }

    private static String safe(String s) {
        if (s == null) return "";
        return s.replace("\"", "'").replace("\n", " ").replace("\r", " ");
    }
}
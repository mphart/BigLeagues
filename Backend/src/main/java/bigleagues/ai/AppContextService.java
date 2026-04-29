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
 * by ollama. The snapshot is injected as a system message on every
 * chat turn so the LLM can answer questions like "when is team 1's next game",
 * "who's on the Cyclones", "who runs league 2", and "what are the rules for
 * league 1" using live data instead of guessing.
 *
 * SUPPORTS: User, team, league and game context
 * @author Dylan Kramer
 */
@Service
public class AppContextService {

    private static final Logger log = LoggerFactory.getLogger(AppContextService.class);

    // How long the base snapshot stays cached. Keeps chat fast under load. */
    private static final long CACHE_TTL_MS = 30_000L;

    // Caps to keep the snapshot from blowing up the prompt on large datasets. */
    private static final int MAX_UPCOMING_GAMES = 30;
    private static final int MAX_RECENT_GAMES = 10;

    // Human-readable, unambiguous time format for the LLM to reason about. */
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
     * @param userId optional - when non-null, also includes a "current user" section
     *               with that user's team memberships. Pass null for a global-only snapshot.
     * @return a formatted text block describing leagues (with their rules and members),
     *         teams (with their rosters), upcoming games, and recent results.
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
            // If the DB is down, prefer a stale cache to nothing.
            snap = (cachedBase != null) ? cachedBase
                    : "=== BIGLEAGUES LIVE DATA ===\n(BigLeagues data is unavailable right now.)\n=== END DATA ===\n";
        }
        return snap;
    }

    private String computeBase() {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("=== BIGLEAGUES LIVE DATA ===\n");
        sb.append("Server time (UTC): ").append(HUMAN_TIME.format(Instant.now())).append('\n');
        sb.append('\n');

        //Bulk-load everything once.
        // @ManyToOne associations on these entities default to EAGER fetch, so
        // .getUser()/.getLeague()/.getTeam() inside the loops do not trigger
        // N+1 queries. The outer @Transactional keeps the session open either way.
        List<League> leagues = leagueRepo.findAll();
        List<Team> teams = teamRepo.findAll();
        List<Game> allGames = gameRepo.findAll();
        List<LeagueRule> allRules = leagueRuleRepo.findAll();
        List<LeagueMember> allLeagueMembers = leagueMemberRepo.findAll();
        List<TeamMember> allTeamMembers = teamMemberRepo.findAll();

        // Group child rows by parent id so we can render them inline.
        Map<Long, List<LeagueRule>> rulesByLeague = allRules.stream()
                .filter(r -> r.getLeague() != null)
                .collect(Collectors.groupingBy(r -> r.getLeague().getId()));

        Map<Long, List<LeagueMember>> membersByLeague = allLeagueMembers.stream()
                .filter(m -> m.getLeague() != null)
                .collect(Collectors.groupingBy(m -> m.getLeague().getId()));

        Map<Long, List<TeamMember>> rosterByTeam = allTeamMembers.stream()
                .filter(m -> m.getTeam() != null)
                .collect(Collectors.groupingBy(m -> m.getTeam().getId()));

        // teamId -> name lookup so game lines are readable.
        Map<Long, String> teamName = new HashMap<>();
        for (Team t : teams) teamName.put(t.getId(), t.getName());

        //Leagues (with rules and members nested under each one)
        sb.append("LEAGUES (").append(leagues.size()).append("):\n");
        if (leagues.isEmpty()) sb.append("  (none)\n");
        for (League l : leagues) {
            sb.append("  - id=").append(l.getId())
                    .append(" name=\"").append(safe(l.getName())).append("\"")
                    .append(" sport=\"").append(safe(l.getSport())).append("\"")
                    .append(" state=\"").append(safe(l.getState())).append("\"")
                    .append(" zip=").append(l.getZipcode())
                    .append(" active=").append(l.isIfActive());
            User c = l.getCommissioner();
            if (c != null) {
                sb.append(" commissioner=\"").append(safe(c.getUsername()))
                        .append("\"(id=").append(c.getId()).append(")");
            }
            sb.append('\n');

            List<LeagueRule> rules = rulesByLeague.getOrDefault(l.getId(), Collections.emptyList());
            if (!rules.isEmpty()) {
                sb.append("    Rules:\n");
                int idx = 1;
                for (LeagueRule r : rules) {
                    sb.append("      ").append(idx++).append(". ")
                            .append(safe(r.getRule())).append('\n');
                }
            }

            List<LeagueMember> members = membersByLeague.getOrDefault(l.getId(), Collections.emptyList());
            if (!members.isEmpty()) {
                sb.append("    Members (").append(members.size()).append("):\n");
                for (LeagueMember m : members) {
                    User u = m.getUser();
                    if (u == null) continue;
                    sb.append("      - user=\"").append(safe(u.getUsername())).append("\"")
                            .append(" id=").append(u.getId())
                            .append(" role=").append(m.getPermissionLevel())
                            .append('\n');
                }
            }
        }
        sb.append('\n');

        //Teams (with rosters nested under each one)
        sb.append("TEAMS (").append(teams.size()).append("):\n");
        if (teams.isEmpty()) sb.append("  (none)\n");
        for (Team t : teams) {
            sb.append("  - id=").append(t.getId())
                    .append(" name=\"").append(safe(t.getName())).append("\"")
                    .append(" sport=\"").append(safe(t.getSport())).append("\"");
            League l = t.getLeague();
            if (l != null) {
                sb.append(" leagueId=").append(l.getId())
                        .append(" leagueName=\"").append(safe(l.getName())).append("\"");
            }
            sb.append('\n');

            List<TeamMember> roster = rosterByTeam.getOrDefault(t.getId(), Collections.emptyList());
            if (!roster.isEmpty()) {
                sb.append("    Roster (").append(roster.size()).append("):\n");
                for (TeamMember m : roster) {
                    User u = m.getUser();
                    if (u == null) continue;
                    sb.append("      - user=\"").append(safe(u.getUsername())).append("\"");
                    String name = u.getName();
                    if (name != null && !name.isBlank()) {
                        sb.append(" name=\"").append(safe(name)).append("\"");
                    }
                    sb.append(" id=").append(u.getId())
                            .append(" role=").append(m.getPermissionLevel())
                            .append('\n');
                }
            }
        }
        sb.append('\n');

        Instant now = Instant.now();

        //Upcoming / in-progress games
        // Includes games up to 2h in the past so an in-progress game still shows up.
        List<Game> upcoming = allGames.stream()
                .filter(g -> g.getStatus() == GameStatus.SCHEDULED || g.getStatus() == GameStatus.IN_PROGRESS)
                .filter(g -> g.getTime() != null)
                .filter(g -> !g.getTime().isBefore(now.minusSeconds(2L * 60 * 60)))
                .sorted(Comparator.comparing(Game::getTime))
                .limit(MAX_UPCOMING_GAMES)
                .toList();

        sb.append("UPCOMING / IN-PROGRESS GAMES (").append(upcoming.size()).append(", soonest first):\n");
        if (upcoming.isEmpty()) sb.append("  (none scheduled)\n");
        for (Game g : upcoming) {
            sb.append("  - gameId=").append(g.getGameID())
                    .append(" leagueId=").append(g.getLeagueID())
                    .append(" team1=").append(formatTeam(g.getTeam1ID(), teamName))
                    .append(" team2=").append(formatTeam(g.getTeam2ID(), teamName))
                    .append(" time=").append(HUMAN_TIME.format(g.getTime()))
                    .append(" location=\"").append(safe(g.getLocation())).append("\"")
                    .append(" status=").append(g.getStatus())
                    .append('\n');
        }
        sb.append('\n');

        //Recent completed games
        List<Game> recent = allGames.stream()
                .filter(g -> g.getStatus() == GameStatus.COMPLETED)
                .filter(g -> g.getTime() != null)
                .sorted(Comparator.comparing(Game::getTime).reversed())
                .limit(MAX_RECENT_GAMES)
                .toList();

        sb.append("RECENT RESULTS (").append(recent.size()).append(", most recent first):\n");
        if (recent.isEmpty()) sb.append("  (none yet)\n");
        for (Game g : recent) {
            String winner = g.getWinningTeamID() != null
                    ? teamName.getOrDefault(g.getWinningTeamID(), "id=" + g.getWinningTeamID())
                    : "unknown";
            sb.append("  - gameId=").append(g.getGameID())
                    .append(' ').append(formatTeam(g.getTeam1ID(), teamName))
                    .append(" vs ").append(formatTeam(g.getTeam2ID(), teamName))
                    .append(" winner=\"").append(safe(winner)).append("\"")
                    .append(" played=").append(HUMAN_TIME.format(g.getTime()))
                    .append('\n');
        }
        sb.append('\n');

        sb.append("=== END DATA ===\n");
        sb.append("INSTRUCTIONS FOR ANSWERING DATA QUESTIONS:\n");
        sb.append("- When asked about teams, leagues, games, schedules, results, rosters, members, or rules, use ONLY the data above.\n");
        sb.append("- If the answer is not in the data, say so plainly. Do not guess or invent details.\n");
        sb.append("- Roles in leagues are OWNER, MEMBER, or REF. Roles on teams are OWNER, COACH, or PLAYER. The league commissioner is listed on the league line itself.\n");
        sb.append("- When stating a game time, convert the UTC value into a natural-sounding sentence ");
        sb.append("(e.g. \"this Saturday at 3 PM\" if obvious from server time, otherwise the date and time).\n");
        sb.append("- If the user names a team, league, or person that does not appear above, tell them you don't see it.\n");

        return sb.toString();
    }

    private String userSection(Long userId) {
        try {
            User u = userRepo.findById(userId).orElse(null);
            if (u == null) return "";
            StringBuilder sb = new StringBuilder(256);
            sb.append("\n=== CURRENT USER ===\n");
            sb.append("userId=").append(u.getId())
                    .append(" username=\"").append(safe(u.getUsername())).append("\"")
                    .append(" name=\"").append(safe(u.getName())).append("\"\n");

            List<TeamMember> memberships = teamMemberRepo.findAllByUser_Id(userId);
            if (memberships.isEmpty()) {
                sb.append("This user is not on any teams.\n");
            } else {
                sb.append("Teams this user is on:\n");
                for (TeamMember m : memberships) {
                    Team t = m.getTeam();
                    if (t == null) continue;
                    sb.append("  - teamId=").append(t.getId())
                            .append(" name=\"").append(safe(t.getName())).append("\"")
                            .append(" role=").append(m.getPermissionLevel())
                            .append('\n');
                }
            }
            sb.append("When the user says \"my team\", \"my next game\", \"we\", or similar, ");
            sb.append("interpret it relative to the teams listed above.\n");
            sb.append("=== END USER ===\n");
            return sb.toString();
        } catch (Exception e) {
            log.warn("Failed to build per-user section for userId={}: {}", userId, e.getMessage());
            return "";
        }
    }

    private static String formatTeam(Long id, Map<Long, String> names) {
        if (id == null) return "(none)";
        String n = names.get(id);
        return n != null ? "\"" + safe(n) + "\"(id=" + id + ")" : "(id=" + id + ")";
    }

    //keep the snapshot a single block by stripping newlines and escaping quotes.
    private static String safe(String s) {
        if (s == null) return "";
        return s.replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }
}
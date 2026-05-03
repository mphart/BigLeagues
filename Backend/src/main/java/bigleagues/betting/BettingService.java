package bigleagues.betting;

import bigleagues.Games.Game;
import bigleagues.Games.GameRepository;
import bigleagues.Games.GameStatus;
import bigleagues.betting.BettingDTOs.*;
import bigleagues.stats.GameStat;
import bigleagues.stats.GameStatRepository;
import bigleagues.users.User;
import bigleagues.users.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * All betting business logic
 *  RULES:
 *   Stake is deducted from the wallet atomically at placement.
 *   You cannot bet on a game that is IN_PROGRESS or COMPLETED.
 *   You cannot bet more than your current balance.
 *   You cannot place the same bet (same market, same direction) twice on the same game.
 *   Settlement is idempotent — calling it twice won't double-credit winners.
 *   Lines are generated once and never change after first access.
 *
 * @author Dylan Kramer
 */
@Service
public class BettingService {

    //Spread pool to make realistic looking betting lines
    private static final double[] SPREAD_POOL = {
            -10.5, -8.5, -7.0, -5.5, -4.0, -3.5, -3.0, -2.5, -1.5,
            0.0,
            1.5, 2.5, 3.0, 3.5, 4.0, 5.5, 7.0, 8.5, 10.5
    };

    private final BigBucksWalletRepository walletRepo;
    private final GameLineRepository lineRepo;
    private final BetRepository betRepo;
    private final GameRepository gameRepo;
    private final UserRepository userRepo;
    private final GameStatRepository statRepo;
    private final Random rng = new Random();

    public BettingService(BigBucksWalletRepository walletRepo,
                          GameLineRepository lineRepo,
                          BetRepository betRepo,
                          GameRepository gameRepo,
                          UserRepository userRepo,
                          GameStatRepository statRepo) {
        this.walletRepo = walletRepo;
        this.lineRepo = lineRepo;
        this.betRepo = betRepo;
        this.gameRepo = gameRepo;
        this.userRepo = userRepo;
        this.statRepo = statRepo;
    }

    /**
     * Returns the user's wallet, creating it with the default 1000 BigBucks
     * balance
     */
    @Transactional
    public WalletDTO getWallet(Long userId) {
        BigBucksWallet wallet = getOrCreateWallet(userId);
        return toWalletDTO(wallet);
    }

    /**
     * Fake checkout endpoint — adds a specified amount of BigBucks to the user's wallet.
     * Validates that the amount is positive.
     */
    @Transactional
    public WalletDTO topUp(Long userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Top-up amount must be greater than zero");
        }
        BigBucksWallet wallet = getOrCreateWallet(userId);
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepo.save(wallet);
        return toWalletDTO(wallet);
    }

    /**
     * Returns the betting line for a game. If one does not exist yet it is
     * generated, persisted, and returned — so it never changes after first access.
     *
     * If {requestPlayerId} and {requestStatName} are both provided,
     * the player-stat line for that combo is also generated (if not yet present)
     * and returned inside the map.
     */
    @Transactional
    public GameLineDTO getOrGenerateLine(Long gameId, Long requestPlayerId, String requestStatName) {
        Game game = requireGame(gameId);
        GameLine line = lineRepo.findByGame_GameID(gameId)
                .orElseGet(() -> generateLine(game));

        if (requestPlayerId != null && requestStatName != null && !requestStatName.isBlank()) {
            String key = GameLine.statKey(requestPlayerId, requestStatName);
            if (!line.getPlayerStatLines().containsKey(key)) {
                double playerLine = generatePlayerStatLine(requestStatName);
                line.getPlayerStatLines().put(key, playerLine);
                lineRepo.save(line);
            }
        }

        return toLineDTO(line);
    }

    /**
     * Places a bet. Validates the game is still SCHEDULED, the user has
     * sufficient balance, and they haven't already bet on the same market.
     * Stake is deducted immediately.
     */
    @Transactional
    public BetDTO placeBet(Long userId, PlaceBetRequest req) {
        //validation
        if (req.amount() == null || req.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bet amount must be greater than zero");
        }
        BetType betType;
        try {
            betType = BetType.valueOf(req.betType().toUpperCase().trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("betType must be TEAM_WIN or PLAYER_STAT");
        }

        Game game = requireGame(req.gameId());
        if (game.getStatus() != GameStatus.SCHEDULED) {
            throw new IllegalStateException("Bets can only be placed on SCHEDULED games");
        }

        User user = requireUser(userId);
        BigBucksWallet wallet = getOrCreateWallet(userId);
        if (wallet.getBalance().compareTo(req.amount()) < 0) {
            throw new IllegalStateException(
                    "Insufficient BigBucks. Balance: " + wallet.getBalance() +
                            ", requested: " + req.amount());
        }

        Bet bet = new Bet(user, game, betType, req.amount());

        if (betType == BetType.TEAM_WIN) {
            validateTeamWinBet(req, game, userId);
            bet.setTargetTeamId(req.targetTeamId());

        } else { // PLAYER_STAT
            validatePlayerStatBet(req, game, userId);
            StatDirection direction = StatDirection.valueOf(req.statDirection().toUpperCase().trim());
            User targetPlayer = requireUser(req.targetPlayerId());

            // Ensure a line exists for this player/stat combo
            GameLine line = lineRepo.findByGame_GameID(game.getGameID())
                    .orElseGet(() -> generateLine(game));
            String key = GameLine.statKey(req.targetPlayerId(), req.statName());
            double statLine = line.getPlayerStatLines().computeIfAbsent(key,
                    k -> generatePlayerStatLine(req.statName()));
            lineRepo.save(line);

            bet.setTargetPlayer(targetPlayer);
            bet.setStatName(req.statName().toLowerCase().trim());
            bet.setStatLine(statLine);
            bet.setStatDirection(direction);
        }

        // Deduct stake
        wallet.setBalance(wallet.getBalance().subtract(req.amount()));
        walletRepo.save(wallet);
        betRepo.save(bet);
        return toBetDTO(bet);
    }

    // Returns every bet the user has ever placed, newest first.
    public List<BetDTO> getMyBets(Long userId) {
        return betRepo.findAllByUser_IdOrderByPlacedAtDesc(userId)
                .stream().map(this::toBetDTO).toList();
    }

    /**
     * Returns the list of player stats that MUST be recorded before all
     * PLAYER_STAT bets on this game can be settled. Each entry tells the
     * ref/admin which player, which stat, what the line was, how many bets
     * are waiting, and whether the stat has already been entered.
     *
     * A stat is "missing" (currentValue = null) if there is no matching row
     * in game_stats yet. Once all currentValues are non-null, the game is
     * ready to settle.
     */
    public List<RequiredStatDTO> getRequiredStats(Long gameId) {
        requireGame(gameId);
        List<Bet> pending = betRepo.findAllByGame_GameIDAndStatus(gameId, BetStatus.PENDING);

        // Group PLAYER_STAT bets by (userId, statName) to count how many bets
        // need each stat and to deduplicate the required list.
        Map<String, List<Bet>> grouped = pending.stream()
                .filter(b -> b.getBetType() == BetType.PLAYER_STAT)
                .collect(Collectors.groupingBy(
                        b -> GameLine.statKey(b.getTargetPlayer().getId(), b.getStatName())));

        List<RequiredStatDTO> result = new ArrayList<>();
        for (Map.Entry<String, List<Bet>> entry : grouped.entrySet()) {
            List<Bet> bets = entry.getValue();
            Bet sample = bets.get(0);
            User player = sample.getTargetPlayer();

            // Check whether this stat has been recorded yet
            List<GameStat> existing = statRepo.findAllByGame_GameIDAndUser_Id(gameId, player.getId());
            Double currentValue = existing.stream()
                    .filter(s -> s.getStatName().equalsIgnoreCase(sample.getStatName()))
                    .map(GameStat::getStatValue)
                    .findFirst()
                    .orElse(null);

            result.add(new RequiredStatDTO(
                    player.getId(),
                    player.getUsername(),
                    sample.getStatName(),
                    sample.getStatLine(),
                    currentValue,
                    bets.size()
            ));
        }

        // Sort by most bets waiting first so the ref knows what's highest priority
        result.sort(Comparator.comparingInt(RequiredStatDTO::betsCount).reversed());
        return result;
    }

    /**
     * Settles all PENDING bets on the given game. The game must be COMPLETED
     * and have a winningTeamID set. Can be called multiple times safely —
     * already-settled bets are skipped.
     *
     * Pool settlement RULES:
     *  TEAM_WIN: one pool per game. Everyone who picked the winner
     *       shares the total pool in proportion to their stake.
     *  PLAYER_STAT: one pool per (player, statName) combo.
     *       Everyone who guessed the correct direction (OVER/UNDER) shares
     *       the pool for that stat. Exact ties (push) refund the stake.
     */
    @Transactional
    public String settleBets(Long gameId) {
        Game game = requireGame(gameId);
        if (game.getStatus() != GameStatus.COMPLETED) {
            throw new IllegalStateException("Game must be COMPLETED before settling bets");
        }
        if (game.getWinningTeamID() == null) {
            throw new IllegalStateException("Game has no winningTeamID set — cannot settle TEAM_WIN bets");
        }

        List<Bet> pending = betRepo.findAllByGame_GameIDAndStatus(gameId, BetStatus.PENDING);
        if (pending.isEmpty()) return "No pending bets to settle for game " + gameId;

        int settled = 0;

        //Settle TEAM_WIN bets
        List<Bet> teamBets = pending.stream()
                .filter(b -> b.getBetType() == BetType.TEAM_WIN).toList();
        settled += settleTeamPool(teamBets, game.getWinningTeamID());

        //Settle PLAYER_STAT bets grouped by (player, statName)
        Map<String, List<Bet>> statGroups = pending.stream()
                .filter(b -> b.getBetType() == BetType.PLAYER_STAT)
                .collect(Collectors.groupingBy(
                        b -> GameLine.statKey(b.getTargetPlayer().getId(), b.getStatName())));

        for (List<Bet> group : statGroups.values()) {
            Bet sample = group.get(0);
            User player = sample.getTargetPlayer();
            List<GameStat> stats = statRepo.findAllByGame_GameIDAndUser_Id(gameId, player.getId());
            OptionalDouble actual = stats.stream()
                    .filter(s -> s.getStatName().equalsIgnoreCase(sample.getStatName()))
                    .mapToDouble(GameStat::getStatValue)
                    .findFirst();

            if (actual.isEmpty()) {
                //Stat not recorded yet
                continue;
            }

            settled += settleStatPool(group, actual.getAsDouble());
        }

        return "Settled " + settled + " bet(s) for game " + gameId;
    }

    private int settleTeamPool(List<Bet> bets, Long winningTeamId) {
        if (bets.isEmpty()) return 0;

        BigDecimal totalPool = bets.stream()
                .map(Bet::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Bet> winners = bets.stream()
                .filter(b -> winningTeamId.equals(b.getTargetTeamId())).toList();
        List<Bet> losers  = bets.stream()
                .filter(b -> !winningTeamId.equals(b.getTargetTeamId())).toList();

        // Credit winners their proportional share of the full pool
        BigDecimal winnersStakeTotal = winners.stream()
                .map(Bet::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Instant now = Instant.now();
        for (Bet w : winners) {
            BigDecimal share = winnersStakeTotal.compareTo(BigDecimal.ZERO) == 0
                    ? w.getAmount()
                    : totalPool.multiply(w.getAmount()).divide(winnersStakeTotal, 2, RoundingMode.DOWN);
            w.setStatus(BetStatus.WON);
            w.setPayout(share);
            w.setSettledAt(now);
            creditWallet(w.getUser().getId(), share);
        }
        for (Bet l : losers) {
            l.setStatus(BetStatus.LOST);
            l.setPayout(BigDecimal.ZERO);
            l.setSettledAt(now);
        }
        betRepo.saveAll(bets);
        return bets.size();
    }

    private int settleStatPool(List<Bet> bets, double actualValue) {
        if (bets.isEmpty()) return 0;
        double line = bets.get(0).getStatLine();
        Instant now = Instant.now();

        // Push — exact tie — refund everyone
        if (Double.compare(actualValue, line) == 0) {
            for (Bet b : bets) {
                b.setStatus(BetStatus.LOST); // LOST with full refund = push
                b.setPayout(b.getAmount());
                b.setSettledAt(now);
                creditWallet(b.getUser().getId(), b.getAmount());
            }
            betRepo.saveAll(bets);
            return bets.size();
        }

        StatDirection winningDirection = actualValue > line ? StatDirection.OVER : StatDirection.UNDER;

        BigDecimal totalPool = bets.stream()
                .map(Bet::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Bet> winners = bets.stream()
                .filter(b -> b.getStatDirection() == winningDirection).toList();
        List<Bet> losers  = bets.stream()
                .filter(b -> b.getStatDirection() != winningDirection).toList();

        BigDecimal winnersStakeTotal = winners.stream()
                .map(Bet::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        for (Bet w : winners) {
            BigDecimal share = winnersStakeTotal.compareTo(BigDecimal.ZERO) == 0
                    ? w.getAmount()
                    : totalPool.multiply(w.getAmount()).divide(winnersStakeTotal, 2, RoundingMode.DOWN);
            w.setStatus(BetStatus.WON);
            w.setPayout(share);
            w.setSettledAt(now);
            creditWallet(w.getUser().getId(), share);
        }
        for (Bet l : losers) {
            l.setStatus(BetStatus.LOST);
            l.setPayout(BigDecimal.ZERO);
            l.setSettledAt(now);
        }
        betRepo.saveAll(bets);
        return bets.size();
    }

    private void creditWallet(Long userId, BigDecimal amount) {
        BigBucksWallet wallet = getOrCreateWallet(userId);
        wallet.setBalance(wallet.getBalance().add(amount));
        walletRepo.save(wallet);
    }

    private BigBucksWallet getOrCreateWallet(Long userId) {
        return walletRepo.findByUser_Id(userId).orElseGet(() -> {
            User user = requireUser(userId);
            return walletRepo.save(new BigBucksWallet(user));
        });
    }

    private GameLine generateLine(Game game) {
        double spread = SPREAD_POOL[rng.nextInt(SPREAD_POOL.length)];
        int[] mls = spreadToMoneyLines(spread);
        return lineRepo.save(new GameLine(game, spread, mls[0], mls[1]));
    }

    /**
     * Converts a point spread into a pair of money lines that look
     * realistic.
     */
    private int[] spreadToMoneyLines(double spread) {
        if (spread == 0.0) return new int[]{-110, -110};
        double absSpread = Math.abs(spread);
        // Favourite ML: roughly -100 - (spread * 18), rounded to nearest 5
        int favML = -(int) (Math.round((100 + absSpread * 18) / 5.0) * 5);
        // Underdog ML: a bit less than the mirror to build in house juice
        int dogML = (int) (Math.round((100 + absSpread * 13) / 5.0) * 5);
        return spread < 0
                ? new int[]{favML, dogML}   // team1 favoured
                : new int[]{dogML, favML};  // team2 favoured
    }

    /**
     * Generates a realistic-looking over/under line for a player stat.
     * Uses stat-name hints to produce sport-appropriate ranges.
     */
    private double generatePlayerStatLine(String statName) {
        String s = statName.toLowerCase().trim();
        double base;
        if (s.contains("point") || s.contains("score"))   base = 10 + rng.nextDouble() * 25; // 10–35
        else if (s.contains("assist"))                     base = 1 + rng.nextDouble() * 10;  // 1–11
        else if (s.contains("rebound"))                    base = 2 + rng.nextDouble() * 12;  // 2–14
        else if (s.contains("goal"))                       base = 0.5 + rng.nextDouble() * 3; // 0.5–3.5
        else if (s.contains("save"))                       base = 2 + rng.nextDouble() * 8;   // 2–10
        else if (s.contains("strike") || s.contains("k")) base = 3 + rng.nextDouble() * 9;   // 3–12
        else                                               base = 1 + rng.nextDouble() * 15;  // fallback

        // Round to nearest 0.5 for a clean betting line
        return Math.round(base * 2) / 2.0;
    }

    private void validateTeamWinBet(PlaceBetRequest req, Game game, Long userId) {
        if (req.targetTeamId() == null) {
            throw new IllegalArgumentException("targetTeamId is required for TEAM_WIN bets");
        }
        Long t1 = game.getTeam1ID(), t2 = game.getTeam2ID();
        if (!req.targetTeamId().equals(t1) && !req.targetTeamId().equals(t2)) {
            throw new IllegalArgumentException(
                    "targetTeamId must be one of the teams in this game (team1=" + t1 + ", team2=" + t2 + ")");
        }
        if (betRepo.existsByUser_IdAndGame_GameIDAndBetTypeAndTargetTeamId(
                userId, req.gameId(), BetType.TEAM_WIN, req.targetTeamId())) {
            throw new IllegalStateException("You have already placed a TEAM_WIN bet on this game for that team");
        }
    }

    private void validatePlayerStatBet(PlaceBetRequest req, Game game, Long userId) {
        if (req.targetPlayerId() == null || req.statName() == null || req.statName().isBlank()) {
            throw new IllegalArgumentException("targetPlayerId and statName are required for PLAYER_STAT bets");
        }
        if (req.statDirection() == null) {
            throw new IllegalArgumentException("statDirection must be OVER or UNDER");
        }
        StatDirection dir;
        try {
            dir = StatDirection.valueOf(req.statDirection().toUpperCase().trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("statDirection must be OVER or UNDER");
        }
        if (betRepo.existsByUser_IdAndGame_GameIDAndBetTypeAndTargetPlayer_IdAndStatNameAndStatDirection(
                userId, req.gameId(), BetType.PLAYER_STAT,
                req.targetPlayerId(), req.statName().toLowerCase().trim(), dir)) {
            throw new IllegalStateException(
                    "You already have a " + dir + " bet on " + req.statName() + " for that player in this game");
        }
    }

    private Game requireGame(Long gameId) {
        Game g = gameRepo.findByGameID(gameId);
        if (g == null) throw new NoSuchElementException("No game found with id " + gameId);
        return g;
    }

    private User requireUser(Long userId) {
        return userRepo.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("No user found with id " + userId));
    }

    //DTO mappings
    private WalletDTO toWalletDTO(BigBucksWallet w) {
        return new WalletDTO(w.getUser().getId(), w.getUser().getUsername(), w.getBalance());
    }

    private GameLineDTO toLineDTO(GameLine l) {
        return new GameLineDTO(
                l.getGame().getGameID(),
                l.getTeam1Spread(),
                l.getTeam1MoneyLine(),
                l.getTeam2MoneyLine(),
                Collections.unmodifiableMap(l.getPlayerStatLines()));
    }

    private BetDTO toBetDTO(Bet b) {
        return new BetDTO(
                b.getId(),
                b.getGame().getGameID(),
                b.getBetType().name(),
                b.getStatus(),
                b.getAmount(),
                b.getPayout(),
                b.getPlacedAt().toString(),
                b.getSettledAt() != null ? b.getSettledAt().toString() : null,
                b.getTargetTeamId(),
                b.getTargetPlayer() != null ? b.getTargetPlayer().getId() : null,
                b.getTargetPlayer() != null ? b.getTargetPlayer().getUsername() : null,
                b.getStatName(),
                b.getStatLine(),
                b.getStatDirection() != null ? b.getStatDirection().name() : null
        );
    }
}
package bigleagues.betting;

import bigleagues.users.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * One wallet per user. Created on first access with a default balance
 * of 1000 BigBucks so no changes to the existing user-creation flow are needed.
 *
 * @author Dylan Kramer
 */
@Entity
@Table(name = "bigbucks_wallets")
@Getter
@Setter
@NoArgsConstructor
public class BigBucksWallet {

    // Default starting balance every new wallet receives.
    public static final BigDecimal DEFAULT_BALANCE = new BigDecimal("1000.00");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal balance;

    public BigBucksWallet(User user) {
        this.user = user;
        this.balance = DEFAULT_BALANCE;
    }
}
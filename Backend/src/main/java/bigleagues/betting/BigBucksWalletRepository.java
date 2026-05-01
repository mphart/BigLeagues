package bigleagues.betting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Dylan Kramer
 */
@Repository
public interface BigBucksWalletRepository extends JpaRepository<BigBucksWallet, Long> {
    Optional<BigBucksWallet> findByUser_Id(Long userId);
}
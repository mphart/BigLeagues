package bigleagues.leagues.stream;

import com.github.f4b6a3.ulid.Ulid;
import org.springframework.data.jpa.repository.*;

public interface StreamRepository extends JpaRepository<Stream, Ulid> {
  java.util.List<Stream> findByGameGameID(Long gameId);
}

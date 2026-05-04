package bigleagues.teams;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {
  boolean existsByTeam_IdAndUser_Id(Long teamId, Long userId);

  java.util.Optional<TeamMember> findByTeam_IdAndUser_Id(Long teamId, Long userId);

  List<TeamMember> findAllByTeam_Id(Long teamId);

  List<TeamMember> findAllByUser_Id(Long userId);

  List<Team> findAllTeamsByUserId(Long userId);
}

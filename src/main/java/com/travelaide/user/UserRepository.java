package com.travelaide.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

  Optional<User> findByIdOrEmail(String id, String email);

  @Modifying
  @Query(
      value =
          """
          INSERT INTO users (id, email)
          VALUES (:id, :email)
          ON CONFLICT DO NOTHING
          """,
      nativeQuery = true)
  void upsertUser(@Param("id") String id, @Param("email") String email);
}

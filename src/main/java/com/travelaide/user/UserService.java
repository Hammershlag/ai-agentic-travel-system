package com.travelaide.user;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;


@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;

  @Transactional
  public void addIfNotExists(String id, String email) {
    Optional<User> existing = userRepository.findByIdOrEmail(id, email);

    if (existing.isPresent()) {
      User user = existing.get();
      if (!user.getEmail().equals(email)) {
        user.setEmail(email);
        userRepository.save(user);
      }
      return;
    }

    userRepository.upsertUser(id, email);
  }
}

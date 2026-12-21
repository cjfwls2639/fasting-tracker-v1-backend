package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.CurrentUserResponse;
import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.github.cjfwls2639.fastingtracker.dto.UserCreateRequest;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.exception.DuplicateEmailException;
import com.github.cjfwls2639.fastingtracker.exception.LoginFailedExecption;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .map(CurrentUserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public void createUser(UserCreateRequest request) {

        if(userRepository.existsByEmail((request.email()))){
            throw new DuplicateEmailException(request.email());
        }

        String encodedPassword =
                passwordEncoder.encode(request.password());

        User user = new User(
                request.email(),
                encodedPassword,
                request.nickname()
        );

        userRepository.save(user);
    }

    public User login(LoginRequest request){

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(LoginFailedExecption::new);

        String encodedPassword = user.getPassword();
        if(encodedPassword == null
            || !passwordEncoder.matches(request.password(), encodedPassword)){
            throw new LoginFailedExecption();
        }

        return user;
    }

    public User loginWithGoogle(String subject, String email, String nickname) {
        return userRepository.findByGoogleSubject(subject)
                .orElseGet(() -> createGoogleUser(subject, email, nickname));
    }

    private User createGoogleUser(String subject, String email, String nickname) {
        try {
            return userRepository.saveAndFlush(
                    User.fromGoogle(email, nickname, subject)
            );
        } catch (DataIntegrityViolationException exception) {
            return userRepository.findByGoogleSubject(subject)
                    .orElseThrow(() -> userRepository.existsByEmail(email)
                            ? new DuplicateEmailException(email)
                            : exception);
        }
    }
}
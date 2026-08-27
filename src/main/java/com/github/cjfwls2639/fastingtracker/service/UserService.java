package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.dto.LoginRequest;
import com.github.cjfwls2639.fastingtracker.dto.UserCreateRequest;
import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.exception.DuplicateEmailException;
import com.github.cjfwls2639.fastingtracker.exception.LoginFailedExecption;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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

        boolean matches = passwordEncoder.matches(
                request.password(),
                user.getPassword()
        );

        if (!matches){
            throw new LoginFailedExecption();
        }

        return user;
    }
}
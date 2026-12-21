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

    @Transactional
    public void setInitialPassword(Long userId, GoogleTokenVerifier.Account google, String password) {
        // 두 기기가 동시에 요청해도 먼저 설정한 비밀번호를 바꿀 수 없다.
        User user = userRepository.findForAccountUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (google == null || !user.isLinkedToGoogle(google.subject())) {
            throw new GoogleDeletionFailure(GoogleDeletionFailure.Code.ACCOUNT_MISMATCH);
        }
        if (user.hasPassword() || !user.setInitialPassword(google.subject(), passwordEncoder.encode(password))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        // 조회한 엔티티의 변경 사항은 트랜잭션 커밋 시 저장된다.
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
package com.github.cjfwls2639.fastingtracker.service;

import com.github.cjfwls2639.fastingtracker.entity.User;
import com.github.cjfwls2639.fastingtracker.repository.FastingSessionRepository;
import com.github.cjfwls2639.fastingtracker.repository.MealRepository;
import com.github.cjfwls2639.fastingtracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountDeletionService {
    private final UserRepository users;
    private final MealRepository meals;
    private final FastingSessionRepository fasts;
    private final PasswordEncoder passwords;

    public AccountDeletionService(UserRepository users, MealRepository meals,
                                  FastingSessionRepository fasts, PasswordEncoder passwords) {
        this.users = users;
        this.meals = meals;
        this.fasts = fasts;
        this.passwords = passwords;
    }

    // 계정 선택 직후 호출한다. 계정 생성, 연결, 삭제를 수행하지 않는다.
    @Transactional(readOnly = true)
    public void checkGoogle(Long userId, GoogleTokenVerifier.Account google) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        requireLinkedGoogle(user, google);
    }

    private void requireLinkedGoogle(User user, GoogleTokenVerifier.Account google) {
        if (google == null || !user.isLinkedToGoogle(google.subject())) {
            throw new GoogleDeletionFailure(GoogleDeletionFailure.Code.ACCOUNT_MISMATCH);
        }
    }

    @Transactional
    public void delete(Long userId, String password, GoogleTokenVerifier.Account google) {
        User user = users.findForAccountUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));

        if (!matches(user, password, google)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "본인 확인에 실패했습니다.");
        }

        // V1의 두 외래 키는 회원을 삭제하기 전에 직접 정리한다.
        meals.deleteRecordsForUser(userId);
        fasts.deleteRecordsForUser(userId);

        // V3에서 users → refresh_sessions → refresh_tokens 순으로 자동 삭제된다.
        users.delete(user);
        users.flush();
    }

    private boolean matches(User user, String password, GoogleTokenVerifier.Account google) {
        if (google != null) {
            // 최종 삭제 시 잠금을 획득한 뒤 현재 연결을 다시 확인한다.
            requireLinkedGoogle(user, google);
            return password == null;
        }
        return password != null && !password.isBlank() && user.getPassword() != null
                && passwords.matches(password, user.getPassword());
    }
}

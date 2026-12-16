package com.github.cjfwls2639.fastingtracker.controller;

import com.github.cjfwls2639.fastingtracker.dto.LoginResponse;
import com.github.cjfwls2639.fastingtracker.service.GoogleLinkService;
import com.github.cjfwls2639.fastingtracker.service.GoogleTokenVerifier;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@ConditionalOnProperty(name = "google.client.id")
public class GoogleLinkController {
    private final GoogleTokenVerifier verifier;
    private final GoogleLinkService links;

    public GoogleLinkController(GoogleTokenVerifier verifier, GoogleLinkService links) {
        this.verifier = verifier;
        this.links = links;
    }

    @PostMapping("/login/google/link")
    public LoginResponse link(
            @Valid @RequestBody LinkRequest request
    ){
        if (!request.confirmed()){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "계정 연동 동의가 필요합니다."
            );
        }

        GoogleTokenVerifier.Account account = verifier.verify(request.idToken());

        return links.link(account, request.password());
    }

    public record LinkRequest(
            @NotBlank @Size(max = 8192) String idToken,
            @NotBlank @Size(max = 64) String password,
            boolean confirmed
    ) {
        @Override
        public String toString() {
            return "LinkRequest[redacted]";
        }
    }
}

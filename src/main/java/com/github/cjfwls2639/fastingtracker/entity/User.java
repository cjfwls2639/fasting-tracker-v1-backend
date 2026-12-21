package com.github.cjfwls2639.fastingtracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = true)
    private String password;

    @Column(name = "google_sub", unique = true)
    private String googleSubject;

    @Column(nullable = false)
    private String nickname;

    protected User() {
    }

    public User(String email, String password, String nickname) {
        this.email = email;
        this.password = password;
        this.nickname = nickname;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public boolean hasPassword() {
        return password != null && !password.isBlank();
    }

    public boolean hasGoogleLink() {
        return googleSubject != null && !googleSubject.isBlank();
    }

    public boolean isLinkedToGoogle(String subject) {
        return subject != null && !subject.isBlank() && subject.equals(googleSubject);
    }

    public String getNickname() {
        return nickname;
    }

    public boolean linkGoogleIfAbsent (String subject){
        if (subject == null || subject.isBlank() || googleSubject != null){
            return false;
        }

        googleSubject = subject;
        return true;
    }

    public boolean setInitialPassword(String verifiedSubject, String passwordHash) {
        if (password != null || !isLinkedToGoogle(verifiedSubject)
                || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        password = passwordHash;
        return true;
    }

    public static User fromGoogle(String email, String nickname, String googleSubject){
        User user = new User(email, null, nickname);
        user.googleSubject = googleSubject;
        return user;
    }
}
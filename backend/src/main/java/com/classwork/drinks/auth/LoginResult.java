package com.classwork.drinks.auth;

public record LoginResult(String token, String username, long expiresInSeconds) {
}

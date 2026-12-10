package com.shop.ecommerce.dto;

public record AuthResponse(String message, String token, String tokenType, long expiresInSeconds, UserResponse user) {}

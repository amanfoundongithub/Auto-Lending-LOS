package com.autolos.security;

import java.util.List;

public record UserContext(String userId, String email, String role, String dealerId, List<String> permissions) {
}

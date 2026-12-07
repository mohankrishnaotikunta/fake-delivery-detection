package com.delivery.verify.security;

import com.delivery.verify.model.Role;

public record AuthenticatedUser(String username, Role role) {}

package com.nemesys.auth.dto;

import java.util.List;

public record IntrospectResponse(
    boolean active,
    String userId,
    List<String> roles,
    List<String> scopes,
    Long exp
) {
    public static IntrospectResponse inactive() {
        return new IntrospectResponse(false, null, null, null, null);
    }
}

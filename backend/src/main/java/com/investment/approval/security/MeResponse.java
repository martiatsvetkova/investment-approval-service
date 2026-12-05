package com.investment.approval.security;

import java.util.List;

public record MeResponse(String username, List<String> roles) {
}

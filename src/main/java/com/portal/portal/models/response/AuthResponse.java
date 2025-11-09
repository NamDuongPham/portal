package com.portal.portal.models.response;

public class AuthResponse {
    private String message;
    private TokenResult result;

    public AuthResponse() {}

    public AuthResponse(String message, String accessToken, String refreshToken) {
        this.message = message;
        this.result = new TokenResult(accessToken, refreshToken);
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public TokenResult getResult() {
        return result;
    }

    public void setResult(TokenResult result) {
        this.result = result;
    }

    public static class TokenResult {
        private String access_token;
        private String refresh_token;

        public TokenResult() {}

        public TokenResult(String access_token, String refresh_token) {
            this.access_token = access_token;
            this.refresh_token = refresh_token;
        }

        public String getAccessToken() {
            return access_token;
        }

        public void setAccessToken(String access_token) {
            this.access_token = access_token;
        }

        public String getRefreshToken() {
            return refresh_token;
        }

        public void setRefreshToken(String refresh_token) {
            this.refresh_token = refresh_token;
        }
    }
}



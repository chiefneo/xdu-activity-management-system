package com.xdu.activity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String publicBaseUrl = "http://localhost:5173";
    private String uploadDir = "./uploads";
    private Jwt jwt = new Jwt();
    private RateLimit rateLimit = new RateLimit();
    private Seed seed = new Seed();

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public Seed getSeed() {
        return seed;
    }

    public void setSeed(Seed seed) {
        this.seed = seed;
    }

    public static class Jwt {
        private String secret = "xdu-activity-dev-jwt-secret-change-in-production-2026";
        private long expireSeconds = 7200;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpireSeconds() {
            return expireSeconds;
        }

        public void setExpireSeconds(long expireSeconds) {
            this.expireSeconds = expireSeconds;
        }
    }

    public static class RateLimit {
        private int publicRequestsPerMinute = 60;

        public int getPublicRequestsPerMinute() {
            return publicRequestsPerMinute;
        }

        public void setPublicRequestsPerMinute(int publicRequestsPerMinute) {
            this.publicRequestsPerMinute = publicRequestsPerMinute;
        }
    }

    public static class Seed {
        private boolean defaultAdminEnabled = true;
        private String defaultAdminUsername = "admin";
        private String defaultAdminPassword = "Admin@2026";

        public boolean isDefaultAdminEnabled() {
            return defaultAdminEnabled;
        }

        public void setDefaultAdminEnabled(boolean defaultAdminEnabled) {
            this.defaultAdminEnabled = defaultAdminEnabled;
        }

        public String getDefaultAdminUsername() {
            return defaultAdminUsername;
        }

        public void setDefaultAdminUsername(String defaultAdminUsername) {
            this.defaultAdminUsername = defaultAdminUsername;
        }

        public String getDefaultAdminPassword() {
            return defaultAdminPassword;
        }

        public void setDefaultAdminPassword(String defaultAdminPassword) {
            this.defaultAdminPassword = defaultAdminPassword;
        }
    }
}

package com.example.smartsocietyai.security.ratelimit;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {
    private boolean enabled = true;
    @Min(1) private int ipRequests = 20;
    @Min(1) private int ipWindowSeconds = 60;
    @Min(1) private int userRequests = 10;
    @Min(1) private int userWindowSeconds = 60;
    @Min(1) private int blockSeconds = 900;
    @Min(1) private int loginIpRequests = 5;
    @Min(1) private int loginWindowSeconds = 900;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getIpRequests() { return ipRequests; }
    public void setIpRequests(int ipRequests) { this.ipRequests = ipRequests; }
    public int getIpWindowSeconds() { return ipWindowSeconds; }
    public void setIpWindowSeconds(int ipWindowSeconds) { this.ipWindowSeconds = ipWindowSeconds; }
    public int getUserRequests() { return userRequests; }
    public void setUserRequests(int userRequests) { this.userRequests = userRequests; }
    public int getUserWindowSeconds() { return userWindowSeconds; }
    public void setUserWindowSeconds(int userWindowSeconds) { this.userWindowSeconds = userWindowSeconds; }
    public int getBlockSeconds() { return blockSeconds; }
    public void setBlockSeconds(int blockSeconds) { this.blockSeconds = blockSeconds; }
    public int getLoginIpRequests() { return loginIpRequests; }
    public void setLoginIpRequests(int loginIpRequests) { this.loginIpRequests = loginIpRequests; }
    public int getLoginWindowSeconds() { return loginWindowSeconds; }
    public void setLoginWindowSeconds(int loginWindowSeconds) { this.loginWindowSeconds = loginWindowSeconds; }
}

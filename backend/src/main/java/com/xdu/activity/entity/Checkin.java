package com.xdu.activity.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Checkin {

    private Long id;
    private Long registrationId;
    private Long tokenId;
    private CheckinMode method;
    private LocalDateTime checkedAt;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private BigDecimal accuracyM;
    private BigDecimal distanceM;

    public boolean hasGeoEvidence() {
        return latitude != null && longitude != null && accuracyM != null && distanceM != null;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRegistrationId() { return registrationId; }
    public void setRegistrationId(Long registrationId) { this.registrationId = registrationId; }

    public Long getTokenId() { return tokenId; }
    public void setTokenId(Long tokenId) { this.tokenId = tokenId; }

    public CheckinMode getMethod() { return method; }
    public void setMethod(CheckinMode method) { this.method = method; }

    public LocalDateTime getCheckedAt() { return checkedAt; }
    public void setCheckedAt(LocalDateTime checkedAt) { this.checkedAt = checkedAt; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public BigDecimal getAccuracyM() { return accuracyM; }
    public void setAccuracyM(BigDecimal accuracyM) { this.accuracyM = accuracyM; }

    public BigDecimal getDistanceM() { return distanceM; }
    public void setDistanceM(BigDecimal distanceM) { this.distanceM = distanceM; }
}

package com.careerconnect.dto;

import com.careerconnect.model.Role;

public class AuthUserResponse {
    private Long id;
    private String name;
    private String email;
    private Role role;
    private String phone;
    private boolean active;
    private Integer profileCompletion;
    private Boolean verifiedRecruiter;
    private String companyName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Integer getProfileCompletion() { return profileCompletion; }
    public void setProfileCompletion(Integer profileCompletion) { this.profileCompletion = profileCompletion; }
    public Boolean getVerifiedRecruiter() { return verifiedRecruiter; }
    public void setVerifiedRecruiter(Boolean verifiedRecruiter) { this.verifiedRecruiter = verifiedRecruiter; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
}

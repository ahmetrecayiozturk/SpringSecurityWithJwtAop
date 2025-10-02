package org.example.dto;

import jakarta.persistence.ManyToOne;
import lombok.Data;
import org.example.model.Role;

@Data
public class UserAddRequest {
    private String username;
    private String password;
    private String email;
    private String phone;
    private String status;
    private String role;
}

package org.example.dto;

import lombok.Data;
import org.springframework.boot.convert.DataSizeUnit;

@Data
public class LoginRequest {
    private String username;
    private String password;
}

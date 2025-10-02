package org.example.dto;

import lombok.Data;
import org.springframework.boot.convert.DataSizeUnit;

@Data
public class PasswordRequest {
    String newPassword;
}

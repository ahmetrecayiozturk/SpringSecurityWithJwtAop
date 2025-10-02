package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.checkerframework.checker.units.qual.A;
import org.example.aspect.CheckStatus;
import org.example.dto.LoginRequest;
import org.example.dto.RefreshTokenRequest;
import org.example.dto.RegisterRequest;
import org.example.model.User;
import org.example.model.Role;
import org.example.model.UserLog;
import org.example.repository.ErrorLogRepository;
import org.example.repository.RoleRepository;
import org.example.repository.UserLogRepository;
import org.example.repository.UserRepository;
import org.example.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/auth")
public class    AuthController {

    private final   AuthenticationManager authManager;

    private final UserRepository userRepository;

    private final JwtUtil jwtUtil;

    private final PasswordEncoder passwordEncoder;

    private final RoleRepository roleRepository;

    private final ErrorLogRepository errorLogRepo;

    private final UserLogRepository userLogRepository;

    public AuthController(AuthenticationManager authManager,
                          UserRepository userRepository,
                          JwtUtil jwtUtil,
                          PasswordEncoder passwordEncoder, RoleRepository roleRepository, ErrorLogRepository errorLogRepo, UserLogRepository userLogRepository) {
        this.authManager = authManager;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
        this.roleRepository = roleRepository;
        this.errorLogRepo = errorLogRepo;
        this.userLogRepository = userLogRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody RegisterRequest registerRequest){
        if(userRepository.findByUsername(registerRequest.getUsername()).isPresent()) {
            return ResponseEntity.badRequest().body("User already exists");
        }
        else{
            User newUser = new User();
            newUser.setUsername(registerRequest.getUsername());
            //şifreyi encode ederek veriyoruz
            newUser.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
            //varsayılan rol olarak User dedim ama bunu sonradan değiştirebiliriz eğer requestte verseydik falan orda haleldebilirdik mesela
            //alıcı ve satıcı kayıt olurken bunu kayıt sırasında belirtince burada biz onu rol olarak verebiliriz, bu default hali
            // Varsayılan rolü Role tablosundan bul (örneğin NormalUser)
            Optional<Role> normalUserRole = roleRepository.findByName("NormalUser");
            if (normalUserRole.isEmpty()) {
                return ResponseEntity.badRequest().body("NormalUser rolü bulunamadı.");
            }
            newUser.setEmail(registerRequest.getEmail());
            newUser.setPhone(registerRequest.getPhone());
            newUser.setRole(normalUserRole.get());
            newUser.setStatus("Active");
            userRepository.save(newUser);
            return ResponseEntity.ok("User registered successfully");
        }
    }
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody LoginRequest loginRequest){
            //burada authenticationManager'ı kullanarak kullanıcıyı authenticate ediyoruz, bunu yaparken UsernamePasswordAuthenticationToken kullanıyoruz
            //bu token, kullanıcı adı ve şifre ile oluşturuluyor ve authenticationManager tarafından doğrulanıyor.
            Authentication auth = authManager.authenticate(new UsernamePasswordAuthenticationToken(
                    loginRequest.getUsername(), loginRequest.getPassword()));
            if(auth.isAuthenticated()){
                //eğer kullanıcı doğru ise yani authentication başarılıysa jwt token oluşturuyoruz
                String token = jwtUtil.generateToken(loginRequest.getUsername());
                String refreshToken = jwtUtil.generateRefreshToken(loginRequest.getUsername());
                UserLog userLog = new UserLog();
                userLog.setUsername(loginRequest.getUsername());
                userLog.setAction("LOGIN");
                userLog.setTimestamp(LocalDateTime.now());
                userLogRepository.save(userLog);
                return ResponseEntity.ok(Map.of("token", token, "refreshToken", refreshToken).toString());
            } else {
                //eğer kullanıcı doğrulanmadıysa, hata mesajı döndürüyoruz
                return ResponseEntity.status(401).body("Invalid username or password");
            }
    }
    @CheckStatus
    @PostMapping("/quit")
    public ResponseEntity<String> quitUser(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String token = header.substring(7);
        String username = jwtUtil.extractUsername(token);
        Optional<User> user = userRepository.findByUsername(username);
        if (user.isEmpty()) {
            throw new RuntimeException("User not found!");
        }
        UserLog userLog = new UserLog();
        userLog.setUsername(username);
        userLog.setAction("LOGOUT");
        userLog.setTimestamp(LocalDateTime.now());
        userLogRepository.save(userLog);
        return ResponseEntity.ok("Quitted");
    }
    @GetMapping("/test")
    public ResponseEntity<String> test(){
        return ResponseEntity.ok(Map.of("message", "kullanıcı doğrulandı").toString());
    }
}

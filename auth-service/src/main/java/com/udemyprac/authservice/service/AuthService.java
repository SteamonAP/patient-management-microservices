package com.udemyprac.authservice.service;

import com.udemyprac.authservice.dto.AuthResponseDto;
import com.udemyprac.authservice.dto.LoginRequestDto;
import com.udemyprac.authservice.dto.SignupRequestDto;
import com.udemyprac.authservice.exception.InvalidRoleException;
import com.udemyprac.authservice.exception.UserAlreadyExistsException;
import com.udemyprac.authservice.model.Role;
import com.udemyprac.authservice.model.User;
import com.udemyprac.authservice.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final AccessTokenDenylist accessTokenDenylist;

    @Transactional
    public AuthResponseDto register(SignupRequestDto signupRequestDto) {
        String email = signupRequestDto.getEmail();

        if(userService.emailExists(email)) {
            throw new UserAlreadyExistsException("An account with " + email + " already exists");
        }
        Role role = resolveRole(signupRequestDto.getRole());
        String encodedPassword = passwordEncoder.encode(signupRequestDto.getPassword());
        User user = userService.createUser(email,encodedPassword,role);

        return issueTokens(user,refreshTokenService.issue(user));
    }

    public Optional<AuthResponseDto> authenticate(LoginRequestDto loginRequestDto) {
        return userService.findByEmail(loginRequestDto.getEmail())
                .filter(u -> passwordEncoder.matches(loginRequestDto.getPassword(),u.getPassword()))
                .map(user -> issueTokens(user,refreshTokenService.issue(user)));
    }

    public AuthResponseDto refresh(String rawRefreshToken) {
        RefreshTokenService.RotatedToken rotated = refreshTokenService.rotate(rawRefreshToken);
        return issueTokens(rotated.user(),rotated.refreshToken());
    }

    public void logout(String accessToken, String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
        accessTokenDenylist.revoke(accessToken);
    }

    private Role resolveRole(Role requestedRole) {
        if(requestedRole == null){
            return Role.USER;
        }
        if(requestedRole == Role.ADMIN){
            throw new InvalidRoleException("Role ADMIN cannot be self-assigned");
        }
        return requestedRole;
    }

    private AuthResponseDto issueTokens(User user,String refreshToken) {
        String accessToken = jwtUtil.generateToken(
                user.getId().toString(),user.getEmail(),user.getRole().name()
        );
        return new AuthResponseDto(
                accessToken,
                refreshToken,
                "Bearer",
                jwtUtil.getAccessTtlSeconds(),
                user.getRole().name()
        );
    }

    public boolean validateToken(String token) {
        try {
            jwtUtil.validateToken(token);
        }catch (JwtException e) {
            return false;
        }
        return !accessTokenDenylist.isRevoked(token);
    }
}

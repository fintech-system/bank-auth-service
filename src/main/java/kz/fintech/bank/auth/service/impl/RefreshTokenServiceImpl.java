package kz.fintech.bank.auth.service.impl;

import kz.fintech.bank.auth.dto.request.AuthDto.RefreshTokenRequest;
import kz.fintech.bank.auth.dto.request.TokenDto.IssuedRefreshToken;
import kz.fintech.bank.auth.entity.AuthUser;
import kz.fintech.bank.auth.entity.RefreshToken;
import kz.fintech.bank.auth.exception.AuthErrorCode;
import kz.fintech.bank.auth.jwt.JwtProperties;
import kz.fintech.bank.auth.repo.RefreshTokenRepository;
import kz.fintech.bank.auth.service.RefreshTokenService;
import kz.fintech.bank.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties properties;
    private final Clock clock = Clock.systemUTC();

    @Override
    public IssuedRefreshToken issue(AuthUser user) {
        String token = generateOpaqueToken();
        Instant expiresAt = clock.instant().plus(properties.refreshTokenTtl());
        refreshTokenRepository.save(new RefreshToken(user, hash(token), expiresAt));
        return new IssuedRefreshToken(token, expiresAt);
    }

    @Override
    @Transactional
    public AuthUser rotate(String token) {
        String tokenHash = hash(token);
        var storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException(AuthErrorCode.INVALID_REFRESH_TOKEN));
        Instant now = Instant.now();
        if (!storedToken.isActive(now)) {
            throw new BusinessException(AuthErrorCode.INVALID_REFRESH_TOKEN);
        }
        storedToken.revoke(now);
        return storedToken.getUser();
    }

    @Override
    @Transactional
    public void revoke(String token) {
        Instant now = clock.instant();
        refreshTokenRepository.findByTokenHash(hash(token))
                .filter(storedToken -> storedToken.isActive(now))
                .ifPresent(storedToken -> storedToken.revoke(now));
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

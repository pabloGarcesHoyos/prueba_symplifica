package com.symplifica.dashboard.auth;

import com.symplifica.dashboard.auth.dto.LoginRequest;
import com.symplifica.dashboard.auth.dto.LoginResponse;

public interface AuthService {

    /**
     * @throws com.symplifica.dashboard.auth.exception.InvalidCredentialsException
     *         if the username doesn't exist or the password doesn't match —
     *         both cases are indistinguishable to the caller by design.
     */
    LoginResponse login(LoginRequest request);
}

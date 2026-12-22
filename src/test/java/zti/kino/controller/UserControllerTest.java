package zti.kino.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import zti.kino.config.JwtService;
import zti.kino.model.Role;
import zti.kino.model.User;
import zti.kino.repository.UserRepository;

import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private UserController userController;

    @Test
    void register_shouldEncodePasswordAssignUserRoleAndReturnToken() {
        UserController.RegisterRequest request = UserController.RegisterRequest.builder()
                .username("johndoe")
                .email("john@example.com")
                .password("plainPassword")
                .build();

        when(passwordEncoder.encode("plainPassword")).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");

        ResponseEntity<UserController.AuthenticationResponse> response = userController.register(request);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getToken()).isEqualTo("jwt-token");
        assertThat(response.getBody().getUserId()).isEqualTo(1L);
        assertThat(response.getBody().getRole()).isEqualTo(Role.USER.name());

        verify(passwordEncoder).encode("plainPassword");
        verify(userRepository).save(argThat(u ->
                "johndoe".equals(u.getUsername())
                        && "john@example.com".equals(u.getEmail())
                        && "encodedPassword".equals(u.getPassword())
                        && u.getRole() == Role.USER
        ));
    }

    @Test
    void login_shouldAuthenticateAndReturnTokenForExistingUser() {
        UserController.AuthenticationRequest request = UserController.AuthenticationRequest.builder()
                .username("johndoe")
                .password("plainPassword")
                .build();

        User user = User.builder()
                .id(1L)
                .username("johndoe")
                .role(Role.USER)
                .build();

        when(userRepository.findByUsername("johndoe")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        ResponseEntity<UserController.AuthenticationResponse> response = userController.authenticate(request);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getToken()).isEqualTo("jwt-token");
        assertThat(response.getBody().getUserId()).isEqualTo(1L);
        assertThat(response.getBody().getRole()).isEqualTo("USER");

        verify(authenticationManager).authenticate(any());
    }

    @Test
    void login_shouldPropagateException_whenAuthenticationManagerRejectsCredentials() {
        UserController.AuthenticationRequest request = UserController.AuthenticationRequest.builder()
                .username("johndoe")
                .password("wrongPassword")
                .build();

        when(authenticationManager.authenticate(any()))
                .thenThrow(new org.springframework.security.authentication.BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> userController.authenticate(request))
                .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);

        verify(userRepository, never()).findByUsername(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void login_shouldThrow_whenUserNotFoundAfterSuccessfulAuthentication() {
        UserController.AuthenticationRequest request = UserController.AuthenticationRequest.builder()
                .username("ghost")
                .password("whatever")
                .build();

        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userController.authenticate(request))
                .isInstanceOf(NoSuchElementException.class);

        verify(jwtService, never()).generateToken(any());
    }
}

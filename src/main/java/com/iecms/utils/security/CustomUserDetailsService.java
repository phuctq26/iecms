package com.iecms.utils.security;

import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Tim kiem user trong db thong qua email
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) throw new UsernameNotFoundException("Không tìm thấy email: " + email);
        // Lay ra role them tien to ROLE_
        User user = userOpt.get();
//        String authorities = "ROLE_" + user.getRole().getName();
        String authorities = user.getRole().getName();

        // Tra ve kieu UserDetails
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .disabled(!user.isActive())
                .authorities(authorities)
                .build();


    }
}
package com.bookmyshow.security;
import com.bookmyshow.entity.userEntity;
import com.bookmyshow.repository.userRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.List;
@Service
public class applicationUserDetailsService implements UserDetailsService {
    private final userRepository userRepository;
    public applicationUserDetailsService(userRepository userRepository){ this.userRepository=userRepository; }
    @Override public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        userEntity user=userRepository.findByEmail(username)
                .orElseThrow(()->new UsernameNotFoundException("User not found: "+username));
        return new User(user.getEmail(),user.getPassword(),user.getIsActive(),true,true,true,
                List.of(new SimpleGrantedAuthority("ROLE_"+user.getRole().name())));
    }
}

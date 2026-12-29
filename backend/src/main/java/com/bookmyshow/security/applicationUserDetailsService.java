package com.bookmyshow.security;
import com.bookmyshow.repository.userRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
@Service
public class applicationUserDetailsService implements UserDetailsService {
    private final userRepository userRepository;
    public applicationUserDetailsService(userRepository userRepository){ this.userRepository=userRepository; }
    @Override public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByEmail(username).map(AccountDetails::new)
                .orElseThrow(()->new UsernameNotFoundException("User not found: "+username));
    }
}

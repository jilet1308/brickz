package com.jilet.brickz.gateway.service.security;

import com.jilet.brickz.gateway.repository.security.AuthorityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthorityService {

    private final AuthorityRepository authorityRepository;

}

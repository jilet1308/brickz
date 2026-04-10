package com.jilet.brickz.gateway.enumeration.constant;

public interface RedisKeyPrefix {
	String JWT_BLACKLIST = "jwt:blacklist:";
	String JWT_FAMILY_INVALIDATED = "jwt:family:invalidated:";
	String JWT_FAMILY_ACTIVE_REFRESH = "jwt:family:active-refresh:";

	String LOGIN_ATTEMPTS = "login:attempts:";
	String LOGIN_LOCKOUT = "login:lockout:";
	String LOGIN_LOCKOUT_TIER = "login:lockout-tier:";

	String REQUEST_RATE_LIMIT = "rate:";
}

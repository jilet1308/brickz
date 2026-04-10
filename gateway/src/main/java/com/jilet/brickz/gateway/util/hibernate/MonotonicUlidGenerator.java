package com.jilet.brickz.gateway.util.hibernate;

import com.github.f4b6a3.ulid.UlidCreator;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.IdentifierGenerator;

public class MonotonicUlidGenerator implements IdentifierGenerator {

    @Override
    public Object generate(SharedSessionContractImplementor session, Object object){
        return UlidCreator.getMonotonicUlid().toString();
    }

}

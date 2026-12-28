package com.dtf.bot.printerra.authorization.spi;

import com.dtf.bot.printerra.authorization.model.TokenIdentity;
import com.dtf.bot.printerra.authorization.model.IssuedToken;

public interface AccessTokenPort {
    IssuedToken issue(TokenIdentity identity);

    TokenIdentity verify(String token);
}

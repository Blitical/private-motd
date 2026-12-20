package dev.blitical.privateMOTD.core.login;

public enum LoginVerdict {
    /**
     * Let the server handle the login.
     */
    ALLOW,
    /**
     * Never reply, as if nothing is there.
     */
    IGNORE,
    /**
     * The username is unknown: look it up with Mojang, then decide with {@link LoginFilter#decideAfterLookup}.
     */
    LOOKUP
}

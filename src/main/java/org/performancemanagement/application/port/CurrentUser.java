package org.performancemanagement.application.port;

public interface CurrentUser {
    record Identity(String issuer, String subject) {}

    Identity identity();

    boolean admin();
}

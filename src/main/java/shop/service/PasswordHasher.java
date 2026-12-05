package shop.service;

interface PasswordHasher {
    String hash(String password);

    boolean matches(String password, String encoded);
}

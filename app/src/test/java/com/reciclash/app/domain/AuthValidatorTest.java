package com.reciclash.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AuthValidatorTest {

    @Test
    public void correo() {
        assertNull(AuthValidator.checkEmail("ana@uni.edu.mx"));
        assertEquals(AuthValidator.Problem.REQUIRED, AuthValidator.checkEmail("  "));
        assertEquals(AuthValidator.Problem.INVALID_EMAIL, AuthValidator.checkEmail("ana@uni"));
        assertEquals(AuthValidator.Problem.INVALID_EMAIL, AuthValidator.checkEmail("ana uni.com"));
    }

    @Test
    public void nombreDeUsuarioIgualQueLaBaseDeDatos() {
        assertEquals("ana.r", AuthValidator.normalizeUsername("  Ana.R "));
        assertNull(AuthValidator.checkUsername("Ana_R"));
        assertEquals(AuthValidator.Problem.INVALID_USERNAME, AuthValidator.checkUsername("ab"));
        assertEquals(AuthValidator.Problem.INVALID_USERNAME, AuthValidator.checkUsername("ana ruiz"));
        assertEquals(AuthValidator.Problem.INVALID_USERNAME, AuthValidator.checkUsername("añoño"));
        assertEquals(AuthValidator.Problem.INVALID_USERNAME, AuthValidator.checkUsername("a23456789012345678901"));
    }

    @Test
    public void contrasenaNueva() {
        assertNull(AuthValidator.checkNewPassword("recicla2026"));
        assertEquals(AuthValidator.Problem.WEAK_PASSWORD, AuthValidator.checkNewPassword("corta1"));
        assertEquals(AuthValidator.Problem.WEAK_PASSWORD, AuthValidator.checkNewPassword("sinnumeros"));
        assertEquals(AuthValidator.Problem.WEAK_PASSWORD, AuthValidator.checkNewPassword("12345678"));
        assertEquals(AuthValidator.Problem.REQUIRED, AuthValidator.checkNewPassword(""));
    }
}

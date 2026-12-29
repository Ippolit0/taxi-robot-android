package com.taxirobot.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustedUrlPolicyTest {
    @Test
    fun acceptsOnlyTheExactHttpsOriginHost() {
        assertTrue(TrustedUrlPolicy.isTrusted("https://taxi-robot.lovable.app/"))
        assertTrue(TrustedUrlPolicy.isTrusted("HTTPS://TAXI-ROBOT.LOVABLE.APP/history"))
    }

    @Test
    fun rejectsHttpAndUntrustedHosts() {
        assertFalse(TrustedUrlPolicy.isTrusted("http://taxi-robot.lovable.app/"))
        assertFalse(TrustedUrlPolicy.isTrusted("https://lovable.app/"))
        assertFalse(TrustedUrlPolicy.isTrusted("https://sub.taxi-robot.lovable.app/"))
        assertFalse(TrustedUrlPolicy.isTrusted("https://taxi-robot.lovable.app.evil.example/"))
    }

    @Test
    fun rejectsCredentialsEmbeddedInUrl() {
        assertFalse(TrustedUrlPolicy.isTrusted("https://user@taxi-robot.lovable.app/"))
    }

    @Test
    fun rejectsMalformedAndNonWebSchemes() {
        assertFalse(TrustedUrlPolicy.isTrusted("not a url"))
        assertFalse(TrustedUrlPolicy.isTrusted("javascript:alert(1)"))
        assertFalse(TrustedUrlPolicy.isTrusted("file:///etc/passwd"))
    }
}

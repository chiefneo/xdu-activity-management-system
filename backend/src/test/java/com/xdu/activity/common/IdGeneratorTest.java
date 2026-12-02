package com.xdu.activity.common;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdGeneratorTest {

    @Test
    void generatesUniquePositiveIds() {
        IdGenerator gen = new IdGenerator();
        Set<Long> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            long id = gen.nextId();
            assertTrue(id > 0);
            assertTrue(seen.add(id));
        }
    }

    @Test
    void computesSha256AndMasksPhone() {
        IdGenerator gen = new IdGenerator();
        String code = gen.nextSecureCode("p_", 12);
        assertTrue(code.startsWith("p_"));
        assertEquals(26, code.length());

        String hash = gen.sha256Hex("tk_demo_token");
        assertEquals(64, hash.length());

        assertEquals("138****5678", IdGenerator.maskPhone("13812345678"));
    }
}

package com.xdu.activity.service;

import com.xdu.activity.common.BusinessException;
import com.xdu.activity.common.ErrorCode;
import com.xdu.activity.entity.Poster;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Phase2RulesTest {

    @Test
    void normalizesNameAndPhoneCorrectly() {
        assertEquals("李明轩", RegistrationService.normalizeAndValidateName("　 李明轩 　"));
        assertEquals("13812345678", RegistrationService.normalizeAndValidatePhone("138-1234 5678"));

        BusinessException shortName = assertThrows(
                BusinessException.class,
                () -> RegistrationService.normalizeAndValidateName("　李　")
        );
        assertEquals(ErrorCode.BAD_REQUEST, shortName.getErrorCode());

        BusinessException badPhone = assertThrows(
                BusinessException.class,
                () -> RegistrationService.normalizeAndValidatePhone("12812345678")
        );
        assertEquals(ErrorCode.BAD_REQUEST, badPhone.getErrorCode());
    }

    @Test
    void validatesAttachmentWhitelistAndPathTraversal() {
        AttachmentService.validateWhitelist("pdf", "application/pdf");
        assertEquals("日程安排.pdf", AttachmentService.sanitizeOriginalFilename("C:\\fakepath\\日程安排.pdf"));

        BusinessException badExt = assertThrows(
                BusinessException.class,
                () -> AttachmentService.validateWhitelist("exe", "application/octet-stream")
        );
        assertEquals(ErrorCode.INVALID_ATTACHMENT, badExt.getErrorCode());

        BusinessException traversal = assertThrows(
                BusinessException.class,
                () -> AttachmentService.sanitizeOriginalFilename("../../etc/passwd")
        );
        assertEquals(ErrorCode.INVALID_ATTACHMENT, traversal.getErrorCode());
    }

    @Test
    void checksPosterActiveWindowAndQrPngGeneration() {
        Poster poster = new Poster();
        poster.setVersionNo(2);
        poster.setIsRevoked((short) 0);
        poster.setValidFrom(LocalDateTime.of(2026, 4, 1, 9, 0));
        poster.setValidUntil(LocalDateTime.of(2026, 4, 10, 12, 0));

        assertTrue(poster.isActive(2, LocalDateTime.of(2026, 4, 1, 9, 0)));
        assertFalse(poster.isActive(2, LocalDateTime.of(2026, 4, 10, 12, 0))); // 左闭右开
        assertFalse(poster.isActive(3, LocalDateTime.of(2026, 4, 5, 10, 0)));  // 旧版本失效

        byte[] png = new QrCodeService().generatePng("https://activity.xdu.edu.cn/p/p_demo123", 240);
        assertTrue(png.length > 100);
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 0x50, png[1]);
        assertEquals((byte) 0x4E, png[2]);
        assertEquals((byte) 0x47, png[3]);
    }
}
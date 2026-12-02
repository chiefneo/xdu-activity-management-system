package com.xdu.activity.controller.pub;

import com.xdu.activity.common.Result;
import com.xdu.activity.dto.PublicPosterDetailResponse;
import com.xdu.activity.dto.RegisterRequest;
import com.xdu.activity.dto.RegistrationReceiptResponse;
import com.xdu.activity.service.AttachmentService;
import com.xdu.activity.service.PosterService;
import com.xdu.activity.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/public")
public class PublicPosterController {

    private final PosterService posterService;
    private final RegistrationService registrationService;
    private final AttachmentService attachmentService;

    public PublicPosterController(PosterService posterService,
                                  RegistrationService registrationService,
                                  AttachmentService attachmentService) {
        this.posterService = posterService;
        this.registrationService = registrationService;
        this.attachmentService = attachmentService;
    }

    @GetMapping("/posters/{publicCode}")
    public ResponseEntity<Result<PublicPosterDetailResponse>> getPoster(@PathVariable String publicCode) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Result.ok("获取成功", posterService.getPublicPosterDetail(publicCode)));
    }

    @GetMapping(value = "/posters/{publicCode}/qrcode", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> getPosterQr(@PathVariable String publicCode,
                                              @RequestParam(defaultValue = "280") int size) {
        byte[] png = posterService.generatePosterQrPng(publicCode, size);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @PostMapping("/posters/{publicCode}/registrations")
    public Result<RegistrationReceiptResponse> register(@PathVariable String publicCode,
                                                        @Valid @RequestBody RegisterRequest request) {
        return Result.ok("报名成功，现场请凭此手机号扫码签到",
                registrationService.registerByPublicCode(publicCode, request));
    }

    @GetMapping("/attachments/{attachmentId}")
    public ResponseEntity<Resource> downloadPublicAttachment(@PathVariable Long attachmentId,
                                                             @RequestParam String publicCode) {
        AttachmentService.DownloadPayload payload =
                attachmentService.loadForPublicDownload(attachmentId, publicCode);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(payload.attachment().getOriginalName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .headers(headers)
                .contentType(MediaType.parseMediaType(payload.attachment().getMimeType()))
                .body(payload.resource());
    }
}